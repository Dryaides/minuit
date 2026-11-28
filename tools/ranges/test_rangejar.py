"""Range jar cases on the v3 build jars; skipped when they are absent.

    python tools/ranges/test_rangejar.py
"""
import io, json, os, sys, tempfile, unittest, zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rangejar

MINUIT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "..", ".."))
TREE = os.path.join(MINUIT, "_temp", "remotebuild", "jars", "wt-v3")
LOCATOR = os.path.join(MINUIT, "_temp", "version-ranges", "x1", "locator", "classes")
MCS = ["26.1.2", "26.2", "26.3"]
TMP = os.path.join(MINUIT, "_temp", "rangejar-1123", "test")


@unittest.skipUnless(os.path.isdir(os.path.join(TREE, "26.3")), "v3 build jars absent")
class X1Jars(unittest.TestCase):
    def jars(self, loader):
        return {mc: rangejar.read_jar(rangejar.find_jar(TREE, loader, mc)) for mc in MCS}

    def test_fabric_split_matches_x1b(self):
        out = tempfile.mkdtemp(dir=TMP)
        path, = rangejar.build_fabric(self.jars("fabric"), "3.0.0", out)
        # RESULT.md: split carrier 3.94 MB, per-version jar about 46 KB with 24 entries.
        self.assertAlmostEqual(os.path.getsize(path) / 1e6, 3.94, delta=0.01)
        with zipfile.ZipFile(path) as z:
            port = zipfile.ZipFile(io.BytesIO(z.read("META-INF/range/minuit-fabric-3.0.0+26.2.jar")))
            self.assertEqual(len(port.namelist()), 24)
            meta = json.loads(port.read("fabric.mod.json"))
        self.assertEqual(meta["depends"]["minecraft"], "26.2")
        self.assertEqual(rangejar.check(path), [])

    def test_neoforge_merged_matches_x1(self):
        out = tempfile.mkdtemp(dir=TMP)
        path, = rangejar.build_neo_merged(self.jars("neoforge"), "3.0.0", out, LOCATOR)
        # The X1 merged carrier (jars/minuit-range-merged-neoforge.jar) measured 4170854 bytes.
        self.assertAlmostEqual(os.path.getsize(path), 4170854, delta=2000)
        self.assertEqual(rangejar.check(path), [])

    def test_class_that_differs_cannot_be_forced_shared(self):
        # RESULT.md control: GameScreens breaks between 26.1.2 and 26.2.
        with self.assertRaises(rangejar.PackError):
            rangejar.split_shared("fabric", self.jars("fabric"), ["*/port/mc/GameScreens.class"])


class Ranges(unittest.TestCase):
    def test_neoforge_ranges(self):
        # Ranges as the 26.x neoforge.mods.toml files declare them.
        self.assertTrue(rangejar.mc_in_range("26.3", "[26.3,26.4)"))
        self.assertFalse(rangejar.mc_in_range("26.4", "[26.3,26.4)"))
        self.assertFalse(rangejar.mc_in_range("26.1.2", "[26.2,26.3)"))
        self.assertTrue(rangejar.mc_in_range("26.1.2", "[26.1.2]"))


if __name__ == "__main__":
    os.makedirs(TMP, exist_ok=True)
    unittest.main()
