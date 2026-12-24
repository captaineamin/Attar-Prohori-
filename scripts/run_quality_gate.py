#!/usr/bin/env python3
"""
Consolidates REAL Gradle JUnit XML reports and QualityGatePipelineTest JSON output
into:
  1. qa/history.json (append-only real audit history, capped at last 30 runs)
  2. qa/benchmark_baseline.json (optional, when --save-baseline is passed)
  3. app/src/main/assets/qa_latest_report.json (when --sync-assets is passed)
  4. docs/PRODUCTION_READINESS_REPORT.md

Never fabricates or hardcodes test counts. Fails loudly if no real report exists.
"""
from __future__ import annotations

import argparse
import glob
import json
import os
import shutil
import sys
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPORT_PATH = ROOT / "app/build/reports/qa/quality_gate_report.json"
JUNIT_DIR = ROOT / "app/build/test-results/testDebugUnitTest"
HISTORY_PATH = ROOT / "qa/history.json"
BASELINE_PATH = ROOT / "qa/benchmark_baseline.json"
ASSET_PATH = ROOT / "app/src/main/assets/qa_latest_report.json"
PRR_PATH = ROOT / "docs/PRODUCTION_READINESS_REPORT.md"
LINT_XML_PATH = ROOT / "app/build/reports/lint-results-debug.xml"


def parse_junit_totals() -> dict:
    files = sorted(glob.glob(str(JUNIT_DIR / "TEST-*.xml")))
    total = failures = errors = skipped = 0
    suites = len(files)
    for f in files:
        root = ET.parse(f).getroot()
        total += int(root.attrib.get("tests", 0))
        failures += int(root.attrib.get("failures", 0))
        errors += int(root.attrib.get("errors", 0))
        skipped += int(root.attrib.get("skipped", 0))
    return {
        "suites": suites,
        "tests": total,
        "passed": max(0, total - failures - errors - skipped),
        "failures": failures + errors,
        "skipped": skipped,
    }


def parse_lint_summary() -> dict | None:
    if not LINT_XML_PATH.exists():
        return None
    root = ET.parse(LINT_XML_PATH).getroot()
    errors = warnings = 0
    for issue in root.findall("issue"):
        sev = issue.attrib.get("severity", "")
        if sev in ("Error", "Fatal"):
            errors += 1
        elif sev == "Warning":
            warnings += 1
    return {"errors": errors, "warnings": warnings}


def write_production_readiness_md(report: dict, junit: dict, lint: dict | None) -> None:
    PRR_PATH.parent.mkdir(parents=True, exist_ok=True)
    lines = [
        "# Attar Prohori — Production Readiness Report",
        "",
        f"> **Generated from actual pipeline outputs** on `{report['auditTimestampIso']}`",
        f"> **Version**: `v{report['appVersionName']}` (versionCode `{report['appVersionCode']}`)",
        f"> **Release Readiness Verdict**: **`{report['releaseReadiness']}`**",
        "",
        "## 1. Executive Summary",
        "",
        "| Metric | Value | Source |",
        "| --- | --- | --- |",
        f"| Total Quality Gate Checks | {report['totalCases']} | 7 QA Engines |",
        f"| Passed Checks | {report['passedCases']} | Executed |",
        f"| Failed Checks | {report['failedCases']} | Executed |",
        f"| Blocked Checks | {report['blockedCases']} | Release Gate |",
        f"| Not Tested Checks | {report['notTestedCases']} | Device / CI Matrix Pending |",
        f"| Critical Security Vulnerabilities | {report['criticalSecurityVulns']} | `SecurityAuditEngine` |",
        f"| Build Status | `{report['buildStatus']}` | Gradle Compilation |",
        f"| Regression Status | `{report['regressionStatus']}` | `RegressionTestEngine` |",
        f"| JVM/Robolectric Unit Tests | {junit['passed']}/{junit['tests']} passed ({junit['suites']} suites, {junit['failures']} failed) | JUnit XML |",
    ]
    if lint is not None:
        lines.append(f"| Android Lint | {lint['errors']} errors, {lint['warnings']} warnings | `lint-results-debug.xml` |")
    else:
        lines.append("| Android Lint | `NOT TESTED` (run `./gradlew :app:lintDebug`) | Not yet executed |")

    if report.get("blockingReasons"):
        lines += ["", "## 2. Blocking Reasons", ""]
        for r in report["blockingReasons"]:
            lines.append(f"- {r}")

    lines += [
        "",
        "## 3. Quality Gate Engines Breakdown",
        "",
        "| Engine | Status | Passed | Failed | Blocked | Not Tested |",
        "| --- | --- | --- | --- | --- | --- |",
    ]
    for eng in report.get("engines", []):
        lines.append(
            f"| `{eng['engineName']}` | `{eng['status']}` | {eng['passed']} | {eng['failed']} | {eng['blocked']} | {eng['notTested']} |"
        )

    lines += [
        "",
        "## 4. Benchmarks",
        "",
        "| Benchmark | Scope | Avg (ms) | Budget (ms) | Status |",
        "| --- | --- | --- | --- | --- |",
    ]
    for b in report.get("benchmarks", []):
        val = f"{b['valueMs']:.2f}" if b["valueMs"] is not None else "—"
        bud = f"{b['budgetMs']:.2f}" if b["budgetMs"] is not None else "—"
        lines.append(f"| {b['name']} | `{b['scope']}` | {val} | {bud} | `{b['status']}` |")

    lines += [
        "",
        "## 5. Device & Emulator Compatibility Matrix",
        "",
        "| API Level | Android Version | Role | Status |",
        "| --- | --- | --- | --- |",
    ]
    for d in report.get("deviceMatrix", []):
        lines.append(f"| API {d['apiLevel']} | {d['androidVersion']} | {d['role']} | `{d['status']}` |")

    lines += [
        "",
        "## 6. Explicit Limitations",
        "",
        "- Static security checks do **not** replace dynamic penetration testing on real Android hardware.",
        "- Emulator UI tests (API 24, 29, 34, 36), Macrobenchmark cold/warm startup, UI jank, battery drain, and OEM background-kill behavior require GitHub Actions KVM runners or physical devices and remain honestly marked `NOT_TESTED` when run locally without hardware.",
        "- External cloud servers (Next.js portal, Python/FastAPI/Celery, FCM push server, Firebase Storage) remain `CLOUD OPT.`.",
        "",
    ]
    PRR_PATH.write_text("\n".join(lines), encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Consolidate real Attar Prohori Quality Gate reports.")
    parser.add_argument("--save-baseline", action="store_true", help="Save measured JVM benchmarks as new baseline.")
    parser.add_argument("--sync-assets", action="store_true", help="Copy real report JSON to app assets for Admin QC Center.")
    args = parser.parse_args()

    if not REPORT_PATH.exists():
        print(f"ERROR: Missing real QA report at {REPORT_PATH}. Run ./gradlew :app:testDebugUnitTest first.", file=sys.stderr)
        return 1

    report = json.loads(REPORT_PATH.read_text(encoding="utf-8"))
    junit = parse_junit_totals()
    lint = parse_lint_summary()

    # Attach real junit + lint metadata
    report["junitTotals"] = junit
    report["lintSummary"] = lint if lint is not None else {"status": "NOT_TESTED", "errors": -1, "warnings": -1}

    # Update real append-only history
    HISTORY_PATH.parent.mkdir(parents=True, exist_ok=True)
    history = []
    if HISTORY_PATH.exists():
        try:
            history = json.loads(HISTORY_PATH.read_text(encoding="utf-8"))
            if not isinstance(history, list):
                history = []
        except json.JSONDecodeError:
            history = []

    history_entry = {
        "auditTimestampIso": report["auditTimestampIso"],
        "appVersionName": report["appVersionName"],
        "appVersionCode": report["appVersionCode"],
        "releaseReadiness": report["releaseReadiness"],
        "passedCases": report["passedCases"],
        "failedCases": report["failedCases"],
        "notTestedCases": report["notTestedCases"],
        "criticalSecurityVulns": report["criticalSecurityVulns"],
        "junitPassed": junit["passed"],
        "junitTotal": junit["tests"],
    }
    if not history or history[-1].get("auditTimestampIso") != history_entry["auditTimestampIso"]:
        history.append(history_entry)
    history = history[-30:]
    HISTORY_PATH.write_text(json.dumps(history, indent=2), encoding="utf-8")
    report["history"] = list(reversed(history))

    if args.save_baseline:
        baseline = {
            b["id"]: b["valueMs"]
            for b in report.get("benchmarks", [])
            if b.get("scope") == "JVM" and b.get("valueMs") is not None
        }
        BASELINE_PATH.parent.mkdir(parents=True, exist_ok=True)
        BASELINE_PATH.write_text(json.dumps(baseline, indent=2), encoding="utf-8")
        print(f"Saved JVM benchmark baseline to {BASELINE_PATH}")

    REPORT_PATH.write_text(json.dumps(report, indent=2), encoding="utf-8")
    if args.sync_assets:
        ASSET_PATH.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(REPORT_PATH, ASSET_PATH)
        print(f"Synced verified QA report to {ASSET_PATH}")

    write_production_readiness_md(report, junit, lint)
    print(f"Generated {PRR_PATH} | readiness={report['releaseReadiness']} | junit={junit['passed']}/{junit['tests']}")
    return 0 if report["releaseReadiness"] != "BLOCKED" else 2


if __name__ == "__main__":
    sys.exit(main())
