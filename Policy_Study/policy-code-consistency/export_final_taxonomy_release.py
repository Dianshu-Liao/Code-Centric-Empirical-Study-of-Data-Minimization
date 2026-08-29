#!/usr/bin/env python3
import argparse
import hashlib
import json
import re
from collections import Counter
from pathlib import Path


HERE = Path(__file__).resolve().parent
DEFAULT_OUTPUT = HERE / "data/final_taxonomy"
SHA256 = re.compile(r"^[0-9A-F]{64}$")
EXCLUDED_FIELDS = (
    "matched_clause_ids",
    "reason",
    "first_classification",
    "second_classification",
    "subpattern_reason",
    "subpattern_confidence",
)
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


def file_sha256(path):
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main():
    parser = argparse.ArgumentParser(
        description="Export the text-free canonical policy-code final taxonomy."
    )
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--summary", type=Path, required=True)
    parser.add_argument("--output-dir", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()

    import csv
    with args.source.open(newline="", encoding="utf-8-sig") as handle:
        source_rows = list(csv.DictReader(handle))
    source_summary = json.loads(args.summary.read_text(encoding="utf-8"))
    assert len(source_rows) == source_summary["pairs"] == 8_392
    assert Counter(row["final_classification"] for row in source_rows) == EXPECTED_CLASSIFICATIONS
    assert source_summary["classification_counts"] == EXPECTED_CLASSIFICATIONS
    assert source_summary["primary_pattern_counts"] == EXPECTED_PRIMARY_PATTERNS
    assert all(SHA256.fullmatch(row["apk_sha256"]) for row in source_rows)
    assert len({(row["sample_id"], row["scenario"]) for row in source_rows}) == 8_392

    args.output_dir.mkdir(parents=True, exist_ok=True)
    (args.output_dir / "final_taxonomy_summary.json").write_text(
        json.dumps(source_summary, indent=2) + "\n", encoding="utf-8"
    )
    provenance = {
        "artifact_role": "canonical_final_policy_code_taxonomy",
        "source_results_sha256": file_sha256(args.source),
        "source_summary_sha256": file_sha256(args.summary),
        "canonical_results": str(args.source),
        "released_rows": len(source_rows),
        "released_fields": list(source_rows[0]),
        "excluded_text_or_intermediate_fields": list(EXCLUDED_FIELDS),
        "exclusion_reason": (
            "Rationale and clause-link fields can quote policy or code evidence; "
            "first/second-pass fields are intermediate model outputs."
        ),
    }
    (args.output_dir / "release_provenance.json").write_text(
        json.dumps(provenance, indent=2) + "\n", encoding="utf-8"
    )
    print(json.dumps(source_summary, indent=2))


if __name__ == "__main__":
    main()