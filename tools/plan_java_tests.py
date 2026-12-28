#!/usr/bin/env python3
import argparse
import json
import statistics
import sys
import xml.etree.ElementTree as ElementTree
from pathlib import Path

MAVEN_NAMESPACE = {"maven": "http://maven.apache.org/POM/4.0.0"}
DEFAULT_TEST_SECONDS = 1.0
MODULES_BY_OUTSIDE_PATH = {
    "contrat/frames.json": "common",
    "infra/postgres/": "backend",
}
PIPELINE_PATHS = (".github/workflows/ci.yml", "tools/plan_java_tests.py")


def read_module_dependencies(java_directory):
    parent = ElementTree.parse(java_directory / "pom.xml")
    module_names = [module.text for module in parent.findall("maven:modules/maven:module", MAVEN_NAMESPACE)]
    dependencies = {}
    for module_name in module_names:
        module = ElementTree.parse(java_directory / module_name / "pom.xml")
        artifact_ids = {
            artifact.text
            for artifact in module.findall("maven:dependencies/maven:dependency/maven:artifactId", MAVEN_NAMESPACE)
        }
        dependencies[module_name] = artifact_ids & set(module_names)
    return dependencies


def with_dependents(module_name, dependencies):
    affected_modules = {module_name}
    while True:
        dependents = {name for name, needed in dependencies.items() if needed & affected_modules}
        if dependents <= affected_modules:
            return affected_modules
        affected_modules |= dependents


def find_affected_modules(changed_files, dependencies):
    affected_modules = set()
    for changed_file in changed_files:
        if changed_file in PIPELINE_PATHS:
            return set(dependencies)
        for outside_path, module_name in MODULES_BY_OUTSIDE_PATH.items():
            if changed_file.startswith(outside_path):
                affected_modules.add(module_name)
        if not changed_file.startswith("java/") or changed_file.endswith(".md"):
            continue
        module_name = changed_file.split("/")[1]
        if module_name not in dependencies:
            return set(dependencies)
        affected_modules |= with_dependents(module_name, dependencies)
    return affected_modules


def find_test_classes(java_directory, module_names):
    test_classes = []
    for module_name in sorted(module_names):
        test_directory = java_directory / module_name / "src" / "test" / "java"
        for test_file in sorted(test_directory.rglob("*Test.java")):
            if "@interface" not in test_file.read_text():
                test_classes.append(".".join(test_file.relative_to(test_directory).with_suffix("").parts))
    return test_classes


def split_by_duration(test_classes, recorded_seconds, shard_count):
    known_seconds = [recorded_seconds[name] for name in test_classes if name in recorded_seconds]
    seconds_of_new_test = statistics.median(known_seconds) if known_seconds else DEFAULT_TEST_SECONDS
    seconds_by_class = {name: recorded_seconds.get(name, seconds_of_new_test) for name in test_classes}
    shards = [{"seconds": 0.0, "classes": []} for _ in range(min(shard_count, len(test_classes)))]
    for name in sorted(test_classes, key=lambda test_class: (-seconds_by_class[test_class], test_class)):
        lightest_shard = min(shards, key=lambda shard: (shard["seconds"], len(shard["classes"])))
        lightest_shard["classes"].append(name)
        lightest_shard["seconds"] += seconds_by_class[name]
    return [
        {"shard": index, "tests": ",".join(sorted(shard["classes"]))} for index, shard in enumerate(shards, start=1)
    ]


def read_recorded_seconds(timings_file):
    return json.loads(timings_file.read_text()) if timings_file.exists() else {}


def read_report_seconds(reports_directory):
    seconds_by_class = {}
    for report_file in sorted(reports_directory.rglob("TEST-*.xml")):
        test_suite = ElementTree.parse(report_file).getroot()
        seconds_by_class[test_suite.get("name")] = float(test_suite.get("time").replace(",", ""))
    return seconds_by_class


def parse_arguments():
    parser = argparse.ArgumentParser(description="Choose and split the Java tests of a CI run.")
    parser.add_argument("--timings", type=Path, required=True, help="JSON file: seconds of each test class")
    commands = parser.add_subparsers(dest="command", required=True)
    plan = commands.add_parser("plan", help="print the shards for the changed files read on standard input")
    plan.add_argument("--java-directory", type=Path, default=Path("java"))
    plan.add_argument("--shards", type=int, default=2)
    plan.add_argument("--all", action="store_true", help="run every test, whatever changed")
    record = commands.add_parser("record", help="add the durations of the Surefire reports to the timings")
    record.add_argument("reports_directory", type=Path)
    return parser.parse_args()


def main():
    arguments = parse_arguments()
    recorded_seconds = read_recorded_seconds(arguments.timings)
    if arguments.command == "record":
        recorded_seconds |= read_report_seconds(arguments.reports_directory)
        arguments.timings.write_text(json.dumps(recorded_seconds, indent=2, sort_keys=True) + "\n")
        return
    dependencies = read_module_dependencies(arguments.java_directory)
    changed_files = sys.stdin.read().splitlines()
    affected_modules = set(dependencies) if arguments.all else find_affected_modules(changed_files, dependencies)
    test_classes = find_test_classes(arguments.java_directory, affected_modules)
    print(json.dumps(split_by_duration(test_classes, recorded_seconds, arguments.shards)))


if __name__ == "__main__":
    main()
