#!/usr/bin/env python3
"""Acquire exact historical APKs from APKCombo when the archived SHA matches."""

from __future__ import annotations

import argparse
import csv
import hashlib
import html
import json
import re
import shutil
import subprocess
import tempfile
import time
import urllib.parse
import zipfile
from pathlib import Path


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
DEFAULT_QUEUE = HERE / "outputs" / "historical_apk_download_queue.csv"
DEFAULT_METADATA = ROOT / "privacy_policy_collection" / "raw_metadata"
DEFAULT_DESTINATION = HERE / "source_review" / "exact_apks"
DEFAULT_ATTEMPTS = HERE / "source_review" / "apkcombo_acquisition_results.csv"


FIELDS = [
    "sample_id", "package_name", "expected_sha256", "expected_version_code",
    "expected_version_name", "version_page", "status", "downloaded_sha256",
    "downloaded_bytes", "matched_file", "error",
]


def curl_text(url: str, *extra: str):
    return subprocess.check_output(
        ["curl", "-sSL", "--fail", "--retry", "2", "--max-time", "90", *extra, url],
        text=True,
    )


def sha256(path: Path):
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest().upper()


def read_rows(path: Path):
    with path.open(encoding="utf-8-sig", newline="") as handle:
        yield from csv.DictReader(handle)


def write_rows(path: Path, rows: list[dict]):
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=FIELDS)
        writer.writeheader()
        writer.writerows(rows)


def load_existing(path: Path):
    if not path.exists():
        return []
    return list(read_rows(path))


def metadata_for_sha(metadata_dir: Path, expected_sha: str):
    records = json.loads((metadata_dir / f"{expected_sha}.json").read_text(encoding="utf-8"))
    details = records[0]["details"]["appDetails"]
    return str(details["versionCode"]), str(details.get("versionString") or "")


def canonical_app_url(package_name: str):
    search = curl_text("https://apkcombo.com/search?q=" + urllib.parse.quote(package_name))
    matches = re.findall(r'<link rel="canonical" href="([^"]+)"', search)
    if not matches or package_name not in matches[0]:
        raise ValueError("no exact APKCombo package match")
    return matches[0]


def exact_version_page(app_url: str, version_name: str, version_code: str):
    old_versions_url = urllib.parse.urljoin(app_url, "old-versions/")
    page = curl_text(old_versions_url)
    entries = re.findall(
        r'<a class="ver-item" href="([^"]+)".*?'
        r'<span class="vername">([^<]+)</span>.*?'
        r'<div class="description">([^<]+)</div>',
        page,
        re.S,
    )
    exact_names = []
    for href, label, _ in entries:
        normalized_label = html.unescape(label).strip()
        if normalized_label.endswith(" " + version_name) or normalized_label == version_name:
            exact_names.append(urllib.parse.urljoin(app_url, html.unescape(href)))
    candidates = exact_names or [
        urllib.parse.urljoin(
            app_url,
            f"download/phone-{urllib.parse.quote(version_name.lower().replace(' ', '-'))}-apk",
        )
    ]
    for candidate in candidates:
        try:
            details = curl_text(candidate)
        except subprocess.CalledProcessError:
            continue
        codes = re.findall(r'<span class="vercode">\((\d+)\)</span>', details)
        if version_code in codes:
            return candidate, details
    raise ValueError("exact version code not found on APKCombo")


def variant_urls(version_page: str, details: str, package_name: str, version_name: str):
    links = [
        urllib.parse.urljoin("https://apkcombo.com", html.unescape(link))
        for link in re.findall(r'<a href="([^"]+)" class="variant"', details)
    ]
    if links:
        return links
    endpoint = re.search(r'fetchData\("([^"]+/dl)"\)', details)
    if not endpoint:
        return []
    response = curl_text(
        urllib.parse.urljoin(version_page, endpoint.group(1)),
        "-X", "POST", "-F", f"package_name={package_name}", "-F", f"version={version_name}",
    )
    return [
        urllib.parse.urljoin("https://apkcombo.com", html.unescape(link))
        for link in re.findall(r'<a href="([^"]+)" class="variant"', response)
    ]


def download_variant(url: str, package_name: str, destination: Path):
    token = subprocess.check_output(
        ["curl", "-sS", "-X", "POST", "https://apkcombo.com/checkin"], text=True
    ).strip()
    separator = "&" if "?" in url else "?"
    full_url = (
        f"{url}{separator}{token}&package_name={urllib.parse.quote(package_name)}&lang=en"
    )
    subprocess.run(
        ["curl", "-sSL", "--fail", "--retry", "2", "--max-time", "900", "-o", str(destination), full_url],
        check=True,
    )


def embedded_apks(artifact: Path, workdir: Path):
    if not zipfile.is_zipfile(artifact):
        return []
    with zipfile.ZipFile(artifact) as archive:
        names = [name for name in archive.namelist() if name.lower().endswith(".apk")]
        paths = []
        for index, name in enumerate(names):
            destination = workdir / f"embedded_{index:03d}_{Path(name).name}"
            with archive.open(name) as source, destination.open("wb") as target:
                shutil.copyfileobj(source, target)
            paths.append(destination)
        return paths


def attempt(row: dict, metadata_dir: Path, destination_dir: Path):
    expected_sha = row["sha256"].upper()
    result = {
        "sample_id": row["sample_id"],
        "package_name": row["package_name"],
        "expected_sha256": expected_sha,
        "expected_version_code": "",
        "expected_version_name": "",
        "version_page": "",
        "status": "FAILED",
        "downloaded_sha256": "",
        "downloaded_bytes": "",
        "matched_file": "",
        "error": "",
    }
    try:
        version_code, version_name = metadata_for_sha(metadata_dir, expected_sha)
        result["expected_version_code"] = version_code
        result["expected_version_name"] = version_name
        app_url = canonical_app_url(row["package_name"])
        version_page, details = exact_version_page(app_url, version_name, version_code)
        result["version_page"] = version_page
        urls = variant_urls(version_page, details, row["package_name"], version_name)
        if not urls:
            raise ValueError("no downloadable variants")
        last_hash = ""
        last_size = 0
        with tempfile.TemporaryDirectory(prefix="exact_apk_") as temporary:
            workdir = Path(temporary)
            for index, url in enumerate(urls):
                artifact = workdir / f"variant_{index:03d}.bin"
                download_variant(url, row["package_name"], artifact)
                candidates = [artifact, *embedded_apks(artifact, workdir)]
                for candidate in candidates:
                    candidate_hash = sha256(candidate)
                    last_hash = candidate_hash
                    last_size = candidate.stat().st_size
                    if candidate_hash != expected_sha:
                        continue
                    destination_dir.mkdir(parents=True, exist_ok=True)
                    matched = destination_dir / f"{expected_sha}.apk"
                    shutil.copy2(candidate, matched)
                    result.update({
                        "status": "EXACT_SHA_ACQUIRED",
                        "downloaded_sha256": candidate_hash,
                        "downloaded_bytes": candidate.stat().st_size,
                        "matched_file": str(matched.resolve()),
                    })
                    return result
        result.update({
            "status": "REJECTED_NONMATCHING_SHA",
            "downloaded_sha256": last_hash,
            "downloaded_bytes": last_size,
        })
    except Exception as error:
        result["error"] = str(error)
    return result


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--queue", type=Path, default=DEFAULT_QUEUE)
    parser.add_argument("--metadata-dir", type=Path, default=DEFAULT_METADATA)
    parser.add_argument("--destination-dir", type=Path, default=DEFAULT_DESTINATION)
    parser.add_argument("--results", type=Path, default=DEFAULT_ATTEMPTS)
    parser.add_argument("--priority", type=int)
    parser.add_argument("--limit", type=int, default=10)
    parser.add_argument("--sleep", type=float, default=1.0)
    parser.add_argument("--retry-failed", action="store_true")
    args = parser.parse_args()

    queue = list(read_rows(args.queue))
    if args.priority is not None:
        queue = [row for row in queue if int(row["priority"]) == args.priority]
    existing = load_existing(args.results)
    completed = {
        row["expected_sha256"] for row in existing
        if not args.retry_failed or row["status"] in {"EXACT_SHA_ACQUIRED", "REJECTED_NONMATCHING_SHA"}
    }
    selected = [row for row in queue if row["sha256"] not in completed][: args.limit]
    by_sha = {row["expected_sha256"]: row for row in existing}
    for index, row in enumerate(selected, 1):
        print(f"[{index}/{len(selected)}] {row['sample_id']} {row['package_name']}", flush=True)
        result = attempt(row, args.metadata_dir, args.destination_dir)
        by_sha[result["expected_sha256"]] = result
        write_rows(args.results, list(by_sha.values()))
        print(f"  {result['status']} {result['error']}", flush=True)
        time.sleep(args.sleep)
    print(json.dumps({
        "selected": len(selected),
        "exact_sha_acquired": sum(
            row["status"] == "EXACT_SHA_ACQUIRED" for row in by_sha.values()
        ),
        "results": str(args.results.resolve()),
    }, indent=2))


if __name__ == "__main__":
    main()
