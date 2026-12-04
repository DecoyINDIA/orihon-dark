import json
from pathlib import Path
import tempfile
import unittest

import numpy as np
from PIL import Image

import cutout_studies as cut


class CutoutTests(unittest.TestCase):
    def test_quadratic_plate_excludes_subject_and_cast_shadow(self):
        size = (320, 480)
        coefficients = np.array([
            [190, 160, 130], [-8, -5, 1], [-10, -15, -8],
            [-4, -6, -3], [1, 4, 6], [4, 6, 8],
        ])
        expected = cut.evaluate_fit(coefficients, size)
        rgb = expected.round().astype('uint8')
        rgb[200:300, 100:210] = (210, 30, 150)
        rgb[300:350, 160:245] = (expected[300:350, 160:245] * .82).astype('uint8')
        mask = Image.new('L', size)
        mask.paste(255, (100, 200, 210, 300))

        fitted = cut.fit_background(rgb, mask)
        np.testing.assert_allclose(cut.evaluate_fit(fitted, size), expected, atol=.5)

    def test_shadow_suppression_and_local_backdrop_unmixing(self):
        background = np.array([[[200, 150, 100], [100, 50, 10], [80, 60, 40]]], dtype=np.float32)
        rgb = np.array([[[170, 127.5, 85], [60, 110, 105], [10, 160, 180]]], dtype=np.float32)
        mask = Image.fromarray(np.array([[160, 171, 255]], dtype='uint8'))
        pixels = np.asarray(cut.cutout(rgb, mask, background))
        self.assertEqual(pixels[0, 0].tolist(), [0, 0, 0, 0])
        np.testing.assert_allclose(pixels[0, 1], [20, 170, 200, 128], atol=2)
        self.assertEqual(pixels[0, 2].tolist(), [10, 160, 180, 255])

    def test_fit_and_width_limit(self):
        subject = Image.new('RGBA', (200, 100), (220, 40, 200, 255))
        image, source_bbox, scale = cut.normalize(subject)
        self.assertEqual(source_bbox, (0, 0, 200, 100))
        self.assertEqual(image.size, (1440, 1440))
        left, top, right, bottom = image.getchannel('A').getbbox()
        self.assertEqual(right - left, 1296)
        self.assertGreater(left, 0)
        self.assertGreater(top, 0)
        self.assertLess(bottom, 1440)
        self.assertEqual(scale, 1296 / 200)

    def test_offline_repeat_and_partial_output_recovery(self):
        class Session:
            calls = 0

            def run(self, *_args):
                self.calls += 1
                logits = np.full((1, 1, 1024, 1024), -20, dtype=np.float32)
                end = 900
                logits[:, :, 300:650, 100:end] = 20
                return [logits]

        item = cut.read_json(cut.ROOT / 'assets/wallpapers/manifest.json')['items'][0]
        row = cut.read_json(cut.ROOT / 'content/catalogue.json')[0]
        with tempfile.TemporaryDirectory() as temp:
            out = Path(temp)
            session = Session()
            args = (item, row, out, lambda: session, {'inference': {}}, out / 'mask-cache', None)
            meta, status = cut.run_fold(*args, rebuild=False)
            self.assertEqual(status, 'generated')
            folder = out / '001'
            first = {path.name: path.read_bytes() for path in folder.iterdir()}
            self.assertEqual(cut.run_fold(*args, rebuild=False), (meta, 'resumed'))
            (folder / f'backdrop_{cut.DEFAULT_VARIANT}.webp').write_bytes(b'partial write')
            self.assertEqual(cut.run_fold(*args, rebuild=False), (meta, 'generated'))
            self.assertEqual(first, {path.name: path.read_bytes() for path in folder.iterdir()})
            self.assertEqual(session.calls, 1)
            self.assertFalse(meta['release_approved'])
            self.assertNotIn('approval', meta)
            self.assertNotIn('rights_status', meta['provenance'])
            self.assertEqual(set(meta['occlusion_mask_bbox']), {cut.DEFAULT_VARIANT})
            for theme in (cut.DEFAULT_VARIANT,):
                source = meta['provenance']['sources'][theme]
                self.assertEqual(source['sha256'], item['variants'][theme]['sha256'])
                self.assertIn(f'/{theme}/', source['path'])
                with Image.open(folder / f'backdrop_{theme}.webp') as plate:
                    self.assertEqual(plate.mode, 'RGB')
                    self.assertEqual(plate.size, cut.PLATE_SIZE)
            meta['release_approved'] = True
            (folder / 'meta.json').write_text(json.dumps(meta), encoding='utf-8')
            with self.assertRaisesRegex(ValueError, 'refusing to replace'):
                cut.run_fold(*args, rebuild=True)

    def test_fold_selection(self):
        self.assertEqual(cut.fold_ids(['1', '3-5', '1-2'], {}), [1, 2, 3, 4, 5])
        self.assertEqual(cut.fold_ids(['pilot'], {}), list(cut.PILOT))
        self.assertEqual(cut.fold_ids(['all'], {1: None, 3: None}), [1, 3])
        with self.assertRaisesRegex(ValueError, 'invalid fold range'):
            cut.fold_ids(['9-2'], {})


if __name__ == '__main__':
    unittest.main()
