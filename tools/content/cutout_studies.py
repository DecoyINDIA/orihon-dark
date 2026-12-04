"""Generate unapproved Orihon cutouts from paired studies using local BiRefNet."""

import argparse
from functools import lru_cache
import hashlib
import json
import os
from pathlib import Path
import shutil
import time
from uuid import uuid4

import numpy as np
from PIL import Image, ImageFilter, __version__ as pillow_version

from paper_variant import DEFAULT_VARIANT, add_variant_argument

from validate_content import validate_candidate

ROOT = Path(__file__).resolve().parents[2]
REVISION = '534d3c82d3bb8b2f0867db6dfbc3a525b8e42f67'
WEIGHTS_SHA256 = '58f621f00f5d756097615970a88a791584600dcf7c45b18a0a6267535a1ebd3c'
MODEL = {
    'name': 'onnx-community/BiRefNet-ONNX',
    'revision': REVISION,
    'weights_sha256': WEIGHTS_SHA256,
    'licence_text': 'license: mit',
    'licence_source': f'https://huggingface.co/onnx-community/BiRefNet-ONNX/blob/{REVISION}/README.md',
}
PILOT = (1, 3, 4, 5, 16, 19, 29, 61, 76, 90)
CANVAS = 1440
PLATE_SIZE = (270, 600)
INK = (42, 38, 34)
BONE = (232, 225, 212)


def digest(path):
    with path.open('rb') as src:
        return hashlib.file_digest(src, 'sha256').hexdigest()


def read_json(path):
    return json.loads(path.read_text(encoding='utf-8'))


def write_json(path, content):
    temp = path.with_suffix('.tmp')
    temp.write_text(json.dumps(content, indent=2, ensure_ascii=False) + '\n', encoding='utf-8', newline='\n')
    temp.replace(path)


@lru_cache(maxsize=4)
def coordinates(size, step=1):
    w, h = size
    return np.meshgrid(
        (np.arange(0, w, step, dtype=np.float64) + .5) * (2 / w) - 1,
        (np.arange(0, h, step, dtype=np.float64) + .5) * (2 / h) - 1,
        sparse=True,
    )


def quadratic(x, y):
    return np.stack(np.broadcast_arrays(np.ones(1), x, y, x * x, x * y, y * y), axis=-1)


def evaluate_fit(coefficients, size):
    x, y = (axis[..., None] for axis in coordinates(size))
    a, b, c, d, e, f = coefficients
    return np.clip(a + x * (b + x * d + y * e) + y * (c + y * f), 0, 255)


def fit_background(rgb, mask):
    """Fit six terms per channel using robust background-only samples."""
    size = mask.size
    # Leave a margin around BiRefNet's foreground. A second robust rejection step
    # excludes study cast shadows, background texture spikes and missed features.
    sampled_mask = Image.fromarray(np.asarray(mask)[::8, ::8])
    foreground_margin = sampled_mask.filter(ImageFilter.MaxFilter(5))
    background = np.asarray(foreground_margin) < 32
    features = quadratic(*coordinates(size, 8))[background]
    targets = rgb[::8, ::8][background]
    if len(targets) < 100:
        raise ValueError('insufficient background samples after foreground exclusion')
    good = np.ones(len(targets), dtype=bool)
    for _ in range(4):
        coefficients, _, rank, _ = np.linalg.lstsq(features[good], targets[good], rcond=None)
        if rank != 6:
            raise ValueError('background samples do not span a two-dimensional gradient')
        residual = np.abs(features.dot(coefficients) - targets).max(axis=1)
        baseline = np.median(residual)
        scale = 1.4826 * np.median(np.abs(residual - baseline))
        good = residual <= max(5, baseline + 2.75 * scale)
    return coefficients


def cutout(rgb, mask, backdrop, correction=None):
    matte = np.asarray(mask, dtype=np.float32) / 255
    if correction is None:
        # Keep thin confident details and suppress soft shadow candidates whose
        # RGB is explained by a simple darkening of the local fitted backdrop.
        light_fraction = (rgb * backdrop).sum(axis=2) / np.maximum((backdrop * backdrop).sum(axis=2), 1)
        shadow_distance = np.abs(rgb - backdrop * light_fraction[..., None]).max(axis=2)
        shadow_like = (light_fraction < .98) & (shadow_distance < 5)
        threshold = np.where(shadow_like, .72, .42)
        alpha = np.clip((matte - threshold) / (.92 - threshold), 0, 1)
    else:
        alpha = np.asarray(correction, dtype=np.float32) / 255

    # Reverse the backdrop contribution, only where the alpha blends colours.
    alpha = alpha[..., None]
    foreground = np.clip((rgb - (1 - alpha) * backdrop) / np.maximum(alpha, 1 / 255), 0, 255)
    rgba = np.rint(np.concatenate((foreground, alpha * 255), axis=2)).astype('uint8')
    rgba[rgba[..., 3] == 0] = 0
    return Image.fromarray(rgba)


def normalize(image):
    box = image.getchannel('A').getbbox()
    if box is None:
        raise ValueError('empty subject matte')
    cropped = image.crop(box)
    scale = min(1296 / cropped.width, 1354 / cropped.height)
    size = tuple(max(1, round(v * scale)) for v in cropped.size)
    resized = cropped.resize(size, Image.Resampling.LANCZOS)
    canvas = Image.new('RGBA', (CANVAS, CANVAS))
    canvas.paste(resized, ((CANVAS - size[0]) // 2, (CANVAS - size[1]) // 2))
    return canvas, box, scale


def luminance(rgb):
    srgb = np.asarray(rgb, dtype=np.float64) / 255
    linear = np.where(srgb <= .04045, srgb / 12.92, ((srgb + .055) / 1.055) ** 2.4)
    return linear @ [.2126, .7152, .0722]


def backdrop_record(path, plate):
    rgb = np.asarray(plate)
    luminances = luminance(rgb[:330])

    def minimum_contrast(color):
        low = np.minimum(luminances, luminance(color))
        high = np.maximum(luminances, luminance(color))
        return float(((high + .05) / (low + .05)).min())

    clock_rgb = max((INK, BONE), key=minimum_contrast)
    edges = np.concatenate((rgb[0], rgb[-1], rgb[1:-1, 0], rgb[1:-1, -1]))
    return {
        **file_record(path, plate),
        'fit_method': 'quadratic_rgb',
        'mean_rgb': rgb.mean(axis=(0, 1)).round().astype(int).tolist(),
        'edge_rgb': edges.mean(axis=0).round().astype(int).tolist(),
        'clock_rgb': list(clock_rgb),
        'clock_contrast_ratio': round(minimum_contrast(clock_rgb), 6),
    }


def file_record(path, image):
    return {'sha256': digest(path), 'bytes': path.stat().st_size, 'size': list(image.size)}


def infer(image, session):
    sample = image.resize((1024, 1024), Image.Resampling.LANCZOS)
    rgb = np.asarray(sample, dtype=np.float32) / 255
    means = np.array([.485, .456, .406], dtype=np.float32)
    deviations = np.array([.229, .224, .225], dtype=np.float32)
    input_image = ((rgb - means) / deviations).transpose(2, 0, 1)[None]
    logits = session.run(None, {'input_image': input_image})[0][0, 0]
    probabilities = 255 / (1 + np.exp(-np.clip(logits, -30, 30)))
    return Image.fromarray(probabilities.astype('uint8')).resize(image.size, Image.Resampling.LANCZOS)


def load_mask(image, get_session, cache, source_hash, inference_stack):
    key = hashlib.sha256(json.dumps([source_hash, MODEL, inference_stack], sort_keys=True).encode()).hexdigest()
    path = cache / f'{key}.png'
    if path.is_file():
        try:
            with Image.open(path) as stored:
                if stored.size == image.size and stored.mode == 'L':
                    return stored.copy()
        except OSError:
            pass
    mask = infer(image, get_session())
    cache.mkdir(parents=True, exist_ok=True)
    # Separate temporary files protect the shared inference cache across ranges.
    temp = path.with_suffix(f'.{os.getpid()}.tmp')
    mask.save(temp, format='PNG')
    temp.replace(path)
    return mask


def checked_candidate(folder):
    if not folder.exists():
        return {}
    if not (folder / 'meta.json').is_file() and not any(folder.iterdir()):
        return {}
    meta = read_json(folder / 'meta.json')
    if (meta.get('art_status') != 'candidate' or meta.get('release_approved') is not False
            or meta.get('approval') or meta.get('provenance', {}).get('rights_status')):
        raise ValueError(f'{folder}: refusing to replace reviewed or unrecognized content')
    return meta


def encode_variant(image, mask, correction, folder, theme):
    rgb = np.asarray(image, dtype=np.float32)
    coefficients = fit_background(rgb, correction if correction is not None else mask)
    backdrop = evaluate_fit(coefficients, image.size).astype(np.float32)
    subject, source_bbox, scale = normalize(cutout(rgb, mask, backdrop, correction))
    plate = Image.fromarray(evaluate_fit(coefficients, PLATE_SIZE).round().astype('uint8'))
    subject_path = folder / f'subject_{theme}.webp'
    plate_path = folder / f'backdrop_{theme}.webp'
    subject.save(subject_path, format='WEBP', lossless=True, exact=True)
    plate.save(plate_path, format='WEBP', lossless=True)
    normalization = {'scale': scale, 'fit': '94% square envelope, Lanczos', 'source_bbox': list(source_bbox)}
    bbox = [round(v / CANVAS, 6) for v in subject.getchannel('A').getbbox()]
    return file_record(subject_path, subject), backdrop_record(plate_path, plate), normalization, bbox


def run_fold(item, row, output, get_session, stack, cache, corrections, rebuild, clock_anchor_y=.36, variant=DEFAULT_VARIANT):
    num = item['id']
    folder = output / f'{num:03}'
    if folder.resolve().parent != output.resolve():
        raise ValueError(f'{folder}: refusing to write through a linked candidate directory')
    existing = checked_candidate(folder)
    sources = {}
    for theme in (variant,):
        path = ROOT / 'assets/wallpapers/originals' / theme / item['filename']
        source_hash = digest(path)
        if source_hash != item['variants'][theme]['sha256']:
            raise ValueError(f'{path}: source checksum mismatch')
        sources[theme] = {'path': path.relative_to(ROOT).as_posix(), 'sha256': source_hash}
        correction = corrections / f'{num:03}_{theme}.png' if corrections else None
        if correction and correction.exists():
            sources[theme]['correction'] = {'path': correction.relative_to(ROOT).as_posix(), 'sha256': digest(correction)}

    signature = hashlib.sha256(json.dumps([sources, row, stack, clock_anchor_y], sort_keys=True).encode()).hexdigest()
    if not rebuild and existing.get('build_signature') == signature and all(
        path.is_file() and digest(path) == existing.get(key, {}).get(theme, {}).get('sha256')
        for key, prefix in (('variants', 'subject'), ('backdrop', 'backdrop'))
        for theme in (variant,)
        for path in (folder / f'{prefix}_{theme}.webp',)
    ):
        return existing, 'resumed'

    meta = {
        'schema_version': 1, 'id': num, 'fold_id': row['fold_id'], 'edition': 2028,
        'name': row['name'], 'family': row['family'], 'pose': row['pose'],
        'paper': [v for v in (row['paper_primary'], row['paper_accent']) if v],
        'field_note': row['field_note'], 'field_note_source': row['field_note_source'],
        'editorial_status': row['editorial_status'],
        'anchor': {'clock': {'x': .5, 'y': clock_anchor_y, 'scale': .88}, 'quiet': {'x': .5, 'y': .42, 'scale': .88}},
        'occlusion_mask_bbox': {}, 'canvas_normalization': {}, 'backdrop': {}, 'variants': {},
        'provenance': {
            'kind': 'ai_study_cutout', 'sources': sources, 'cutout_model': MODEL,
            'description': 'AI-generated paper sculpture image converted to a cutout. Foldability is unverified.',
        },
        'art_status': 'candidate', 'release_approved': False, 'build_signature': signature,
    }
    # A normal sibling directory inherits the output ACL. Python's secure
    # temporary-directory ACL would survive a Windows rename and block Android
    # tools launched under another local account from reading the candidates.
    pending = output / f'.{num:03}-{uuid4().hex}'
    pending.mkdir()
    try:
        for theme in (variant,):
            source = sources[theme]
            with Image.open(ROOT / source['path']) as original:
                image = original.convert('RGB')
            correction = None
            if 'correction' in source:
                with Image.open(ROOT / source['correction']['path']) as stored:
                    if stored.size != image.size or stored.mode != 'L':
                        raise ValueError(f'{theme}: correction mask must be grayscale and match the original dimensions')
                    correction = stored.copy()
            mask = correction if correction is not None else load_mask(
                image, get_session, cache, source['sha256'], stack['inference'],
            )
            records = encode_variant(image, mask, correction, pending, theme)
            for field, record in zip(('variants', 'backdrop', 'canvas_normalization', 'occlusion_mask_bbox'), records):
                meta[field][theme] = record
        write_json(pending / 'meta.json', meta)
        if not folder.exists():
            pending.replace(folder)
        else:
            # Publish the checksums last. Resume detects and regenerates interrupted copies.
            for path in sorted(pending.glob('*.webp')):
                path.replace(folder / path.name)
            (pending / 'meta.json').replace(folder / 'meta.json')
    finally:
        if pending.exists():
            shutil.rmtree(pending)
    return meta, 'generated'


def fold_ids(specifications, available):
    selection = set()
    for spec in specifications:
        if spec == 'all':
            selection.update(available)
        elif spec == 'pilot':
            selection.update(PILOT)
        else:
            start, separator, stop = spec.partition('-')
            first, last = int(start), int(stop) if separator else int(start)
            if not 1 <= first <= last <= 366:
                raise ValueError(f'invalid fold range: {spec}')
            selection.update(range(first, last + 1))
    return sorted(selection)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    add_variant_argument(parser)
    parser.add_argument('folds', nargs='+', help='fold IDs, inclusive ranges, pilot, or all available studies')
    parser.add_argument('--weights', type=Path, default=ROOT / 'build/birefnet/model.onnx')
    parser.add_argument('--output', type=Path, default=ROOT / 'build/cutout-candidates/folds/2028')
    parser.add_argument('--mask-cache', type=Path, default=ROOT / 'build/cutout-masks')
    parser.add_argument('--corrections', type=Path, help='repository directory of NNN_{light,dark}.png replacement mattes')
    parser.add_argument('--clock-anchor-overrides', type=Path, help='JSON mapping NNN to clock anchor y after sweep')
    parser.add_argument('--run-log', type=Path, help='distinct log path for each parallel range')
    parser.add_argument('--provider', default='CPUExecutionProvider')
    parser.add_argument('--threads', type=int, default=1)
    parser.add_argument('--low-memory', action='store_true', help='release ONNX CPU buffers instead of retaining an arena')
    parser.add_argument('--rebuild', action='store_true', help='re-encode every selected fold from cached masks')
    args = parser.parse_args()
    output = args.output.resolve()
    if output.is_relative_to(ROOT / 'content/production'):
        parser.error('candidate output must stay outside content/production')
    if args.threads < 1:
        parser.error('--threads must be positive')
    if args.corrections:
        args.corrections = args.corrections.resolve()
        if not args.corrections.is_relative_to(ROOT):
            parser.error('record corrections inside the repository')
    if not args.weights.is_file():
        parser.error(f'missing weights: download the pinned ONNX weights to {args.weights} before running offline')
    if digest(args.weights) != WEIGHTS_SHA256:
        parser.error('BiRefNet weights SHA-256 mismatch')

    import onnxruntime as ort

    if args.provider not in ort.get_available_providers() or args.provider == 'AzureExecutionProvider':
        parser.error(f'choose an installed offline ONNX provider; installed: {ort.get_available_providers()}')
    options = ort.SessionOptions()
    options.intra_op_num_threads = args.threads
    options.inter_op_num_threads = 1
    if args.low_memory:
        options.enable_cpu_mem_arena = False
        options.enable_mem_pattern = False
    if args.provider == 'DmlExecutionProvider':
        options.execution_mode = ort.ExecutionMode.ORT_SEQUENTIAL
        options.enable_mem_pattern = False
    providers = [args.provider, 'CPUExecutionProvider'] if args.provider != 'CPUExecutionProvider' else [args.provider]

    @lru_cache(maxsize=1)
    def get_session():
        try:
            session = ort.InferenceSession(str(args.weights), sess_options=options, providers=providers)
        except Exception as error:
            parser.error(f'cannot initialize {args.provider}: {error}')
        if session.get_providers()[0] != args.provider:
            parser.error(f'requested provider could not initialize: {args.provider}')
        return session

    stack = {
        'pipeline_sha256': digest(Path(__file__)),
        'inference': {
            'onnxruntime': ort.__version__, 'providers': providers,
            'threads': args.threads, 'numpy': np.__version__, 'pillow': pillow_version,
        },
    }
    if args.low_memory:
        stack['inference']['low_memory'] = True
    items = {item['id']: item for item in read_json(ROOT / 'assets/wallpapers/manifest.json')['items']}
    rows = {item['fold_no']: item for item in read_json(ROOT / 'content/catalogue.json')}
    try:
        selected = fold_ids(args.folds, items)
        overrides = read_json(args.clock_anchor_overrides) if args.clock_anchor_overrides else {}
        available = {f'{num:03}' for num in items}
        if not isinstance(overrides, dict) or any(
            key not in available
            or type(value) not in (int, float) or not 0 <= value <= 1 for key, value in overrides.items()
        ):
            raise ValueError('clock anchor overrides must map available three-digit fold IDs to normalized y values')
    except (ValueError, OSError) as error:
        parser.error(str(error))
    output.mkdir(parents=True, exist_ok=True)
    log_path = args.run_log or output.parent.parent / 'run-log.json'
    log_path.parent.mkdir(parents=True, exist_ok=True)
    log = {
        'status': 'in_progress', 'model': MODEL, 'stack': stack,
        'validator_sha256': digest(ROOT / 'tools/content/validate_content.py'),
        'source_manifest_sha256': digest(ROOT / 'assets/wallpapers/manifest.json'),
        'catalogue_sha256': digest(ROOT / 'content/catalogue.json'),
        'requested': selected, 'missing_studies': sorted(set(rows) - set(items)), 'folds': {},
    }
    if args.clock_anchor_overrides:
        log['clock_anchor_overrides_sha256'] = digest(args.clock_anchor_overrides)
    write_json(log_path, log)
    for num in selected:
        tick = time.perf_counter()
        try:
            if num not in items or args.variant not in items[num]['variants']:
                raise ValueError('no study in the input manifest for the requested variant')
            meta, status = run_fold(
                items[num], rows[num], output, get_session, stack, args.mask_cache,
                args.corrections, args.rebuild, overrides.get(f'{num:03}', .36), variant=args.variant,
            )
            folder = output / f'{num:03}'
            result = {
                'status': status, 'flags': validate_candidate(folder, rows[num], variant=args.variant),
                'metadata_sha256': digest(folder / 'meta.json'),
                'variants': meta['variants'], 'backdrop': meta['backdrop'],
            }
        except Exception as error:
            result = {'status': 'failed', 'flags': [f'{type(error).__name__}: {error}']}
        result['seconds'] = round(time.perf_counter() - tick, 3)
        log['folds'][f'{num:03}'] = result
        write_json(log_path, log)
        print(f"{num:03} {result['status']} {result['seconds']:.2f}s {', '.join(result['flags'])}", flush=True)
    log['status'] = 'complete_with_flags' if any(fold['flags'] for fold in log['folds'].values()) else 'complete'
    write_json(log_path, log)
    return int(log['status'] != 'complete')


if __name__ == '__main__':
    raise SystemExit(main())
