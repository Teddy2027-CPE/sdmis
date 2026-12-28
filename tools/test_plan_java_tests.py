import tempfile
import unittest
from pathlib import Path

import plan_java_tests

JAVA_DIRECTORY = Path(__file__).parent.parent / "java"
DEPENDENCIES = {"common": set(), "backend": {"common"}, "decision": {"common"}}


class PlanJavaTestsTest(unittest.TestCase):
    def assert_affected(self, changed_files, expected_modules):
        self.assertEqual(expected_modules, plan_java_tests.find_affected_modules(changed_files, DEPENDENCIES))

    def test_a_module_affects_the_modules_that_depend_on_it(self):
        self.assert_affected(["java/backend/src/main/java/Backend.java"], {"backend"})
        self.assert_affected(["java/common/src/main/java/Frame.java"], {"common", "backend", "decision"})

    def test_a_shared_file_affects_every_module(self):
        for changed_file in ["java/pom.xml", "java/config/checkstyle.xml", ".github/workflows/ci.yml"]:
            with self.subTest(changed_file):
                self.assert_affected([changed_file], set(DEPENDENCIES))

    def test_documentation_affects_nothing(self):
        self.assert_affected(["java/README.md", "docs/SFD.md", "tools/fake_gateway.py"], set())

    def test_files_read_by_tests_affect_their_module(self):
        self.assert_affected(["contrat/frames.json"], {"common"})
        self.assert_affected(["infra/postgres/init-roles.sh"], {"backend"})

    def test_reads_the_dependencies_of_the_project(self):
        dependencies = plan_java_tests.read_module_dependencies(JAVA_DIRECTORY)
        self.assertEqual({"common"}, dependencies["backend"])

    def test_finds_the_test_classes_of_the_project(self):
        test_classes = plan_java_tests.find_test_classes(JAVA_DIRECTORY, {"common", "backend"})
        self.assertIn("fr.cpe.sdmis.common.frame.FrameContractTest", test_classes)
        self.assertNotIn("fr.cpe.sdmis.backend.IntegrationTest", test_classes)

    def test_balances_the_recorded_durations(self):
        recorded_seconds = {"SlowTest": 30, "MediumTest": 20, "QuickTest": 9}
        shards = plan_java_tests.split_by_duration(["QuickTest", "MediumTest", "SlowTest"], recorded_seconds, 2)
        self.assertEqual(["SlowTest", "MediumTest,QuickTest"], [shard["tests"] for shard in shards])

    def test_runs_every_class_once_even_without_recorded_duration(self):
        test_classes = ["FirstTest", "SecondTest", "NewTest"]
        shards = plan_java_tests.split_by_duration(test_classes, {"FirstTest": 5}, 2)
        planned_classes = [name for shard in shards for name in shard["tests"].split(",")]
        self.assertEqual(sorted(test_classes), sorted(planned_classes))

    def test_plans_nothing_without_test(self):
        self.assertEqual([], plan_java_tests.split_by_duration([], {}, 2))

    def test_reads_the_durations_of_the_reports(self):
        with tempfile.TemporaryDirectory() as directory:
            Path(directory, "TEST-SlowTest.xml").write_text('<testsuite name="SlowTest" time="1,038.5"/>')
            self.assertEqual({"SlowTest": 1038.5}, plan_java_tests.read_report_seconds(Path(directory)))


if __name__ == "__main__":
    unittest.main()
