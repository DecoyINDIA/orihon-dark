"""Convert PNG studies to verified lossless WebP; never creates production assets."""
import argparse
from concurrent.futures import ProcessPoolExecutor, as_completed
import hashlib
import json
import os
from pathlib import Path
from PIL import Image, features

from paper_variant import DEFAULT_VARIANT, add_variant_argument


def sha(path):
    h = hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda: f.read(1024 * 1024), b''):
            h.update(block)
    return h.hexdigest()


def convert_one(path, source, output, previous):
    name = path.relative_to(source).as_posix()
    dest = output / path.relative_to(source).with_suffix('.webp')
    source_hash = sha(path)
    with Image.open(path) as original:
        original.load()
        if original.mode not in ('RGB', 'RGBA'):
            raise ValueError(f'Unsupported image mode {original.mode}: {path}')
        current = (previous.get('source_sha256') == source_hash and dest.is_file()
                   and previous.get('output_sha256') == sha(dest))
        if not current:
            dest.parent.mkdir(parents=True, exist_ok=True)
            temp = dest.with_suffix('.webp.tmp')
            try:
                original.save(temp, format='WEBP', lossless=True, method=6, exact=True)
                verify(original, temp)
                os.replace(temp, dest)
            finally:
                temp.unlink(missing_ok=True)
        verify(original, dest)
        return dict(source=name, output=dest.relative_to(output).as_posix(), source_sha256=source_hash,
                    output_sha256=sha(dest), source_bytes=path.stat().st_size, output_bytes=dest.stat().st_size,
                    width=original.width, height=original.height)


def verify(original, path):
    with path.open('rb') as f:
        if f.read(12)[8:] != b'WEBP' or f.read(4) != b'VP8L':
            raise ValueError(f'Not lossless WebP: {path}')
    with Image.open(path) as decoded:
        decoded.load()
        if decoded.mode != original.mode or decoded.size != original.size or decoded.tobytes() != original.tobytes():
            raise ValueError(f'Pixel mismatch: {path}')
        if decoded.info.get('exif') or decoded.info.get('icc_profile') or decoded.info.get('xmp'):
            raise ValueError(f'Unexpected metadata: {path}')


def convert(source, output, manifest, workers=1, variant=DEFAULT_VARIANT):
    source, output, manifest = source.resolve(), output.resolve(), manifest.resolve()
    if source == output or source in output.parents or output in source.parents:
        raise ValueError('Source and output directories must be separate')
    files = sorted((source / variant).glob('*.png'))
    if not files:
        raise ValueError('No PNG files found')
    records = {}
    version = {'format': 'lossless-webp', 'method': 6, 'pillow': Image.__version__,
               'libwebp': features.version('webp')}
    if manifest.exists():
        old = json.loads(manifest.read_text(encoding='utf-8'))
        if all(old.get(k) == v for k, v in version.items()):
            records = {row['source']: row for row in old['files']}
    names = {p.relative_to(source).as_posix() for p in files}
    records = {k: v for k, v in records.items() if k in names}
    manifest.parent.mkdir(parents=True, exist_ok=True)

    def checkpoint(complete):
        temp = manifest.with_suffix(manifest.suffix + '.tmp')
        temp.write_text(json.dumps({**version, 'complete': complete, 'files':
                                   [records[k] for k in sorted(records)]}, indent=2) + '\n', encoding='utf-8')
        os.replace(temp, manifest)

    checkpoint(False)
    with ProcessPoolExecutor(max_workers=workers) as pool:
        futures = {pool.submit(convert_one, p, source, output, records.get(p.relative_to(source).as_posix(), {})): p for p in files}
        for count, future in enumerate(as_completed(futures), 1):
            row = future.result()
            records[row['source']] = row
            checkpoint(False)
            print(f"{count}/{len(files)} {row['source']}", flush=True)
    checkpoint(True)
    return [records[k] for k in sorted(records)]


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    add_variant_argument(parser)
    parser.add_argument('--source', type=Path, default=Path('assets/wallpapers/originals'))
    parser.add_argument('--output', type=Path, default=Path('build/wallpaper-studies'))
    parser.add_argument('--manifest', type=Path, default=Path('build/wallpaper-studies-manifest.json'))
    parser.add_argument('--workers', type=int, default=1)
    args = parser.parse_args()
    convert(args.source, args.output, args.manifest, args.workers, args.variant)
