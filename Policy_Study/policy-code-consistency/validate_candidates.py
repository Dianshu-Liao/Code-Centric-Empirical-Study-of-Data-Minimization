#!/usr/bin/env python3
import csv
import json
import re
from collections import Counter
from pathlib import Path


HERE = Path(__file__).resolve().parent
DATA = HERE / "data"
SHA256 = re.compile(r"^[0-9A-F]{64}$")
EXPECTED_SCENARIOS = {
    "PDM": 1_371,
    "PRM": 1_421,
    "DAM": 161,
    "DTM": 634,
    "DLM": 521,
    "DBM": 4_282,
    "DIM": 2,
}
EXPECTED_CLASSIFICATIONS = {
    "OMISSION": 6_411,
    "UNDERSPECIFICATION": 1_884,
    "CONTRADICTION": 92,
    "ACCURATELY_DISCLOSED": 5,
}
EXPECTED_PRIMARY_PATTERNS = {
    "CONTRADICTION:DATA_SCOPE": 3,
    "CONTRADICTION:PERMISSION_SCOPE": 1,
    "CONTRADICTION:PROCESSING_BOUNDARY": 78,
    "CONTRADICTION:PROCESSING_CONDITION": 10,
    "OMISSION:COMPLETE_OMISSION": 6_411,
    "UNDERSPECIFICATION:CONDITION": 393,
    "UNDERSPECIFICATION:DATA_SCOPE": 271,
    "UNDERSPECIFICATION:NECESSITY": 2,
    "UNDERSPECIFICATION:OPERATION_SCOPE": 1_217,
    "UNDERSPECIFICATION:PURPOSE": 1,
}
PROHIBITED_COLUMNS = {
    "privacy_policy_url",
    "raw_content",
    "text_content",
    "code_evidence_summary",
    "code_evidence_detail",
    "top_matched_instance_ids",
    "classification_reason",
    "verified_final_pattern",
}


def read_rows(path):
    with path.open(newline="", encoding="utf-8-sig") as handle:
        return list(csv.DictReader(handle))


def main():
    rows = read_rows(DATA / "candidate_manifest.csv")
    assert len(rows) == 8_392
    assert not (set(rows[0]) & PROHIBITED_COLUMNS)
    assert len({row["candidate_id"] for row in rows}) == len(rows)
    assert len({row["apk_sha256"] for row in rows}) == 5_874
    assert all(SHA256.fullmatch(row["apk_sha256"]) for row in rows)
    assert all(row["artifact_role"] == "evidence_first_candidate" for row in rows)
    assert all(row["final_labels_complete"] == "false" for row in rows)
    assert Counter(row["scenario"] for row in rows) == EXPECTED_SCENARIOS
    assert sum(row["code_decompilation_required"] == "YES" for row in rows) == 4_089
    assert sum(
        row["policy_scope_source_review_required"] == "YES" for row in rows
    ) == 5_447
    final_root = DATA
    final_rows = read_rows(final_root / "final_taxonomy_results.csv")
    assert len(final_rows) == 8_392
    assert len({(row["sample_id"], row["scenario"]) for row in final_rows}) == 8_392
    assert Counter(row["final_classification"] for row in final_rows) == EXPECTED_CLASSIFICATIONS
    assert "INCONCLUSIVE" not in {row["final_classification"] for row in final_rows}
    primary_patterns = Counter(
        f'{row["final_classification"]}:{row["primary_pattern"]}'
        for row in final_rows
        if row["primary_pattern"]
    )
    assert primary_patterns == EXPECTED_PRIMARY_PATTERNS
    assert all(SHA256.fullmatch(row["apk_sha256"]) for row in final_rows)
    candidate_by_pair = {
        (row["sample_id"], row["scenario"]): row for row in rows
    }
    final_by_pair = {
        (row["sample_id"], row["scenario"]): row for row in final_rows
    }
    assert candidate_by_pair.keys() == final_by_pair.keys()
    assert all(
        candidate_by_pair[pair]["apk_sha256"] == final_by_pair[pair]["apk_sha256"]
        and candidate_by_pair[pair]["package_name"] == final_by_pair[pair]["package_name"]
        for pair in candidate_by_pair
    )
    final_summary = json.loads(
        (final_root / "final_taxonomy_summary.json").read_text(encoding="utf-8")
    )
    assert final_summary["pairs"] == 8_392
    assert final_summary["classification_counts"] == EXPECTED_CLASSIFICATIONS
    assert final_summary["primary_pattern_counts"] == EXPECTED_PRIMARY_PATTERNS
    print(
        "Policy-code validation passed: 8,392 candidates and canonical final labels "
        "(6,411 omission; 1,884 underspecification; 92 contradiction; 5 accurate)."
    )


if __name__ == "__main__":
    main()