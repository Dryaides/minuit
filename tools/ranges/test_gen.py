import os, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen import version_key


class MojangOrder(unittest.TestCase):
    def test_release_order(self):
        # Release order as published in Mojang's version manifest (piston-meta version_manifest_v2.json).
        published = ["1.20", "1.20.1", "1.20.2", "1.21", "1.21.9", "1.21.10", "1.21.11", "26.1", "26.1.2", "26.2"]
        self.assertEqual(sorted(reversed(published), key=version_key), published)


if __name__ == "__main__":
    unittest.main()
