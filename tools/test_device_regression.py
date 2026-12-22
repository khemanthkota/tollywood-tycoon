import tempfile
from pathlib import Path
import unittest
import xml.etree.ElementTree as ET

from check_device_regression import REQUIRED, verify


class DeviceRegressionTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)

    def report(self, missing=None, skipped=None, failed=None):
        suite = ET.Element("testsuite")
        for key in sorted(REQUIRED):
            if key == missing:
                continue
            case = ET.SubElement(suite, "testcase", classname="example." + key[0], name=key[1])
            if key == skipped:
                ET.SubElement(case, "skipped")
            if key == failed:
                ET.SubElement(case, "failure")
        ET.ElementTree(suite).write(self.root / "TEST-emulator.xml")

    def test_all_required_scenarios_pass(self):
        self.report()
        self.assertEqual((len(REQUIRED), 0), verify(self.root))

    def test_missing_report_fails(self):
        with self.assertRaisesRegex(ValueError, "No Android"):
            verify(self.root)

    def test_missing_scenario_fails(self):
        self.report(missing=sorted(REQUIRED)[0])
        with self.assertRaisesRegex(ValueError, "missing="):
            verify(self.root)

    def test_skipped_scenario_fails(self):
        self.report(skipped=sorted(REQUIRED)[0])
        with self.assertRaisesRegex(ValueError, "required_skipped="):
            verify(self.root)

    def test_failed_scenario_fails(self):
        self.report(failed=sorted(REQUIRED)[0])
        with self.assertRaisesRegex(ValueError, "failed="):
            verify(self.root)

    def test_unrelated_failure_fails(self):
        self.report()
        path = self.root / "TEST-emulator.xml"
        tree = ET.parse(path)
        case = ET.SubElement(tree.getroot(), "testcase", classname="example.Other", name="another")
        ET.SubElement(case, "error")
        tree.write(path)
        with self.assertRaisesRegex(ValueError, "another"):
            verify(self.root)
