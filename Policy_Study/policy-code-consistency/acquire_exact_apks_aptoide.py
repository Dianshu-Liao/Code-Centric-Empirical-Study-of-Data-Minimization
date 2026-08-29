#!/usr/bin/env python3
"""Acquire exact historical APKs from Aptoide while enforcing archived SHA-256."""

from __future__ import annotations

import argparse
import csv
import hashlib
import json
import shutil
import subprocess
import tempfile
import urllib.parse
from pathlib import Path


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
DEFAULT_QUEUE = HERE / "outputs" / "historical_apk_download_queue.csv"
DEFAULT_METADATA = ROOT / "privacy_policy_collection" / "raw_metadata"
DEFAULT_DESTINATION = HERE / "source_review" / "exact_apks"
DEFAULT_RESULTS = HERE / "source_review" / "aptoide_acquisition_results.csv"

FIELDS = [
    "sample_id", "package_name", "expected_sha256", "expected_version_code",
    "expected_version_name", "status", "downloaded_sha256", "downloaded_bytes",
    "download_url", "matched_file", "error",
]


def read_rows(path: Path):
    with path.open(encoding="utf-8-sig", newline="") as handle:
        yield from csv.DictReader(handle)


def write_rows(path: Path, rows: list[dict]):
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=FIELDS)
        writer.writeheader()
        writer.writerows(rows)


def metadata_for_sha(metadata_dir: Path, expected_sha: str):
    records = json.loads((metadata_dir / f"{expected_sha}.json").read_text(encoding="utf-8"))
    details = records[0]["details"]["appDetails"]
    return str(details["versionCode"]), str(details.get("versionString") or "")


def sha256(path: Path):
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest().upper()


def fetch_json(url: str):
    output = subprocess.check_output(
        ["curl", "-sSL", "--fail", "--retry", "2", "--max-time", "90", url],
        text=True,
    )
    return json.loads(output)


def matching_artifact(package_name: str, version_code: str):
    query = urllib.parse.quote(package_name, safe="")
    endpoints = [
        f"https://ws75.aptoide.com/api/7/app/get/package_name={query}/vercode={version_code}",
        f"https://ws75.aptoide.com/api/7/apps/search/query={query}/limit=20",
    ]
    candidates = []
    for endpoint in endpoints:
        try:
            payload = fetch_json(endpoint)
        except (subprocess.CalledProcessError, json.JSONDecodeError):
            continue
        if "nodes" in payload:
            candidate = payload.get("nodes", {}).get("meta", {}).get("data")
            if candidate:
                candidates.append(candidate)
        else:
            candidates.extend(payload.get("datalist", {}).get("list", []))
    for candidate in candidates:
        file_info = candidate.get("file") or {}
        if candidate.get("package") != package_name:
            continue
        if str(file_info.get("vercode")) != version_code:
            continue
        path = file_info.get("path") or file_info.get("path_alt")
        if path:
            return path
    raise ValueError("exact package and version code not found on Aptoide")


def attempt(row: dict, metadata_dir: Path, destination_dir: Path):
    expected_sha = row["sha256"].upper()
    result = {field: "" for field in FIELDS}
    result.update({
        "sample_id": row["sample_id"],
        "package_name": row["package_name"],
        "expected_sha256": expected_sha,
        "status": "FAILED",
    })
    try:
        version_code, version_name = metadata_for_sha(metadata_dir, expected_sha)
        result["expected_version_code"] = version_code
        result["expected_version_name"] = version_name
        download_url = matching_artifact(row["package_name"], version_code)
        result["download_url"] = download_url
        with tempfile.TemporaryDirectory(prefix="aptoide_exact_apk_") as temporary:
            artifact = Path(temporary) / "candidate.apk"
            subprocess.run(
                ["curl", "-sSL", "--fail", "--retry", "2", "--max-time", "900", "-o", str(artifact), download_url],
                check=True,
            )
            actual_sha = sha256(artifact)
            result["downloaded_sha256"] = actual_sha
            result["downloaded_bytes"] = artifact.stat().st_size
            if actual_sha != expected_sha:
                result["status"] = "REJECTED_NONMATCHING_SHA"
                return result
            destination_dir.mkdir(parents=True, exist_ok=True)
            matched = destination_dir / f"{expected_sha}.apk"
            shutil.copy2(artifact, matched)
            result["status"] = "EXACT_SHA_ACQUIRED"
            result["matched_file"] = str(matched.resolve())
    except Exception as error:
        result["error"] = str(error)
    return result


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--queue", type=Path, default=DEFAULT_QUEUE)
    parser.add_argument("--metadata-dir", type=Path, default=DEFAULT_METADATA)
    parser.add_argument("--destination-dir", type=Path, default=DEFAULT_DESTINATION)
    parser.add_argument("--results", type=Path, default=DEFAULT_RESULTS)
    parser.add_argument("--priority", type=int)
    parser.add_argument("--limit", type=int, default=10)
    parser.add_argument("--retry-failed", action="store_true")
    args = parser.parse_args()

    queue = list(read_rows(args.queue))
    if args.priority is not None:
        queue = [row for row in queue if int(row["priority"]) == args.priority]
    existing = list(read_rows(args.results)) if args.results.exists() else []
    completed = {
        row["expected_sha256"] for row in existing
        if not args.retry_failed or row["status"] in {"EXACT_SHA_ACQUIRED", "REJECTED_NONMATCHING_SHA"}
    }
    selected = [row for row in queue if row["sha256"] not in completed][:args.limit]
    by_sha = {row["expected_sha256"]: row for row in existing}
    for index, row in enumerate(selected, 1):
        print(f"[{index}/{len(selected)}] {row['sample_id']} {row['package_name']}", flush=True)
        result = attempt(row, args.metadata_dir, args.destination_dir)
        by_sha[result["expected_sha256"]] = result
        write_rows(args.results, list(by_sha.values()))
        print(f"  {result['status']} {result['error']}", flush=True)
    print(json.dumps({
        "selected": len(selected),
        "exact_sha_acquired": sum(row["status"] == "EXACT_SHA_ACQUIRED" for row in by_sha.values()),
        "results": str(args.results.resolve()),
    }, indent=2))


if __name__ == "__main__":
    main()
