import tempfile
import unittest
from pathlib import Path
from PIL import Image
from convert_studies import convert
from paper_variant import DEFAULT_VARIANT


class ConverterTest(unittest.TestCase):
    def test_round_trip_resume_and_changed_source(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / 'in' / DEFAULT_VARIANT
            source.mkdir(parents=True)
            path = source / '001.png'
            Image.new('RGB', (4, 3), (2, 4, 8)).save(path)
            args = root / 'in', root / 'out', root / 'manifest.json'
            other = 'light' if DEFAULT_VARIANT == 'dark' else 'dark'
            unused = root / 'in' / other / '001.png'
            unused.parent.mkdir()
            unused.write_bytes(b'not a PNG')
            first = convert(*args)
            self.assertEqual([f'{DEFAULT_VARIANT}/001.webp'], [row['output'] for row in first])
            self.assertFalse((root / 'out' / other).exists())
            self.assertEqual(first, convert(*args))
            Image.new('RGB', (4, 3), (8, 4, 2)).save(path)
            changed = convert(*args)
            self.assertNotEqual(first[0]['output_sha256'], changed[0]['output_sha256'])
            (root / 'out' / DEFAULT_VARIANT / '001.webp').write_bytes(b'broken')
            self.assertEqual(changed, convert(*args))

    def test_empty_source_fails(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            with self.assertRaises(ValueError):
                convert(root, root / 'out', root / 'manifest.json')


if __name__ == '__main__':
    unittest.main()
