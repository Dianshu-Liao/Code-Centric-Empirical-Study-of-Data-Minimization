#!/usr/bin/env python3

import argparse
import csv
import json
import sys
from pathlib import Path

from poligraph_semantic_tree import build_semantic_tree


ANALYSIS_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_INPUT = ANALYSIS_ROOT / "work/privacy_policy_with_text.csv"
DEFAULT_OUTPUT_ROOT = ANALYSIS_ROOT / "work/policy_analysis_workspace_8245"


def text_values(tree: dict) -> list[str]:
    values = []

    def walk(node) -> None:
        if not isinstance(node, dict):
            return
        if node.get("role") == "text":
            value = node.get("name", "")
            if value:
                values.append(value)
        for child in node.get("children", []):
            walk(child)

    walk(tree)
    return values


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Prepare independently acquired policy text for PoliGraph."
    )
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT)
    parser.add_argument("--output-root", type=Path, default=DEFAULT_OUTPUT_ROOT)
    args = parser.parse_args()

    csv.field_size_limit(sys.maxsize)
    args.output_root.mkdir(parents=True, exist_ok=True)
    manifest_rows = []

    with args.input.open(newline="", encoding="utf-8-sig") as input_file:
        for index, row in enumerate(csv.DictReader(input_file), start=1):
            sample_id = f"policy_{index:05d}"
            workdir = args.output_root / sample_id
            workdir.mkdir(parents=True, exist_ok=True)
            tree, input_mode = build_semantic_tree(
                row.get("raw_content", ""), row.get("text_content", "")
            )
            values = text_values(tree)
            (workdir / "input.txt").write_text(
                row.get("text_content", ""), encoding="utf-8"
            )
            (workdir / "accessibility_tree.json").write_text(
                json.dumps(tree, ensure_ascii=False), encoding="utf-8"
            )
            manifest_rows.append(
                {
                    "sample_id": sample_id,
                    "sha256": row["sha256"],
                    "pkg_name": row["pkg_name"],
                    "upload_date": row["upload_date"],
                    "privacy_policy_url": row["privacy_policy_url"],
                    "selected_capture_timestamp": row[
                        "selected_capture_timestamp"
                    ],
                    "input_mode": input_mode,
                    "text_length": len(row.get("text_content", "")),
                    "semantic_text_node_count": len(values),
                    "max_text_node_words": max(
                        (len(value.split()) for value in values), default=0
                    ),
                }
            )

    manifest = args.output_root / "manifest.csv"
    with manifest.open("w", newline="", encoding="utf-8") as output_file:
        writer = csv.DictWriter(output_file, fieldnames=manifest_rows[0].keys())
        writer.writeheader()
        writer.writerows(manifest_rows)

    print(f"Prepared {len(manifest_rows)} policies in {args.output_root}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
