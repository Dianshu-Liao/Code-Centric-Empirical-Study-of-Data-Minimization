#!/usr/bin/env python3
"""Build full-corpus inputs for LLM policy--code semantic comparison."""

from __future__ import annotations

import csv
import json
import random
from collections import Counter, defaultdict
from pathlib import Path


HERE = Path(__file__).resolve().parent
RISKY = HERE / "outputs" / "full_evidence_first" / "evidence_first_risky_pairs.csv"
CLAIMS = HERE / "inputs" / "policy" / "coded_claim_instances.csv"
OUT = HERE / "outputs" / "llm_semantic_classification"

SCENARIO_DEFINITIONS = {
    "PDM": "Permission Declaration Minimization: avoid declaring permissions not required by implemented functionality.",
    "PRM": "Permission Request Minimization: request a runtime permission only in the user-triggered context where it is needed.",
    "DAM": "Data Acquisition Minimization: avoid broad or unscoped retrieval when only specific fields or records are needed.",
    "DTM": "Data Transmission Minimization: transmit only required data and avoid unnecessary sensitive-source-to-network propagation.",
    "DLM": "Data Logging Minimization: avoid writing sensitive values to application or platform logs.",
    "DBM": "Data Backup Minimization: restrict Android backup to data needed for restoration rather than leaving eligible app data unrestricted by developer rules.",
    "DIM": "Data Identifiability Minimization: avoid weak cryptographic protection that fails to reduce exposure or identifiability.",
}


def read_rows(path: Path):
    with path.open(encoding="utf-8-sig", newline="") as handle:
        yield from csv.DictReader(handle)


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    risky_rows = list(read_rows(RISKY))
    if len(risky_rows) != 8392:
        raise SystemExit(f"Expected 8,392 risky pairs, found {len(risky_rows)}")

    claims_by_policy: dict[str, list[dict[str, object]]] = defaultdict(list)
    for row in read_rows(CLAIMS):
        claims_by_policy[row["sample_id"]].append({
            "clause_id": row["instance_id"],
            "text": row["sentence_text"],
            "claim_types": row["claim_types"].split(";") if row["claim_types"] else [],
            "specificity": row["specificity"],
            "apk_verifiability": row["apk_verifiability"],
        })

    risky_by_policy: dict[str, list[dict[str, str]]] = defaultdict(list)
    metadata: dict[str, dict[str, str]] = {}
    for row in risky_rows:
        sample_id = row["sample_id"]
        metadata[sample_id] = {
            "sample_id": sample_id,
            "apk_sha256": row["sha256"],
            "package_name": row["package_name"],
            "policy_capture_timestamp": row["selected_capture_timestamp"],
        }
        risky_by_policy[sample_id].append({
            "scenario": row["scenario"],
            "scenario_definition": SCENARIO_DEFINITIONS[row["scenario"]],
            "evidence_summary": row["code_evidence_summary"],
            "evidence_detail": row["code_evidence_detail"],
        })

    payloads = []
    pair_ids = set()
    for sample_id in sorted(risky_by_policy):
        scenarios = sorted(risky_by_policy[sample_id], key=lambda row: row["scenario"])
        for scenario in scenarios:
            pair = (sample_id, scenario["scenario"])
            if pair in pair_ids:
                raise AssertionError(f"Duplicate pair: {pair}")
            pair_ids.add(pair)
        payloads.append({
            **metadata[sample_id],
            "risky_scenarios": scenarios,
            "dm_clauses": claims_by_policy.get(sample_id, []),
        })

    if len(payloads) != 5874 or len(pair_ids) != 8392:
        raise AssertionError((len(payloads), len(pair_ids)))
    if sum(len(item["dm_clauses"]) for item in payloads) != sum(
        int(next(row["dm_clause_count"] for row in risky_rows if row["sample_id"] == item["sample_id"]))
        for item in payloads
    ):
        raise AssertionError("DM-clause inventory does not match policy metadata")

    full_path = OUT / "semantic_inputs.jsonl"
    with full_path.open("w", encoding="utf-8") as handle:
        for payload in payloads:
            handle.write(json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n")

    rng = random.Random(20260824)
    selected: list[dict[str, object]] = []
    selected_ids = set()
    for scenario in SCENARIO_DEFINITIONS:
        candidates = [p for p in payloads if any(s["scenario"] == scenario for s in p["risky_scenarios"])]
        candidates.sort(key=lambda p: (len(p["dm_clauses"]), p["sample_id"]))
        bins = [candidates[: len(candidates)//3], candidates[len(candidates)//3: 2*len(candidates)//3], candidates[2*len(candidates)//3:]]
        for bucket in bins:
            for payload in rng.sample(bucket, min(2, len(bucket))):
                if payload["sample_id"] not in selected_ids:
                    selected.append(payload)
                    selected_ids.add(payload["sample_id"])
    remaining = [p for p in payloads if p["sample_id"] not in selected_ids]
    rng.shuffle(remaining)
    selected.extend(remaining[: max(0, 60 - len(selected))])
    selected = selected[:60]

    with (OUT / "calibration_inputs_60.jsonl").open("w", encoding="utf-8") as handle:
        for payload in selected:
            handle.write(json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n")

    provisional_path = HERE / "outputs" / "risky_candidate_consistency_results.csv"
    provisional = list(read_rows(provisional_path))
    priority_by_pair = {
        (row["sample_id"], row["scenario"]): row["provisional_policy_code_label"]
        for row in provisional
    }
    hard_candidates = []
    for payload in payloads:
        labels = [
            priority_by_pair[(payload["sample_id"], scenario["scenario"])]
            for scenario in payload["risky_scenarios"]
        ]
        if "POTENTIAL_CONTRADICTION" in labels:
            priority = 0
        elif "NEEDS_POLICY_COMPARISON" in labels:
            priority = 1
        else:
            continue
        hard_candidates.append((priority, payload))
    hard_selected = []
    hard_ids = set()
    for priority in (0, 1):
        candidates = [payload for item_priority, payload in hard_candidates if item_priority == priority]
        rng.shuffle(candidates)
        target = 60 if priority == 0 else 60
        for payload in candidates:
            if payload["sample_id"] in hard_ids:
                continue
            hard_selected.append(payload)
            hard_ids.add(payload["sample_id"])
            if sum(1 for p in hard_selected if p in candidates) >= target:
                break
    hard_selected = hard_selected[:120]
    with (OUT / "calibration_hard_inputs_120.jsonl").open("w", encoding="utf-8") as handle:
        for payload in hard_selected:
            handle.write(json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n")

    char_counts = [len(json.dumps(p, ensure_ascii=False)) for p in payloads]
    clause_counts = [len(p["dm_clauses"]) for p in payloads]
    summary = {
        "apks": len(payloads),
        "apk_scenario_pairs": len(pair_ids),
        "dm_clauses_supplied": sum(clause_counts),
        "scenario_pairs": dict(Counter(s["scenario"] for p in payloads for s in p["risky_scenarios"])),
        "max_clauses_per_apk": max(clause_counts),
        "max_input_characters": max(char_counts),
        "mean_input_characters": round(sum(char_counts) / len(char_counts), 2),
        "calibration_apks": len(selected),
        "calibration_pairs": sum(len(p["risky_scenarios"]) for p in selected),
        "hard_calibration_apks": len(hard_selected),
        "hard_calibration_pairs": sum(len(p["risky_scenarios"]) for p in hard_selected),
    }
    (OUT / "input_summary.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
