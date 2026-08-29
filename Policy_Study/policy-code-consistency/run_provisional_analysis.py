#!/usr/bin/env python3
"""Build a provisional code-first policy–code consistency dataset.

The unit of analysis is APK SHA-256 × DM scenario. Static evidence is
aggregated from the large-scale APK analysis, then matched only against the
DM clauses already identified for the temporally aligned privacy policy.
No provisional label is promoted to a verified contradiction without source
review.
"""

from __future__ import annotations

import argparse
import csv
import json
import re
from collections import Counter, defaultdict
from pathlib import Path


HERE = Path(__file__).resolve().parent
RESULTS = HERE / "statistic_results"
POLICY_SENTENCES = HERE / "inputs" / "policy" / "all_8245_sentence_labels.csv"
PREDICTIONS = HERE / "inputs" / "policy" / "structured_pass_predictions.csv"
CLAIMS = HERE / "inputs" / "policy" / "coded_claim_instances.csv"
MANUAL_SOURCE_REVIEWS = HERE / "source_review" / "manual_source_reviews.csv"

SCENARIOS = ("PDM", "PRM", "DAM", "DTM", "DLM", "DBM", "KSM", "BHM", "DIM", "RTM")

PATTERNS = {
    "PDM": re.compile(r"permission|manifest|access (?:to )?(?:camera|microphone|location|contacts|storage|photos|sensor|bluetooth|sms)", re.I),
    "PRM": re.compile(r"permission|prompt|authori[sz]ation|when you (?:use|enable|choose|access|record)|ask(?:ed|ing)? (?:you|for)", re.I),
    "DAM": re.compile(r"collect|access|query|obtain|retrieve|necessary|required|only (?:the )?(?:data|information)", re.I),
    "DTM": re.compile(r"transmit|send|share|disclos|recipient|third part|server|upload|outside (?:your|the) device|stored? locally|on (?:your|the) device", re.I),
    "DLM": re.compile(r"log(?:ging|s|ged)?|debug|diagnostic|crash|user input|device identifier", re.I),
    "DBM": re.compile(r"backup|back up|restore|cloud|local(?:ly)?|on (?:your|the) device|outside (?:your|the) device|remain(?:s|ed)? on (?:your|the) device", re.I),
    "KSM": re.compile(r"key(?:store)?|cryptographic|credential|password|hardware.backed|security", re.I),
    "BHM": re.compile(r"biometric|fingerprint|face (?:id|recognition)|authentication", re.I),
    "DIM": re.compile(r"encrypt|anonym|de.identif|pseudonym|cipher|security", re.I),
    "RTM": re.compile(r"retain|retention|delete|deletion|erase|destroy|expire|period|as long as|necessary", re.I),
}

TYPE_HINTS = {
    "PDM": {"permission_minimization"},
    "PRM": {"permission_minimization", "processing_condition"},
    "DAM": {"data_scope", "processing_condition"},
    "DTM": {"recipient_or_access_scope", "storage_location", "data_scope", "purpose_limitation"},
    "DLM": {"data_scope", "purpose_limitation", "retention_limitation"},
    "DBM": {"storage_location", "data_scope"},
    "KSM": {"identifiability_reduction", "storage_location"},
    "BHM": {"data_scope", "processing_condition", "identifiability_reduction"},
    "DIM": {"identifiability_reduction"},
    "RTM": {"retention_limitation", "deletion_or_anonymization"},
}

TYPE_ONLY_MATCH_SCENARIOS = {"PDM", "PRM", "DIM", "RTM"}

DENIAL_PATTERNS = {
    "PDM": re.compile(r"(?:do not|does not|never|no) (?:request|require|use).{0,40}permission|(?:little|few|minimum).{0,20}(?:or no )?permissions?", re.I),
    "PRM": re.compile(r"only (?:ask|request).{0,50}(?:when|after|if you)", re.I),
    "DAM": re.compile(r"(?:do not|does not|never) collect|collect only|only collect", re.I),
    "DTM": re.compile(r"(?:do not|does not|never) (?:send|share|transmit|disclose|upload)|only (?:stored|processed) (?:locally|on)", re.I),
    "DLM": re.compile(r"(?:do not|does not|never) (?:log|record|retain)", re.I),
    "DBM": re.compile(r"(?:stored|saved|remain|retained).{0,30}only.{0,15}(?:locally|device)|only (?:stored|saved|remain|retained).{0,30}(?:locally|device)|never (?:leave|leaves|sent outside).{0,20}device", re.I),
    "KSM": re.compile(r"(?:keys?|credentials?|passwords?).{0,40}(?:never|not).{0,20}(?:stored|accessible|exported)", re.I),
    "BHM": re.compile(r"(?:do not|does not|never) (?:access|store|collect|transmit).{0,30}(?:biometric|fingerprint|face)", re.I),
    "DIM": re.compile(r"(?:all|always).{0,30}encrypt|never.{0,20}(?:unencrypted|plain text)", re.I),
    "RTM": re.compile(r"(?:delete|erase|destroy).{0,50}(?:immediately|after|within|when)|retain only", re.I),
}


def read_rows(path: Path):
    with path.open(encoding="utf-8-sig", newline="") as handle:
        yield from csv.DictReader(handle)


def write_rows(path: Path, rows: list[dict], fields: list[str] | None = None):
    path.parent.mkdir(parents=True, exist_ok=True)
    if fields is None:
        fields = list(rows[0]) if rows else []
    with path.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=fields, extrasaction="ignore")
        writer.writeheader()
        writer.writerows(rows)


def load_manually_resolved_keys():
    if not MANUAL_SOURCE_REVIEWS.exists():
        return set()
    return {
        (row["sample_id"], row["scenario"])
        for row in read_rows(MANUAL_SOURCE_REVIEWS)
    }


def apk_id(row: dict) -> str:
    value = row.get("apk_folder_name") or row.get("apk_dir") or ""
    return value.rstrip("/").split("/")[-1].upper()


def join_values(values, limit=80):
    cleaned = []
    for value in values:
        value = str(value or "").strip()
        if value and value.lower() != "nan" and value not in cleaned:
            cleaned.append(value)
    return " ||| ".join(cleaned[:limit])


def build_policy_universe():
    successful_ids = set()
    for row in read_rows(PREDICTIONS):
        successful_ids.add(row["sample_id"])
    universe = {}
    for row in read_rows(POLICY_SENTENCES):
        sample_id = row["sample_id"]
        if sample_id not in successful_ids or sample_id in universe:
            continue
        universe[sample_id] = {
            "sample_id": sample_id,
            "sha256": row["sha256"].upper(),
            "package_name": row["pkg_name"],
            "privacy_policy_url": row["privacy_policy_url"],
            "apk_upload_date": row["upload_date"],
            "selected_capture_timestamp": row["selected_capture_timestamp"],
            "dm_clause_count": 0,
        }
    for row in read_rows(CLAIMS):
        universe[row["sample_id"]]["dm_clause_count"] += 1
    return universe


def add_evidence(store, sha, scenario, status, confidence, review, summary, detail=None):
    if not sha:
        return
    key = (sha.upper(), scenario)
    item = store.setdefault(key, {
        "sha256": sha.upper(),
        "scenario": scenario,
        "evidence_status": status,
        "static_confidence": confidence,
        "review_requirement": review,
        "evidence_count": 0,
        "evidence_summaries": [],
        "evidence_details": [],
    })
    item["evidence_count"] += 1
    item["evidence_summaries"].append(summary)
    if detail:
        item["evidence_details"].append(detail)


def build_evidence():
    evidence = {}

    for row in read_rows(RESULTS / "overclaim_results.csv"):
        count = int(row["overdeclared_permissions_count"] or 0)
        if count:
            add_evidence(evidence, apk_id(row), "PDM", "RISKY_CANDIDATE", "medium", "NEEDS_DECOMPILATION", f"{count} potentially overdeclared permission(s)", row["overdeclared_permissions"])

    for row in read_rows(RESULTS / "wrong_timing_results.csv"):
        wrong_calls = int(row.get("timing_wrong_count") or 0)
        aligned_calls = int(row.get("timing_yes_count") or 0)
        detail = json.dumps({
            "wrong_call_count": wrong_calls,
            "aligned_call_count": aligned_calls,
            "identified_permissions": row.get("wrong_timing_permissions", ""),
        }, ensure_ascii=False)
        if wrong_calls:
            add_evidence(evidence, apk_id(row), "PRM", "RISKY_CANDIDATE", "medium", "NEEDS_DECOMPILATION", f"{wrong_calls} potentially premature permission request invocation(s)", detail)
        elif aligned_calls:
            add_evidence(evidence, apk_id(row), "PRM", "ALIGNED_EVIDENCE", "medium", "NEEDS_DECOMPILATION", f"{aligned_calls} user-context permission request invocation(s)", detail)

    for row in read_rows(RESULTS / "data_acquisition_results.csv"):
        count = int(row["list1_apis_count"] or 0) + int(row["list2_apis_count"] or 0)
        if count:
            detail = join_values([row.get("list1_apis"), row.get("list2_apis")])
            add_evidence(evidence, apk_id(row), "DAM", "RISKY_CANDIDATE", "medium", "NEEDS_DECOMPILATION", f"{count} broad-retrieval API invocation(s)", detail)

    for filename, scenario, label in (
        ("data_transmission_source_to_sink_flows.csv", "DTM", "sensitive-source-to-network flow"),
        ("analysis_logAPIs_results.csv", "DLM", "sensitive-source-to-log flow"),
    ):
        for row in read_rows(RESULTS / filename):
            detail = json.dumps({
                "flow_id": row.get("flow_id"),
                "source_api": row.get("source_api"),
                "source_method": row.get("source_method"),
                "sink_api": row.get("sink_api"),
                "sink_method": row.get("sink_method"),
            }, ensure_ascii=False)
            add_evidence(evidence, apk_id(row), scenario, "RISKY_CANDIDATE", "medium", "NEEDS_DECOMPILATION", label, detail)

    for row in read_rows(RESULTS / "analysis_backup_explicitly_configuration.csv"):
        if row["backup_status"] == "Does not comply":
            add_evidence(evidence, apk_id(row), "DBM", "RISKY_CANDIDATE", "medium", "NEEDS_DECOMPILATION", row["backup_reason"], f"scenario={row['backup_scenario']}; allowBackup={row['allowBackup']}")
        elif str(row.get("backup_scenario")) == "1":
            add_evidence(evidence, apk_id(row), "DBM", "ALIGNED_EVIDENCE", "high", "POLICY_REVIEW", row["backup_reason"], f"scenario={row['backup_scenario']}; allowBackup={row['allowBackup']}")
        else:
            add_evidence(evidence, apk_id(row), "DBM", "UNCLASSIFIED_EVIDENCE", "medium", "NEEDS_DECOMPILATION", "Backup enabled with app-defined rules requiring scope review", f"scenario={row['backup_scenario']}; allowBackup={row['allowBackup']}; {row['backup_reason']}")

    for row in read_rows(RESULTS / "keystore_usage.csv"):
        text = " ".join((row.get("tgtSignature", ""), row.get("call_site", "")))
        if "AndroidKeyStore" in text:
            status, confidence = "ALIGNED_EVIDENCE", "high"
        else:
            status, confidence = "UNCLASSIFIED_EVIDENCE", "low"
        add_evidence(evidence, apk_id(row), "KSM", status, confidence, "NEEDS_DECOMPILATION", "KeyStore API usage", text)

    for row in read_rows(RESULTS / "biometric_auth_usage.csv"):
        add_evidence(evidence, apk_id(row), "BHM", "ALIGNED_EVIDENCE", "high", "POLICY_REVIEW", "Platform biometric API usage", join_values([row.get("api"), row.get("call_site")]))

    weak_crypto = re.compile(r"(?:^|[./_$])(des|3des|desede|ecb)(?:$|[./_$])|encryptdes|decryptdes|DES/|/ECB/", re.I)
    for row in read_rows(RESULTS / "encryption_related_apis_usage.csv"):
        text = join_values([row.get("signature"), row.get("method_name"), row.get("params")])
        if weak_crypto.search(text):
            status, confidence, review = "RISKY_CANDIDATE", "high", "POLICY_REVIEW"
            summary = "Weak or unsuitable cryptographic primitive detected"
        else:
            status, confidence, review = "UNCLASSIFIED_EVIDENCE", "low", "NEEDS_DECOMPILATION"
            summary = "Encryption-related API usage"
        add_evidence(evidence, apk_id(row), "DIM", status, confidence, review, summary, text)

    for row in read_rows(RESULTS / "data_retention_analysis_results.csv"):
        count = int(row["cleanup_apis_count"] or 0)
        if count:
            detail = join_values([row.get("src_signatures_cleanup"), row.get("tgt_signatures_cleanup")])
            add_evidence(evidence, apk_id(row), "RTM", "ALIGNED_EVIDENCE", "medium", "NEEDS_DECOMPILATION", f"{count} cleanup API invocation(s)", detail)

    if MANUAL_SOURCE_REVIEWS.exists():
        for row in read_rows(MANUAL_SOURCE_REVIEWS):
            if row["verified_code_status"] != "RISKY":
                continue
            key = (row["sha256"].upper(), row["scenario"])
            if key in evidence:
                evidence[key]["evidence_status"] = "RISKY_CANDIDATE"
                evidence[key]["static_confidence"] = "high"
                evidence[key]["review_requirement"] = "SOURCE_REVIEWED"
                evidence[key]["evidence_summaries"].append("Exact-SHA source-confirmed risky behavior")
                evidence[key]["evidence_details"].append(row["code_evidence"])
            else:
                add_evidence(
                    evidence, row["sha256"], row["scenario"], "RISKY_CANDIDATE",
                    "high", "SOURCE_REVIEWED", "Exact-SHA source-confirmed risky behavior",
                    row["code_evidence"],
                )

    return evidence


def evidence_rows_for_policies(universe, evidence):
    by_sha = {row["sha256"]: row for row in universe.values()}
    rows = []
    for (sha, scenario), item in sorted(evidence.items()):
        policy = by_sha.get(sha)
        if not policy:
            continue
        rows.append({
            **{key: policy[key] for key in ("sample_id", "sha256", "package_name", "privacy_policy_url", "apk_upload_date", "selected_capture_timestamp", "dm_clause_count")},
            "scenario": scenario,
            "evidence_status": item["evidence_status"],
            "static_confidence": item["static_confidence"],
            "review_requirement": item["review_requirement"],
            "evidence_count": item["evidence_count"],
            "code_evidence_summary": join_values(item["evidence_summaries"]),
            "code_evidence_detail": join_values(item["evidence_details"], limit=30),
        })
    return rows


def match_claims(evidence_rows, max_per_pair):
    pairs = {(row["sample_id"], row["scenario"]): row for row in evidence_rows}
    candidates = defaultdict(list)
    for claim in read_rows(CLAIMS):
        sample_id = claim["sample_id"]
        text = claim["sentence_text"]
        claim_types = set(filter(None, claim["claim_types"].split(";")))
        for scenario in SCENARIOS:
            key = (sample_id, scenario)
            if key not in pairs:
                continue
            keyword_match = bool(PATTERNS[scenario].search(text))
            type_match = bool(claim_types & TYPE_HINTS[scenario])
            if not keyword_match and not (type_match and scenario in TYPE_ONLY_MATCH_SCENARIOS):
                continue
            score = int(keyword_match) + int(type_match)
            explicit_boundary = bool(DENIAL_PATTERNS[scenario].search(text))
            candidates[key].append((
                -score,
                {"specific": 0, "mixed": 1, "generic": 2}.get(claim["specificity"], 3),
                {"direct_candidate": 0, "partial": 1, "not_verifiable": 2}.get(claim["apk_verifiability"], 3),
                claim["instance_id"],
                {
                    "sample_id": sample_id,
                    "sha256": claim["sha256"],
                    "package_name": claim["pkg_name"],
                    "scenario": scenario,
                    "instance_id": claim["instance_id"],
                    "sentence_id": claim["sentence_id"],
                    "match_score": score,
                    "keyword_match": int(keyword_match),
                    "type_match": int(type_match),
                    "explicit_boundary_language": int(explicit_boundary),
                    "claim_types": claim["claim_types"],
                    "specificity": claim["specificity"],
                    "apk_verifiability": claim["apk_verifiability"],
                    "practice_scope": claim["practice_scope"],
                    "data_operation": claim["data_operation"],
                    "limit_dimension": claim["limit_dimension"],
                    "dm_clause": text,
                },
            ))
    output = []
    for key in candidates:
        candidates[key].sort(key=lambda item: item[:4])
        output.extend(item[4] for item in candidates[key][:max_per_pair])
    return output


def classify(evidence_rows, candidate_rows):
    by_pair = defaultdict(list)
    for row in candidate_rows:
        by_pair[(row["sample_id"], row["scenario"])].append(row)
    output = []
    for row in evidence_rows:
        matched = by_pair[(row["sample_id"], row["scenario"])]
        explicit = [claim for claim in matched if int(claim["explicit_boundary_language"])]
        if not matched:
            label = "POLICY_SILENCE_CANDIDATE"
            reason = "No identified DM clause matched this scenario by claim type or scenario vocabulary."
        elif row["evidence_status"] == "RISKY_CANDIDATE" and explicit:
            label = "POTENTIAL_CONTRADICTION"
            reason = "At least one matched DM clause uses explicit limiting or denial language; code review and clause comparison are required."
        else:
            label = "NEEDS_POLICY_COMPARISON"
            reason = "Relevant DM clauses exist, but automated retrieval cannot establish support or granularity alignment."
        review_tags = []
        if row["review_requirement"] == "NEEDS_DECOMPILATION":
            review_tags.append("NEEDS_DECOMPILATION")
        if label != "POLICY_SILENCE_CANDIDATE":
            review_tags.append("NEEDS_CLAUSE_REVIEW")
        if explicit and len(matched) > len(explicit):
            review_tags.append("CHECK_INTERNAL_POLICY_CONSISTENCY")
        output.append({
            **row,
            "provisional_policy_code_label": label,
            "matched_dm_clause_count": len(matched),
            "explicit_boundary_clause_count": len(explicit),
            "top_matched_instance_ids": join_values([claim["instance_id"] for claim in matched], limit=10),
            "review_tags": ";".join(review_tags),
            "classification_reason": reason,
        })
    return output


def write_summaries(output_dir, universe, evidence_rows, classified, verified_rows=None):
    verified_rows = verified_rows or []
    resolved_keys = {(row["sample_id"], row["scenario"]) for row in verified_rows}
    unresolved = [row for row in classified if (row["sample_id"], row["scenario"]) not in resolved_keys]
    scenario_rows = []
    for scenario in SCENARIOS:
        rows = [row for row in classified if row["scenario"] == scenario]
        unresolved_rows = [row for row in rows if (row["sample_id"], row["scenario"]) not in resolved_keys]
        statuses = Counter(row["evidence_status"] for row in rows)
        labels = Counter(row["provisional_policy_code_label"] for row in rows)
        scenario_rows.append({
            "scenario": scenario,
            "apk_scenario_pairs": len(rows),
            "risky_candidates": statuses["RISKY_CANDIDATE"],
            "aligned_evidence": statuses["ALIGNED_EVIDENCE"],
            "unclassified_evidence": statuses["UNCLASSIFIED_EVIDENCE"],
            "policy_silence_candidates": labels["POLICY_SILENCE_CANDIDATE"],
            "potential_contradictions": labels["POTENTIAL_CONTRADICTION"],
            "needs_policy_comparison": labels["NEEDS_POLICY_COMPARISON"],
            "needs_decompilation": sum("NEEDS_DECOMPILATION" in row["review_tags"] for row in rows),
            "unresolved_pairs": len(unresolved_rows),
            "unresolved_needs_decompilation": sum(
                "NEEDS_DECOMPILATION" in row["review_tags"] for row in unresolved_rows
            ),
        })
    write_rows(output_dir / "scenario_summary.csv", scenario_rows)

    overview = {
        "successfully_analyzed_policies": len(universe),
        "policies_with_dm_clauses": sum(row["dm_clause_count"] > 0 for row in universe.values()),
        "policies_without_dm_clauses": sum(row["dm_clause_count"] == 0 for row in universe.values()),
        "apk_scenario_evidence_pairs": len(evidence_rows),
        "apps_with_evidence": len({row["sha256"] for row in evidence_rows}),
        "risky_candidate_pairs": sum(row["evidence_status"] == "RISKY_CANDIDATE" for row in classified),
        "policy_silence_candidates": sum(row["provisional_policy_code_label"] == "POLICY_SILENCE_CANDIDATE" for row in classified),
        "potential_contradictions": sum(row["provisional_policy_code_label"] == "POTENTIAL_CONTRADICTION" for row in classified),
        "needs_decompilation": sum("NEEDS_DECOMPILATION" in row["review_tags"] for row in classified),
        "unresolved_needs_decompilation": sum(
            "NEEDS_DECOMPILATION" in row["review_tags"] for row in unresolved
        ),
        "direct_dm_clause_silence_pairs": sum(
            row["evidence_status"] == "RISKY_CANDIDATE" and int(row["dm_clause_count"]) == 0
            for row in classified
        ),
        "verified_policy_code_results": len(verified_rows),
        "verified_contradictions": sum(row["final_pattern"] == "CONTRADICTION" for row in verified_rows),
        "verified_supported": sum(row["final_pattern"] == "SUPPORTED" for row in verified_rows),
        "verified_policy_silence": sum(row["final_pattern"] == "POLICY_SILENCE" for row in verified_rows),
        "unresolved_potential_contradictions": sum(row["provisional_policy_code_label"] == "POTENTIAL_CONTRADICTION" for row in unresolved),
    }
    (output_dir / "run_summary.json").write_text(json.dumps(overview, indent=2) + "\n", encoding="utf-8")

    risky = [row for row in classified if row["evidence_status"] == "RISKY_CANDIDATE"]
    risky_source_review = [
        row for row in risky
        if "NEEDS_DECOMPILATION" in row["review_tags"]
        and (row["sample_id"], row["scenario"]) not in resolved_keys
    ]
    report = f"""# Provisional Policy–Code Consistency Analysis

## Scope

- Successfully analyzed, temporally aligned policies: **{overview['successfully_analyzed_policies']:,}**
- Identified DM clauses: **{sum(row['dm_clause_count'] for row in universe.values()):,}** across **{overview['policies_with_dm_clauses']:,}** policies
- Unit of analysis: exact historical **APK SHA-256 × DM scenario**
- APK–scenario evidence pairs covered by these policies: **{overview['apk_scenario_evidence_pairs']:,}** across **{overview['apps_with_evidence']:,}** APKs

## First-Pass Results

- Static risky-candidate pairs: **{overview['risky_candidate_pairs']:,}**
- Risky candidates requiring decompilation/source review: **{len(risky_source_review):,}**
- No matched identified DM clause: **{overview['policy_silence_candidates']:,}** pairs
- Explicit limiting/denial language requiring contradiction review: **{overview['potential_contradictions']:,}** pairs
- Risky pairs whose policy contains zero identified DM clauses: **{overview['direct_dm_clause_silence_pairs']:,}**
- Verified policy–code results: **{overview['verified_policy_code_results']:,}** ({overview['verified_contradictions']:,} contradictions, {overview['verified_supported']:,} supported, and {overview['verified_policy_silence']:,} policy-silent implementation details)
- Unresolved potential contradictions: **{overview['unresolved_potential_contradictions']:,}**

These are retrieval and review counts, not final policy–code inconsistency findings. `POLICY_SILENCE_CANDIDATE` means that none of the 130,361 identified DM clauses matched the scenario. `POTENTIAL_CONTRADICTION` means that static risky evidence co-occurs with an explicitly limiting clause; both the code semantics and policy scope must still be checked.

## Evidence Interpretation

- PDM and DBM risky candidates can be compared at the static-evidence level, although feature necessity and backup-eligible data scope may still affect interpretation.
- PRM, DAM, DTM, and DLM require source review before finalizing a contradiction.
- KSM, BHM, DIM, and RTM results primarily record adoption or unclassified evidence. Absence of these APIs is not treated as risk.
- The DIM aggregate CSV directly exposes two DES-named candidates but does not retain all algorithm/mode details used in the paper's source-level qualitative analysis, such as ECB occurrences. Those cases require decompilation or the missing qualitative annotations.

## Final Labels To Be Completed

For each risky candidate, manual review should assign one of `SUPPORTED`, `POLICY_SILENCE`, `GRANULARITY_MISMATCH`, `CONTRADICTION`, or `FALSE_POSITIVE/NOT_RISKY`. Policies containing both supporting and conflicting clauses should additionally set `internally_inconsistent_policy=true`.
"""
    (output_dir / "PAPER_READY_PROVISIONAL_ANALYSIS.md").write_text(report, encoding="utf-8")


def write_review_artifacts(output_dir, classified, candidate_rows):
    explicit_by_pair = defaultdict(list)
    for claim in candidate_rows:
        if int(claim["explicit_boundary_language"]):
            explicit_by_pair[(claim["sample_id"], claim["scenario"])].append(claim)

    manually_resolved_keys = load_manually_resolved_keys()

    potential = []
    for row in classified:
        if row["provisional_policy_code_label"] != "POTENTIAL_CONTRADICTION":
            continue
        if (row["sample_id"], row["scenario"]) in manually_resolved_keys:
            continue
        if row["scenario"] in {"DAM", "DTM"}:
            tier = "SOURCE_AND_POLICY_REVIEW"
        elif row["scenario"] == "DBM":
            tier = "BACKUP_SCOPE_REVIEW"
        elif row["scenario"] == "PDM":
            tier = "POLICY_SCOPE_REVIEW"
        else:
            tier = "MANUAL_REVIEW"
        claims = explicit_by_pair[(row["sample_id"], row["scenario"])]
        potential.append({
            **row,
            "review_tier": tier,
            "explicit_clause_ids": join_values([claim["instance_id"] for claim in claims]),
            "explicit_clauses": join_values([claim["dm_clause"] for claim in claims]),
            "final_pattern": "",
            "internally_inconsistent_policy": "",
            "review_note": "",
        })
    write_rows(output_dir / "potential_contradiction_review_packet.csv", potential)

    summary = []
    for scenario in SCENARIOS:
        rows = [row for row in potential if row["scenario"] == scenario]
        for tier in sorted({row["review_tier"] for row in rows}):
            summary.append({"scenario": scenario, "review_tier": tier, "pairs": sum(row["review_tier"] == tier for row in rows)})
    write_rows(output_dir / "potential_contradiction_review_summary.csv", summary)

    verified = []
    potential_keys = {(row["sample_id"], row["scenario"]) for row in potential}
    if MANUAL_SOURCE_REVIEWS.exists():
        by_key = {}
        for row in read_rows(MANUAL_SOURCE_REVIEWS):
            key = (row["sample_id"], row["scenario"])
            by_key[key] = {
                **row,
                "reviewed_code_status": row["verified_code_status"],
                "retrieved_as_potential_contradiction": int(key in potential_keys),
            }
        verified = list(by_key.values())
    write_rows(output_dir / "verified_consistency_results.csv", verified)

    direct = []
    for row in classified:
        if row["evidence_status"] == "RISKY_CANDIDATE" and int(row["dm_clause_count"]) == 0:
            source_confirmed = row["review_requirement"] != "NEEDS_DECOMPILATION"
            direct.append({
                **row,
                "resolution_level": "STATIC_INDICATOR" if not source_confirmed else "STATIC_CONFIGURATION_OR_REACHABILITY",
                "policy_pattern": "DM_CLAUSE_SILENCE",
                "final_pattern": "" if not source_confirmed else "POLICY_SILENCE",
                "final_basis": "ZERO_IDENTIFIED_DM_CLAUSES_IN_SUCCESSFULLY_ANALYZED_POLICY",
                "verification_source": "full_policy_dm_clause_inventory",
            })
    for row in verified:
        direct.append({
            "sample_id": row["sample_id"],
            "sha256": "",
            "package_name": row["package_name"],
            "scenario": row["scenario"],
            "evidence_status": row["reviewed_code_status"],
            "code_evidence_summary": row["code_evidence"],
            "resolution_level": "MANUAL_CODE_AND_POLICY_REVIEW",
            "policy_pattern": row["final_pattern"],
            "final_pattern": row["final_pattern"],
            "final_basis": "EXISTING_SOURCE_AND_POLICY_REVIEW",
            "verification_source": row["verification_source"],
        })
    write_rows(output_dir / "directly_resolved_results.csv", direct)

    candidate_by_pair = defaultdict(list)
    for claim in candidate_rows:
        candidate_by_pair[(claim["sample_id"], claim["scenario"])].append(claim)
    granularity = []
    for row in classified:
        if row["evidence_status"] != "RISKY_CANDIDATE":
            continue
        if row["provisional_policy_code_label"] != "NEEDS_POLICY_COMPARISON":
            continue
        claims = candidate_by_pair[(row["sample_id"], row["scenario"])]
        generic = sum(claim["specificity"] == "generic" for claim in claims)
        mixed = sum(claim["specificity"] == "mixed" for claim in claims)
        specific = sum(claim["specificity"] == "specific" for claim in claims)
        not_verifiable = sum(claim["apk_verifiability"] == "not_verifiable" for claim in claims)
        direct_candidates = sum(claim["apk_verifiability"] == "direct_candidate" for claim in claims)
        if generic or mixed or not_verifiable:
            priority = "HIGH" if not specific and not direct_candidates else "MEDIUM"
        else:
            priority = "LOW"
        granularity.append({
            **row,
            "generic_clause_count": generic,
            "mixed_clause_count": mixed,
            "specific_clause_count": specific,
            "not_verifiable_clause_count": not_verifiable,
            "direct_candidate_clause_count": direct_candidates,
            "granularity_review_priority": priority,
            "candidate_clause_ids": join_values([claim["instance_id"] for claim in claims]),
            "candidate_clauses": join_values([claim["dm_clause"] for claim in claims]),
            "final_pattern": "",
            "review_note": "",
        })
    granularity.sort(key=lambda row: ({"HIGH": 0, "MEDIUM": 1, "LOW": 2}[row["granularity_review_priority"]], row["scenario"], row["sample_id"]))
    write_rows(output_dir / "granularity_mismatch_review_queue.csv", granularity)

    download_by_sha = {}
    resolved_keys = {(row["sample_id"], row["scenario"]) for row in verified}
    for row in classified:
        if (row["sample_id"], row["scenario"]) in resolved_keys:
            continue
        if row["review_requirement"] != "NEEDS_DECOMPILATION":
            continue
        if row["evidence_status"] not in {"RISKY_CANDIDATE", "UNCLASSIFIED_EVIDENCE"}:
            continue
        item = download_by_sha.setdefault(row["sha256"], {
            "sha256": row["sha256"],
            "sample_id": row["sample_id"],
            "package_name": row["package_name"],
            "apk_upload_date": row["apk_upload_date"],
            "selected_capture_timestamp": row["selected_capture_timestamp"],
            "scenarios": [],
            "priority_reasons": [],
            "risky_candidate_pairs": 0,
            "unclassified_pairs": 0,
            "potential_contradiction_pairs": 0,
            "dm_clause_silence_pairs": 0,
        })
        item["scenarios"].append(row["scenario"])
        if row["evidence_status"] == "RISKY_CANDIDATE":
            item["risky_candidate_pairs"] += 1
        elif row["evidence_status"] == "UNCLASSIFIED_EVIDENCE":
            item["unclassified_pairs"] += 1
        if row["provisional_policy_code_label"] == "POTENTIAL_CONTRADICTION":
            item["potential_contradiction_pairs"] += 1
            item["priority_reasons"].append(f"{row['scenario']}:potential_contradiction")
        if int(row["dm_clause_count"]) == 0 and row["evidence_status"] == "RISKY_CANDIDATE":
            item["dm_clause_silence_pairs"] += 1
            item["priority_reasons"].append(f"{row['scenario']}:zero_dm_clauses")
    downloads = []
    for item in download_by_sha.values():
        if item["potential_contradiction_pairs"]:
            priority = 1
        elif item["dm_clause_silence_pairs"]:
            priority = 2
        elif item["risky_candidate_pairs"]:
            priority = 3
        else:
            priority = 4
        downloads.append({
            **item,
            "priority": priority,
            "scenarios": ";".join(sorted(set(item["scenarios"]))),
            "priority_reasons": ";".join(sorted(set(item["priority_reasons"]))),
        })
    downloads.sort(key=lambda row: (row["priority"], -row["potential_contradiction_pairs"], -row["dm_clause_silence_pairs"], row["sample_id"]))
    write_rows(output_dir / "historical_apk_download_queue.csv", downloads)
    (output_dir / "historical_apk_download_sha256.txt").write_text("\n".join(row["sha256"] for row in downloads) + "\n", encoding="utf-8")

    scoped = []
    for row in potential:
        clause_text = row["explicit_clauses"]
        if row["scenario"] == "DBM":
            scenario_match = re.search(r"scenario=(\d+)", row["code_evidence_detail"])
            backup_scenario = int(scenario_match.group(1)) if scenario_match else None
            if re.search(r"\b(?:all|your|user) (?:data|information|activities)\b", clause_text, re.I):
                policy_scope = "BROAD_APP_OR_USER_DATA"
            elif re.search(r"year of birth|last access|interest.based|plans|measures|documents|log data|face data|photos?|videos?|advertising id|device id|screenshots?|full name|gender|friends", clause_text, re.I):
                policy_scope = "NAMED_DATA"
            elif re.search(r"\bthis (?:data|information)\b|\bthis is only stored\b", clause_text, re.I):
                policy_scope = "CONTEXT_DEPENDENT_DATA"
            elif re.search(r"cookies?|website|visiting our site|PC or other computing device", clause_text, re.I):
                policy_scope = "LIKELY_NON_APP_SCOPE"
            else:
                policy_scope = "OTHER_OR_UNCLEAR"
            if backup_scenario in {2, 3, 5, 6}:
                configuration_strength = "NO_EFFECTIVE_APP_DEFINED_RULES"
            elif backup_scenario in {8, 9}:
                configuration_strength = "LEGACY_RULES_ONLY_NEW_SCOPE_UNCONFIRMED"
            else:
                configuration_strength = "OTHER_CONFIGURATION"
            if policy_scope == "BROAD_APP_OR_USER_DATA" and configuration_strength == "NO_EFFECTIVE_APP_DEFINED_RULES":
                recommended_action = "HIGH_PRIORITY_POLICY_SCOPE_REVIEW"
            elif policy_scope == "NAMED_DATA":
                recommended_action = "VERIFY_NAMED_DATA_BACKUP_ELIGIBILITY"
            elif policy_scope == "CONTEXT_DEPENDENT_DATA":
                recommended_action = "READ_POLICY_CONTEXT_THEN_VERIFY_DATA_SCOPE"
            else:
                recommended_action = "LIKELY_SCOPE_MISMATCH_OR_FALSE_CANDIDATE"
            scoped.append({
                **row,
                "backup_scenario": backup_scenario,
                "policy_scope_category": policy_scope,
                "configuration_strength": configuration_strength,
                "recommended_review_action": recommended_action,
            })
        elif row["scenario"] == "PDM":
            scoped.append({
                **row,
                "backup_scenario": "",
                "policy_scope_category": "GENERAL_PERMISSION_MINIMIZATION",
                "configuration_strength": "UNUSED_DECLARATION_STATIC_EVIDENCE",
                "recommended_review_action": "COMPARE_PERMISSION_AND_POLICY_SCOPE",
            })
    write_rows(output_dir / "static_only_scope_review.csv", scoped)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", type=Path, default=HERE / "outputs")
    parser.add_argument("--max-clauses-per-pair", type=int, default=20)
    args = parser.parse_args()

    universe = build_policy_universe()
    if len(universe) != 7769:
        raise SystemExit(f"Expected 7,769 successfully analyzed policies, found {len(universe)}")
    if sum(row["dm_clause_count"] for row in universe.values()) != 130361:
        raise SystemExit("DM clause total does not equal 130,361")

    evidence = build_evidence()
    evidence_rows = evidence_rows_for_policies(universe, evidence)
    candidate_rows = match_claims(evidence_rows, args.max_clauses_per_pair)
    classified = classify(evidence_rows, candidate_rows)

    output_dir = args.output_dir.resolve()
    write_rows(output_dir / "apk_policy_universe.csv", sorted(universe.values(), key=lambda row: row["sample_id"]))
    write_rows(output_dir / "apk_scenario_evidence.csv", evidence_rows)
    write_rows(output_dir / "clause_matches.csv", candidate_rows)
    write_rows(output_dir / "provisional_consistency_results.csv", classified)
    risky = [row for row in classified if row["evidence_status"] == "RISKY_CANDIDATE"]
    write_rows(output_dir / "risky_candidate_consistency_results.csv", risky)
    manually_resolved_keys = load_manually_resolved_keys()
    source_queue = [
        row for row in classified
        if "NEEDS_DECOMPILATION" in row["review_tags"]
        and (row["sample_id"], row["scenario"]) not in manually_resolved_keys
    ]
    source_queue.sort(key=lambda row: (
        0 if row["provisional_policy_code_label"] == "POTENTIAL_CONTRADICTION" else 1,
        0 if row["evidence_status"] == "RISKY_CANDIDATE" else 1,
        row["scenario"], row["sample_id"],
    ))
    write_rows(output_dir / "decompilation_review_queue.csv", source_queue)
    policy_queue = [
        row for row in classified
        if "NEEDS_CLAUSE_REVIEW" in row["review_tags"]
        and (row["sample_id"], row["scenario"]) not in manually_resolved_keys
    ]
    policy_queue.sort(key=lambda row: (
        0 if row["provisional_policy_code_label"] == "POTENTIAL_CONTRADICTION" else 1,
        0 if row["evidence_status"] == "RISKY_CANDIDATE" else 1,
        row["scenario"], row["sample_id"],
    ))
    write_rows(output_dir / "policy_review_queue.csv", policy_queue)
    review_template = []
    for row in risky:
        if (row["sample_id"], row["scenario"]) in manually_resolved_keys:
            continue
        review_template.append({
            **row,
            "verified_code_status": "",
            "final_policy_code_pattern": "",
            "matched_clause_ids_final": "",
            "internally_inconsistent_policy": "",
            "code_review_note": "",
            "policy_review_note": "",
            "reviewer": "",
        })
    write_rows(output_dir / "manual_review_template.csv", review_template)
    write_review_artifacts(output_dir, classified, candidate_rows)
    verified_path = output_dir / "verified_consistency_results.csv"
    verified_rows = list(read_rows(verified_path)) if verified_path.exists() else []
    write_summaries(output_dir, universe, evidence_rows, classified, verified_rows)
    print((output_dir / "run_summary.json").read_text(encoding="utf-8"), end="")


if __name__ == "__main__":
    main()
