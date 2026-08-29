#!/usr/bin/env python3
import argparse
import csv
import json
import re
import shutil
import sys
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any

from openai import OpenAI

import run_single_pass as baseline


APPROACH_DIR = Path(__file__).resolve().parent
DEFAULT_RESULTS_DIR = APPROACH_DIR.parent / "work" / "structured_pass_results"
MODEL = "gpt-5.4-mini-20260317"
MAX_API_ATTEMPTS = 5
RETRY_SECONDS = 5

LABELS = {"none", "processing", "processing_and_minimization"}
PRACTICE_SCOPES = {
    "operator_or_partner_practice",
    "data_subject_right_or_request",
    "user_conduct_rule",
    "no_data_practice",
}
DATA_OPERATIONS = {
    "none",
    "collect_or_receive",
    "access_or_obtain",
    "use_or_analyze",
    "store_or_retain",
    "share_sell_or_transfer",
    "delete_or_erase",
    "anonymize_or_aggregate",
    "protect_or_transform",
}
LIMIT_DIMENSIONS = {
    "none",
    "data_scope",
    "occurrence_condition",
    "exclusive_purpose",
    "recipient_or_transfer_scope",
    "storage_location",
    "retention_period",
    "deletion_or_anonymization",
}
BASES = {
    "no_data_operation",
    "invalid_or_nonpolicy_text",
    "policy_meta_or_heading",
    "definition_or_feature_only",
    "right_or_request_only",
    "generic_assurance",
    "explicit_operation",
    "negative_operation",
    "inherited_list_or_table_operation",
    "security_transformation_only",
    "necessary_or_limited_data",
    "exclusive_purpose_or_condition",
    "negative_processing_practice",
    "restricted_disclosure_or_transfer",
    "local_or_on_device",
    "retention_limit",
    "conditional_deletion_or_anonymization",
    "optout_stops_processing",
    "permission_before_processing",
}

SYSTEM_PROMPT = """You label sentence-level units from a privacy policy using this exact three-class ontology:

- none = (data_processing=0, dm_claim=0)
- processing = (data_processing=1, dm_claim=0)
- processing_and_minimization = (data_processing=1, dm_claim=1)

The combination (data_processing=0, dm_claim=1) is impossible. Decide data processing first, then data minimization.

DATA PROCESSING
A unit is processing only when it asserts a concrete operation on data: collect, receive, access, obtain, use, analyze, infer, store, retain, share, disclose, sell, transfer, delete, erase, anonymize, aggregate, encrypt, hash, mask, pseudonymize, modify, or another concrete transformation. A negative practice such as "we do not collect location" still describes processing. A short list or table item may inherit an operation from an explicit anchor such as "We collect the following:".

Use none for headings, definitions, policy-update history, contact details, descriptions of what the policy explains, product features without a data operation, generic security/privacy assurances, and bare rights or request mechanisms. "You may request deletion" is none. "We delete data after verifying a request" is processing_and_minimization. "We provide a copy after verifying a request" is processing.

DATA MINIMIZATION
Before deciding DM, reconstruct the complete proposition. If composed_with_anchor is present, read it as one grammatical statement: the anchor supplies the operation or limitation and the target supplies its list item. Apply an explicit limiting anchor to every governed item, even when the item has no verb. Do not import a limitation across a new heading or into an unrelated sentence.

Use processing_and_minimization only when that complete proposition states a concrete boundary that reduces, avoids, conditions, or terminates processing. Valid boundaries include:
- only necessary/minimum/limited data;
- processing only for an exclusive purpose, feature, time, or condition;
- not collecting, using, selling, sharing, retaining, or transferring data;
- disclosure or transfer limited to minimum/necessary information or explicitly prohibited outside a narrow scope;
- local/on-device processing or data not leaving the device;
- a fixed or necessity-bounded retention period;
- actual deletion/anonymization after an event or when no longer needed;
- an opt-out, setting, or uninstall explicitly stated to stop or reduce processing;
- permission explicitly required before a specified collection or access.

Hard negatives for minimization:
- An ordinary purpose is processing, not minimization: "We use data to improve services."
- A legal basis is not a scope limit: "We process data as required by law."
- A bare right/request is none: "You may request deletion" or "You may withdraw consent."
- A right, control, button, setting, or opt-out is not DM unless the text explicitly states which collection, use, sharing, sale, or retention actually stops or decreases when exercised.
- A deletion request or right is not DM unless the operator commits to delete/anonymize data after the request or another event.
- Consent, authorization, a named recipient, or an enumerated legal disclosure exception states who may process or why processing is allowed; none is DM by itself. Require an additional explicit reduction in data type, amount, purpose, time, or occurrence.
- "Necessary" is not DM when it merely describes a legal basis, service dependency, cookie category, password, purchase, or ordinary purpose. It must grammatically limit the data or operation.
- UI labels and fragments such as "Do not sell my information", "Necessary", and "Always Enabled" are none unless surrounding policy prose turns them into an operator commitment.
- Encryption, hashing, access control, Keystore, and generic security alone are processing but not minimization.
- A bare data-type list item inherits its processing operation, but does not inherit a nearby minimization label unless an explicit limiting anchor grammatically governs that item.
- Consent alone is not minimization unless it concretely controls whether/when a specified operation occurs.
- A terms-of-use command prohibiting the user from collecting another person's data is a user_conduct_rule, not the operator's privacy practice, and is none.

MANDATORY HARD-NEGATIVE GATE
Before returning processing_and_minimization, explicitly reject all five cases below
unless the quoted limiting evidence states the required reduction:
1. Ordinary purpose: naming why data is used is not an exclusive-purpose limit.
2. Named recipient: naming who receives data is not a disclosure-scope limit.
3. Consent/legal basis: permission or legal authorization is not minimization unless
    it concretely controls whether or when the specified operation occurs.
4. Deletion right: a request/right is not an operator commitment to delete.
5. Opt-out/control: a choice or setting is not DM unless processing explicitly stops,
    decreases, or is prevented when exercised.

MANDATORY SEMANTIC DECOMPOSITION
For every target, first identify practice_scope. Use operator_or_partner_practice only for an actual practice of the policy operator or a service provider/partner processing on its behalf. Use data_subject_right_or_request for bare rights and request instructions, user_conduct_rule for commands governing what a user must not do, and no_data_practice otherwise.

Identify data_operation and quote operation_evidence from the target's own text or composed_with_anchor proposition. A neighboring sentence may clarify meaning but cannot supply the entire data operation. "These services do not address children" has no data operation; "We do not collect children's data" has collect_or_receive.

Then identify limit_dimension. Use a non-none dimension only when the complete target proposition contains a concrete boundary on the operator_or_partner_practice. Quote that boundary verbatim in limiting_evidence. A DM decision is invalid unless practice_scope is operator_or_partner_practice, data_operation is non-none, limit_dimension is non-none, and limiting_evidence states how processing is reduced, avoided, conditioned, or terminated. For processing or none, limit_dimension must be none and limiting_evidence empty.

Examples:
"We collect your email address." -> processing
"We collect only the email required to create an account." -> processing_and_minimization
"We use information to provide and improve services." -> processing
"We use location solely to provide navigation." -> processing_and_minimization
"We may share information with advertising partners." -> processing
"We do not sell personal information." -> processing_and_minimization
"We encrypt information in transit." -> processing
"We take reasonable security measures." -> none
"You have the right to request deletion." -> none
"We delete server logs after seven days." -> processing_and_minimization

STRUCTURE AND EVIDENCE
Each target contains structural context. PoliGraph is auxiliary and can be wrong; never label a sentence solely because PoliGraph selected it. Return every target ID exactly once. For a positive class, provide a short verbatim evidence span and the ID containing that span. Evidence may come from the target or its supplied anchor/context. For none, return empty evidence fields. The basis must match the decisive reason."""

RESPONSE_FORMAT = {
    "type": "json_schema",
    "json_schema": {
        "name": "structured_privacy_sentence_labels",
        "strict": True,
        "schema": {
            "type": "object",
            "properties": {
                "decisions": {
                    "type": "array",
                    "items": {
                        "type": "object",
                        "properties": {
                            "id": {"type": "string"},
                            "label": {"type": "string", "enum": sorted(LABELS)},
                            "basis": {"type": "string", "enum": sorted(BASES)},
                            "practice_scope": {
                                "type": "string",
                                "enum": sorted(PRACTICE_SCOPES),
                            },
                            "data_operation": {
                                "type": "string",
                                "enum": sorted(DATA_OPERATIONS),
                            },
                            "operation_evidence": {"type": "string"},
                            "limit_dimension": {
                                "type": "string",
                                "enum": sorted(LIMIT_DIMENSIONS),
                            },
                            "limiting_evidence": {"type": "string"},
                            "evidence_source_id": {"type": "string"},
                            "evidence": {"type": "string"},
                        },
                        "required": [
                            "id",
                            "label",
                            "basis",
                            "practice_scope",
                            "data_operation",
                            "operation_evidence",
                            "limit_dimension",
                            "limiting_evidence",
                            "evidence_source_id",
                            "evidence",
                        ],
                        "additionalProperties": False,
                    },
                }
            },
            "required": ["decisions"],
            "additionalProperties": False,
        },
    },
}


@dataclass
class Chunk:
    chunk_id: int
    start: int
    end: int
    context_start: int
    context_end: int


@dataclass
class AttemptRecord:
    sample_id: str
    chunk_id: int
    attempt: int
    target_count: int
    elapsed_seconds: float
    status: str
    prompt_tokens: int
    completion_tokens: int
    total_tokens: int
    error: str


class ChunkInferenceError(RuntimeError):
    def __init__(self, message: str, attempts: list[AttemptRecord], audit: list[dict[str, Any]]):
        super().__init__(message)
        self.attempts = attempts
        self.audit = audit


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Classify privacy-policy sentences with structured chunks and legal label pairs."
    )
    parser.add_argument("--source-csv", type=Path, default=baseline.DEFAULT_SOURCE_CSV)
    parser.add_argument("--results-dir", type=Path, default=DEFAULT_RESULTS_DIR)
    parser.add_argument("--model", default=MODEL)
    parser.add_argument(
        "--api-mode", choices=("chat_completions", "responses"), default="chat_completions"
    )
    parser.add_argument("--policy-id", action="append", dest="policy_ids")
    parser.add_argument("--first", type=int)
    parser.add_argument("--all", action="store_true")
    parser.add_argument("--workers", type=int, default=1)
    parser.add_argument("--timeout", type=float, default=600.0)
    parser.add_argument("--max-targets", type=int, default=40)
    parser.add_argument("--context-sentences", type=int, default=4)
    parser.add_argument("--max-policy-sentences", type=int)
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--overwrite", action="store_true")
    parser.add_argument("--resume", action="store_true")
    args = parser.parse_args()
    selectors = int(bool(args.policy_ids)) + int(args.first is not None) + int(args.all)
    if selectors != 1:
        parser.error("choose exactly one of --policy-id, --first, or --all")
    if args.first is not None and args.first <= 0:
        parser.error("--first must be greater than zero")
    if args.workers <= 0 or args.max_targets <= 0 or args.context_sentences < 0:
        parser.error("workers/max-targets must be positive and context-sentences nonnegative")
    if args.max_policy_sentences is not None and args.max_policy_sentences <= 0:
        parser.error("--max-policy-sentences must be greater than zero")
    if args.overwrite and args.resume:
        parser.error("--overwrite and --resume cannot be used together")
    return args


def build_chunks(rows: list[dict[str, str]], max_targets: int, context: int) -> list[Chunk]:
    chunks = []
    start = 0
    while start < len(rows):
        tentative = min(start + max_targets, len(rows))
        end = tentative
        if tentative < len(rows):
            lower = max(start + max_targets // 2, tentative - 10)
            upper = min(len(rows), tentative + 10)
            heading_boundaries = [
                index
                for index in range(lower, upper)
                if rows[index].get("paragraph_role", "").strip() == "heading"
            ]
            if heading_boundaries:
                end = min(heading_boundaries, key=lambda index: abs(index - tentative))
        if end <= start:
            end = tentative
        chunks.append(
            Chunk(
                chunk_id=len(chunks) + 1,
                start=start,
                end=end,
                context_start=max(0, start - context),
                context_end=min(len(rows), end + context),
            )
        )
        start = end
    return chunks


def meaningful_heading(text: str) -> bool:
    value = text.strip()
    return bool(value and not re.fullmatch(r"[\d.()\-]+", value))


def structural_metadata(rows: list[dict[str, str]]) -> dict[str, dict[str, str]]:
    metadata = {}
    current_heading_id = ""
    current_heading_text = ""
    for index, row in enumerate(rows):
        role = row.get("paragraph_role", "").strip()
        text = row["sentence_text"].strip()
        if role == "heading" and meaningful_heading(text):
            current_heading_id = row["sentence_id"]
            current_heading_text = text
        anchor_id = ""
        anchor_text = ""
        for previous in reversed(rows[max(0, index - 20):index]):
            if previous.get("paragraph_role", "").strip() == "heading":
                break
            previous_text = previous["sentence_text"].strip()
            if previous_text.endswith(":") or re.search(
                r"\b(the following|as follows|including|include:)\s*$",
                previous_text,
                re.IGNORECASE,
            ):
                anchor_id = previous["sentence_id"]
                anchor_text = previous_text
                break
        metadata[row["sentence_id"]] = {
            "section_heading_id": current_heading_id,
            "section_heading": current_heading_text,
            "list_anchor_id": anchor_id,
            "list_anchor": anchor_text,
            "composed_with_anchor": (
                f"{anchor_text} {text}" if anchor_text else ""
            ),
        }
    return metadata


def sentence_payload(
    row: dict[str, str], metadata: dict[str, dict[str, str]], target: bool
) -> dict[str, Any]:
    item: dict[str, Any] = {
        "id": row["sentence_id"],
        "text": row["sentence_text"],
        "target": target,
        "paragraph_id": row["paragraph_id"],
        "paragraph_role": row["paragraph_role"],
        "paragraph_sentence_order": row.get("paragraph_sentence_order", ""),
        **metadata[row["sentence_id"]],
    }
    if row["poligraph_selected"].strip() == "1":
        evidence = {}
        for output_name, source_name in (
            ("relations", "poligraph_relations"),
            ("actors", "poligraph_actors"),
            ("data_types", "poligraph_data_types"),
            ("purposes", "poligraph_purpose_labels"),
        ):
            value = baseline.parse_json_field(row[source_name])
            if value not in (None, "", []):
                evidence[output_name] = value
        item["poligraph"] = evidence or {"selected": True}
    return item


def build_chunk_payload(
    sample_id: str,
    rows: list[dict[str, str]],
    chunk: Chunk,
    metadata: dict[str, dict[str, str]],
) -> dict[str, Any]:
    target_ids = {row["sentence_id"] for row in rows[chunk.start:chunk.end]}
    outline = [
        {"id": row["sentence_id"], "text": row["sentence_text"]}
        for row in rows
        if row.get("paragraph_role", "").strip() == "heading"
        and meaningful_heading(row["sentence_text"])
    ]
    context_rows = rows[chunk.context_start:chunk.context_end]
    anchors = {}
    for row in context_rows:
        item_metadata = metadata[row["sentence_id"]]
        for id_key, text_key in (
            ("section_heading_id", "section_heading"),
            ("list_anchor_id", "list_anchor"),
        ):
            anchor_id = item_metadata[id_key]
            anchor_text = item_metadata[text_key]
            if anchor_id and anchor_text:
                anchors[anchor_id] = anchor_text
    return {
        "policy_id": sample_id,
        "chunk_id": chunk.chunk_id,
        "document_outline": outline,
        "anchors": [
            {"id": anchor_id, "text": text}
            for anchor_id, text in anchors.items()
        ],
        "sentences": [
            sentence_payload(row, metadata, row["sentence_id"] in target_ids)
            for row in context_rows
        ],
        "target_ids": [row["sentence_id"] for row in rows[chunk.start:chunk.end]],
    }


def normalized_text(value: str) -> str:
    return " ".join(re.findall(r"\w+", value.casefold()))


def evidence_is_grounded(evidence: str, source: str) -> bool:
    source_text = normalized_text(source)
    segments = [
        normalized_text(segment)
        for segment in re.split(r"(?:\.{3}|…)", evidence)
        if normalized_text(segment)
    ]
    if not segments:
        return False
    offset = 0
    for segment in segments:
        position = source_text.find(segment, offset)
        if position < 0 and len(segments) == 1:
            compact_source = source_text.replace(" ", "")
            compact_segment = segment.replace(" ", "")
            return compact_source.find(compact_segment) >= 0
        if position < 0:
            return False
        offset = position + len(segment)
    return True


def evidence_omits_only_function_words(evidence: str, source: str) -> bool:
    evidence_words = normalized_text(evidence).split()
    source_words = normalized_text(source).split()
    if not evidence_words:
        return False
    function_words = {
        "a", "an", "the", "is", "are", "was", "were", "be", "been",
        "being", "that", "which", "who", "of", "to",
    }
    evidence_index = 0
    started = False
    omitted = []
    for word in source_words:
        if evidence_index < len(evidence_words) and word == evidence_words[evidence_index]:
            started = True
            evidence_index += 1
        elif started and evidence_index < len(evidence_words):
            omitted.append(word)
    return (
        evidence_index == len(evidence_words)
        and bool(omitted)
        and all(word in function_words for word in omitted)
    )


def validate_decision(
    item: dict[str, Any], context: dict[str, str]
) -> dict[str, str]:
    item = dict(item)
    sentence_id = item.get("id")
    label = item.get("label")
    basis = item.get("basis")
    practice_scope = item.get("practice_scope")
    data_operation = item.get("data_operation")
    operation_evidence = item.get("operation_evidence")
    limit_dimension = item.get("limit_dimension")
    limiting_evidence = item.get("limiting_evidence")
    source_id = item.get("evidence_source_id")
    evidence = item.get("evidence")
    if not all(isinstance(value, str) for value in item.values()):
        raise ValueError(f"{sentence_id}: decision fields must be strings")
    if label not in LABELS or basis not in BASES:
        raise ValueError(f"{sentence_id}: invalid label or basis")
    if practice_scope not in PRACTICE_SCOPES or limit_dimension not in LIMIT_DIMENSIONS:
        raise ValueError(f"{sentence_id}: invalid semantic decomposition")
    if data_operation not in DATA_OPERATIONS:
        raise ValueError(f"{sentence_id}: invalid data operation")
    if label == "processing_and_minimization":
        if practice_scope != "operator_or_partner_practice":
            raise ValueError(f"{sentence_id}: DM requires an operator or partner practice")
        if limit_dimension == "none" or not limiting_evidence.strip():
            raise ValueError(f"{sentence_id}: DM requires a concrete limit dimension")
        grounded_limit_sources = [
            candidate_id
            for candidate_id, source in context.items()
            if evidence_is_grounded(limiting_evidence, source)
        ]
        if not grounded_limit_sources:
            raise ValueError(f"{sentence_id}: limiting evidence is not grounded")
    elif limit_dimension != "none" or limiting_evidence.strip():
        raise ValueError(f"{sentence_id}: non-DM decisions cannot claim a limit")
    if label == "processing" and practice_scope != "operator_or_partner_practice":
        raise ValueError(f"{sentence_id}: processing requires an operator or partner practice")
    if label == "none" and practice_scope == "operator_or_partner_practice":
        raise ValueError(f"{sentence_id}: operator practice cannot be none")
    if label == "none":
        if data_operation != "none" or operation_evidence.strip():
            raise ValueError(f"{sentence_id}: none cannot claim a data operation")
    else:
        if data_operation == "none" or not operation_evidence.strip():
            raise ValueError(f"{sentence_id}: positive label requires a data operation")
        if sentence_id not in context or not evidence_is_grounded(
            operation_evidence, context[sentence_id]
        ):
            raise ValueError(f"{sentence_id}: operation evidence must be in the target proposition")
    if label == "none":
        item["evidence_source_id"] = ""
        item["evidence"] = ""
    else:
        if source_id not in context or not evidence.strip():
            raise ValueError(f"{sentence_id}: positive label requires contextual evidence")
        if not evidence_is_grounded(evidence, context[source_id]):
            if evidence_omits_only_function_words(evidence, context[source_id]):
                item["evidence"] = context[source_id]
                return item
            grounded_sources = [
                candidate_id
                for candidate_id, source in context.items()
                if evidence_is_grounded(evidence, source)
            ]
            if len(grounded_sources) != 1:
                raise ValueError(f"{sentence_id}: evidence is not verbatim in {source_id}")
            item["evidence_source_id"] = grounded_sources[0]
    return item


def decision_context(payload: dict[str, Any]) -> dict[str, str]:
    context = {
        item["id"]: item.get("composed_with_anchor") or item["text"]
        for item in payload["sentences"]
    }
    context.update({item["id"]: item["text"] for item in payload["anchors"]})
    return context


def validate_decisions(
    payload: dict[str, Any], response_data: dict[str, Any]
) -> list[dict[str, str]]:
    decisions = response_data.get("decisions")
    if not isinstance(decisions, list):
        raise ValueError("response must contain a decisions array")
    expected = payload["target_ids"]
    returned = [item.get("id") for item in decisions if isinstance(item, dict)]
    if len(returned) != len(set(returned)):
        raise ValueError("response contains duplicate target IDs")
    if set(returned) != set(expected) or len(returned) != len(expected):
        raise ValueError(
            f"target ID mismatch: missing={sorted(set(expected) - set(returned))[:10]}, "
            f"extra={sorted(set(returned) - set(expected))[:10]}"
        )
    context = decision_context(payload)
    validated = [validate_decision(item, context) for item in decisions]
    order = {sentence_id: index for index, sentence_id in enumerate(expected)}
    return sorted(validated, key=lambda item: order[item["id"]])


def collect_valid_decisions(
    payload: dict[str, Any], response_data: dict[str, Any]
) -> tuple[dict[str, dict[str, str]], list[str]]:
    decisions = response_data.get("decisions")
    if not isinstance(decisions, list):
        raise ValueError("response must contain a decisions array")
    expected = set(payload["target_ids"])
    context = decision_context(payload)
    by_id: dict[str, list[dict[str, Any]]] = {sentence_id: [] for sentence_id in expected}
    errors = []
    for item in decisions:
        if not isinstance(item, dict) or item.get("id") not in expected:
            errors.append(f"unexpected decision ID: {item.get('id') if isinstance(item, dict) else None}")
            continue
        by_id[item["id"]].append(item)
    valid = {}
    for sentence_id in payload["target_ids"]:
        matches = by_id[sentence_id]
        if len(matches) != 1:
            errors.append(f"{sentence_id}: expected once, received {len(matches)}")
            continue
        try:
            valid[sentence_id] = validate_decision(matches[0], context)
        except (KeyError, TypeError, ValueError) as error:
            errors.append(f"{type(error).__name__}: {error}")
    return valid, errors


def deterministic_fallback(
    item: dict[str, Any], context: dict[str, str]
) -> dict[str, str]:
    repaired = dict(item)
    sentence_id = repaired.get("id")
    proposition = context.get(sentence_id, "")
    if not proposition:
        raise ValueError(f"{sentence_id}: missing target proposition for fallback")
    if repaired.get("label") != "none" and repaired.get("data_operation") == "none":
        repaired.update(
            {
                "label": "none",
                "basis": "definition_or_feature_only",
                "practice_scope": "no_data_practice",
                "data_operation": "none",
                "operation_evidence": "",
                "limit_dimension": "none",
                "limiting_evidence": "",
                "evidence_source_id": "",
                "evidence": "",
            }
        )
    elif repaired.get("label") == "none":
        repaired.update(
            {
                "practice_scope": "no_data_practice",
                "data_operation": "none",
                "operation_evidence": "",
                "limit_dimension": "none",
                "limiting_evidence": "",
                "evidence_source_id": "",
                "evidence": "",
            }
        )
    else:
        repaired["operation_evidence"] = proposition
        repaired["evidence_source_id"] = sentence_id
        repaired["evidence"] = proposition
        if repaired.get("label") == "processing_and_minimization":
            repaired["limiting_evidence"] = proposition
    return validate_decision(repaired, context)


def payload_for_targets(
    payload: dict[str, Any], target_ids: list[str], repair_errors: list[str] | None = None
) -> dict[str, Any]:
    target_set = set(target_ids)
    retry_payload = dict(payload)
    retry_payload["target_ids"] = target_ids
    retry_payload["sentences"] = [
        {**item, "target": item["id"] in target_set} for item in payload["sentences"]
    ]
    if repair_errors:
        retry_payload["repair_errors"] = repair_errors
    return retry_payload


def usage_values(response: Any) -> tuple[int, int, int]:
    usage = response.usage
    if usage is None:
        return 0, 0, 0
    return (
        int(getattr(usage, "prompt_tokens", 0) or getattr(usage, "input_tokens", 0) or 0),
        int(
            getattr(usage, "completion_tokens", 0)
            or getattr(usage, "output_tokens", 0)
            or 0
        ),
        int(getattr(usage, "total_tokens", 0) or 0),
    )


def classify_chunk(
    client: OpenAI,
    model: str,
    api_mode: str,
    sample_id: str,
    chunk: Chunk,
    payload: dict[str, Any],
) -> tuple[list[dict[str, str]], list[AttemptRecord], list[dict[str, Any]]]:
    attempts = []
    audit = []
    last_error = ""
    accepted: dict[str, dict[str, str]] = {}
    latest: dict[str, dict[str, Any]] = {}
    expected = payload["target_ids"]
    repair_errors: list[str] = []
    for attempt in range(1, MAX_API_ATTEMPTS + 1):
        unresolved = [sentence_id for sentence_id in expected if sentence_id not in accepted]
        attempt_payload = payload_for_targets(payload, unresolved, repair_errors)
        started = time.monotonic()
        response_text = ""
        try:
            payload_text = json.dumps(
                attempt_payload, ensure_ascii=False, separators=(",", ":")
            )
            if api_mode == "responses":
                response = client.responses.create(
                    model=model,
                    instructions=SYSTEM_PROMPT,
                    input=payload_text,
                    text={
                        "format": {
                            "type": "json_schema",
                            **RESPONSE_FORMAT["json_schema"],
                        }
                    },
                    max_output_tokens=16000,
                )
                response_text = response.output_text
            else:
                response = client.chat.completions.create(
                    model=model,
                    messages=[
                        {"role": "system", "content": SYSTEM_PROMPT},
                        {"role": "user", "content": payload_text},
                    ],
                    response_format=RESPONSE_FORMAT,
                    max_completion_tokens=16000,
                )
                response_text = response.choices[0].message.content or ""
            response_data = json.loads(response_text)
            latest.update(
                {
                    item["id"]: item
                    for item in response_data.get("decisions", [])
                    if isinstance(item, dict) and item.get("id") in expected
                }
            )
            valid, validation_errors = collect_valid_decisions(
                attempt_payload, response_data
            )
            accepted.update(valid)
            prompt_tokens, completion_tokens, total_tokens = usage_values(response)
            unresolved = [
                sentence_id for sentence_id in expected if sentence_id not in accepted
            ]
            status = "success" if not unresolved else "partial_attempt"
            last_error = "; ".join(validation_errors[:5])
            repair_errors = validation_errors
            record = AttemptRecord(
                sample_id,
                chunk.chunk_id,
                attempt,
                len(attempt_payload["target_ids"]),
                time.monotonic() - started,
                status,
                prompt_tokens,
                completion_tokens,
                total_tokens,
                last_error,
            )
            attempts.append(record)
            audit.append(
                {
                    "attempt": attempt,
                    "status": status,
                    "input": attempt_payload,
                    "response": response_data,
                    "accepted_ids": sorted(valid),
                    "unresolved_ids": unresolved,
                    "validation_errors": validation_errors,
                    "usage": {
                        "prompt_tokens": prompt_tokens,
                        "completion_tokens": completion_tokens,
                        "total_tokens": total_tokens,
                    },
                }
            )
            if not unresolved:
                return [accepted[sentence_id] for sentence_id in expected], attempts, audit
        except Exception as error:
            last_error = f"{type(error).__name__}: {error}"
            repair_errors = [last_error]
            attempts.append(
                AttemptRecord(
                    sample_id,
                    chunk.chunk_id,
                    attempt,
                    len(attempt_payload["target_ids"]),
                    time.monotonic() - started,
                    "failed_attempt",
                    0,
                    0,
                    0,
                    last_error,
                )
            )
            audit.append(
                {
                    "attempt": attempt,
                    "status": "failed_attempt",
                    "input": attempt_payload,
                    "raw_response": response_text,
                    "error": last_error,
                }
            )
        if attempt < MAX_API_ATTEMPTS:
            time.sleep(RETRY_SECONDS)
    context = decision_context(payload)
    fallback = {}
    fallback_errors = []
    for sentence_id in expected:
        if sentence_id in accepted:
            continue
        try:
            fallback[sentence_id] = deterministic_fallback(latest[sentence_id], context)
        except (KeyError, TypeError, ValueError) as error:
            fallback_errors.append(f"{type(error).__name__}: {error}")
    accepted.update(fallback)
    unresolved = [sentence_id for sentence_id in expected if sentence_id not in accepted]
    audit.append(
        {
            "status": "deterministic_fallback",
            "accepted_ids": sorted(fallback),
            "unresolved_ids": unresolved,
            "validation_errors": fallback_errors,
        }
    )
    if not unresolved:
        return [accepted[sentence_id] for sentence_id in expected], attempts, audit
    raise ChunkInferenceError(last_error, attempts, audit)


def prediction_rows(
    rows: list[dict[str, str]], decisions: dict[str, dict[str, str]]
) -> list[dict[str, Any]]:
    output = []
    for row in rows:
        decision = decisions[row["sentence_id"]]
        label = decision["label"]
        output.append(
            {
                "sample_id": row["sample_id"],
                "sentence_id": row["sentence_id"],
                "sentence_text": row["sentence_text"],
                "poligraph_selected": row["poligraph_selected"],
                "data_processing_predicted": int(label != "none"),
                "dm_claim_predicted": int(label == "processing_and_minimization"),
                "label_class": label,
                "basis": decision["basis"],
                "practice_scope": decision["practice_scope"],
                "data_operation": decision["data_operation"],
                "operation_evidence": decision["operation_evidence"],
                "limit_dimension": decision["limit_dimension"],
                "limiting_evidence": decision["limiting_evidence"],
                "evidence_source_id": decision["evidence_source_id"],
                "evidence": decision["evidence"],
            }
        )
    return output


def write_raw_audit(path: Path, audit: dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_suffix(path.suffix + ".tmp")
    temporary.write_text(
        json.dumps(audit, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    temporary.replace(path)


def recover_completed_policy(
    path: Path,
    rows: list[dict[str, str]],
    model: str,
    api_mode: str,
    max_targets: int,
    context_sentences: int,
) -> tuple[list[dict[str, Any]], dict[str, Any], list[AttemptRecord]] | None:
    try:
        audit = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return None
    configuration = audit.get("configuration", {})
    expected_configuration = {
        "api_mode": api_mode,
        "max_targets": max_targets,
        "context_sentences": context_sentences,
    }
    if (
        audit.get("error")
        or audit.get("sample_id") != rows[0]["sample_id"]
        or audit.get("model") != model
        or audit.get("system_prompt") != SYSTEM_PROMPT
        or any(configuration.get(key) != value for key, value in expected_configuration.items())
    ):
        return None
    decisions: dict[str, dict[str, str]] = {}
    attempts = []
    try:
        for chunk in audit.get("chunks", []):
            latest: dict[str, dict[str, str]] = {}
            chunk_payload = None
            for item in chunk.get("attempts", []):
                if item.get("status") == "deterministic_fallback":
                    if chunk_payload is None:
                        return None
                    context = decision_context(chunk_payload)
                    for sentence_id in item.get("accepted_ids", []):
                        decisions[sentence_id] = deterministic_fallback(
                            latest[sentence_id], context
                        )
                    continue
                item_input = item["input"]
                chunk_payload = item_input
                usage = item.get("usage", {})
                attempts.append(
                    AttemptRecord(
                        rows[0]["sample_id"],
                        int(chunk["chunk_id"]),
                        int(item["attempt"]),
                        len(item_input.get("target_ids", [])),
                        0.0,
                        item.get("status", "success"),
                        int(usage.get("prompt_tokens", 0) or 0),
                        int(usage.get("completion_tokens", 0) or 0),
                        int(usage.get("total_tokens", 0) or 0),
                        "; ".join(item.get("validation_errors", [])[:5]),
                    )
                )
                if "response" not in item:
                    continue
                latest.update(
                    {
                        decision["id"]: decision
                        for decision in item["response"].get("decisions", [])
                        if isinstance(decision, dict) and decision.get("id")
                    }
                )
                valid, _ = collect_valid_decisions(item_input, item["response"])
                accepted_ids = set(item.get("accepted_ids", []))
                decisions.update(
                    {
                        sentence_id: decision
                        for sentence_id, decision in valid.items()
                        if sentence_id in accepted_ids
                    }
                )
    except (KeyError, TypeError, ValueError):
        return None
    expected = {row["sentence_id"] for row in rows}
    if set(decisions) != expected:
        return None
    status = {
        "sample_id": rows[0]["sample_id"],
        "sentence_count": len(rows),
        "successful_inference_calls": len(audit["chunks"]),
        "request_attempts": len(attempts),
        "invariant_repair_count": 0,
        "elapsed_seconds": "0.000",
        "status": "success",
        "error": "",
    }
    return prediction_rows(rows, decisions), status, attempts


def process_policy(
    model: str,
    api_mode: str,
    timeout: float,
    sample_id: str,
    rows: list[dict[str, str]],
    raw_dir: Path,
    max_targets: int,
    context_sentences: int,
) -> tuple[list[dict[str, Any]], dict[str, Any], list[AttemptRecord]]:
    started = time.monotonic()
    client = OpenAI(timeout=timeout)
    chunks = build_chunks(rows, max_targets, context_sentences)
    metadata = structural_metadata(rows)
    decisions = {}
    all_attempts = []
    chunk_audits = []
    try:
        for chunk in chunks:
            payload = build_chunk_payload(sample_id, rows, chunk, metadata)
            chunk_decisions, attempts, audit = classify_chunk(
                client, model, api_mode, sample_id, chunk, payload
            )
            all_attempts.extend(attempts)
            chunk_audits.append({"chunk_id": chunk.chunk_id, "attempts": audit})
            decisions.update({item["id"]: item for item in chunk_decisions})
        expected = {row["sentence_id"] for row in rows}
        if decisions.keys() != expected:
            raise ValueError("combined chunks do not cover the policy exactly once")
        write_raw_audit(
            raw_dir / f"{sample_id}.json",
            {
                "sample_id": sample_id,
                "model": model,
                "system_prompt": SYSTEM_PROMPT,
                "configuration": {
                    "api_mode": api_mode,
                    "max_targets": max_targets,
                    "context_sentences": context_sentences,
                },
                "chunks": chunk_audits,
            },
        )
        status = {
            "sample_id": sample_id,
            "sentence_count": len(rows),
            "successful_inference_calls": len(chunks),
            "request_attempts": len(all_attempts),
            "invariant_repair_count": 0,
            "elapsed_seconds": f"{time.monotonic() - started:.3f}",
            "status": "success",
            "error": "",
        }
        return prediction_rows(rows, decisions), status, all_attempts
    except Exception as error:
        if isinstance(error, ChunkInferenceError):
            all_attempts.extend(error.attempts)
            chunk_audits.append({"chunk_id": chunk.chunk_id, "attempts": error.audit})
        write_raw_audit(
            raw_dir / f"{sample_id}.json",
            {
                "sample_id": sample_id,
                "model": model,
                "system_prompt": SYSTEM_PROMPT,
                "configuration": {
                    "api_mode": api_mode,
                    "max_targets": max_targets,
                    "context_sentences": context_sentences,
                },
                "chunks": chunk_audits,
                "error": f"{type(error).__name__}: {error}",
            },
        )
        status = {
            "sample_id": sample_id,
            "sentence_count": len(rows),
            "successful_inference_calls": len(chunk_audits) - 1,
            "request_attempts": len(all_attempts),
            "invariant_repair_count": 0,
            "elapsed_seconds": f"{time.monotonic() - started:.3f}",
            "status": "failed",
            "error": f"{type(error).__name__}: {error}",
        }
        return [], status, all_attempts


def main() -> int:
    args = parse_args()
    policies = baseline.load_policies(args.source_csv)
    selected_ids = baseline.select_policy_ids(policies, args)
    if args.max_policy_sentences is not None:
        oversized_ids = [
            sample_id
            for sample_id in selected_ids
            if len(policies[sample_id]) > args.max_policy_sentences
        ]
        selected_ids = [
            sample_id
            for sample_id in selected_ids
            if len(policies[sample_id]) <= args.max_policy_sentences
        ]
        print(
            f"policy-size filter: selected={len(selected_ids)}, "
            f"skipped={len(oversized_ids)}, "
            f"maximum={args.max_policy_sentences}",
            flush=True,
        )
    if args.dry_run:
        for sample_id in selected_ids:
            rows = policies[sample_id]
            chunks = build_chunks(rows, args.max_targets, args.context_sentences)
            metadata = structural_metadata(rows)
            sizes = [
                len(json.dumps(build_chunk_payload(sample_id, rows, chunk, metadata), ensure_ascii=False))
                for chunk in chunks
            ]
            print(
                f"{sample_id}: sentences={len(rows)}, chunks={len(chunks)}, "
                f"max_input_characters={max(sizes, default=0)}, model={args.model}"
            )
        return 0
    if args.results_dir.exists() and any(args.results_dir.iterdir()):
        if not args.overwrite and not args.resume:
            raise FileExistsError(
                f"Results directory is not empty: {args.results_dir}; "
                "use --resume or --overwrite"
            )
        if args.overwrite:
            shutil.rmtree(args.results_dir)
    args.results_dir.mkdir(parents=True, exist_ok=True)
    raw_dir = args.results_dir / "raw_requests_and_responses"
    predictions = []
    statuses = []
    attempts = []
    pending_ids = list(selected_ids)
    if args.resume:
        pending_ids = []
        for sample_id in selected_ids:
            recovered = recover_completed_policy(
                raw_dir / f"{sample_id}.json",
                policies[sample_id],
                args.model,
                args.api_mode,
                args.max_targets,
                args.context_sentences,
            )
            if recovered is None:
                pending_ids.append(sample_id)
                continue
            rows, status, policy_attempts = recovered
            predictions.extend(rows)
            statuses.append(status)
            attempts.extend(policy_attempts)
        print(
            f"resume: recovered={len(selected_ids) - len(pending_ids)}, "
            f"pending={len(pending_ids)}",
            flush=True,
        )
    with ThreadPoolExecutor(max_workers=args.workers) as executor:
        futures = {
            executor.submit(
                process_policy,
                args.model,
                args.api_mode,
                args.timeout,
                sample_id,
                policies[sample_id],
                raw_dir,
                args.max_targets,
                args.context_sentences,
            ): sample_id
            for sample_id in pending_ids
        }
        for future in as_completed(futures):
            rows, status, policy_attempts = future.result()
            predictions.extend(rows)
            statuses.append(status)
            attempts.extend(policy_attempts)
            print(
                f"{status['sample_id']}: sentences={status['sentence_count']}, "
                f"calls={status['successful_inference_calls']}, "
                f"attempts={status['request_attempts']}, status={status['status']}",
                flush=True,
            )
    order = {sample_id: index for index, sample_id in enumerate(selected_ids)}
    sentence_order = {
        (sample_id, row["sentence_id"]): index
        for sample_id in selected_ids
        for index, row in enumerate(policies[sample_id])
    }
    predictions.sort(
        key=lambda row: (order[row["sample_id"]], sentence_order[(row["sample_id"], row["sentence_id"])])
    )
    statuses.sort(key=lambda row: order[row["sample_id"]])
    attempts.sort(key=lambda row: (order[row.sample_id], row.chunk_id, row.attempt))
    baseline.write_csv(
        args.results_dir / "predictions.csv",
        [
            "sample_id",
            "sentence_id",
            "sentence_text",
            "poligraph_selected",
            "data_processing_predicted",
            "dm_claim_predicted",
            "label_class",
            "basis",
            "practice_scope",
            "data_operation",
            "operation_evidence",
            "limit_dimension",
            "limiting_evidence",
            "evidence_source_id",
            "evidence",
        ],
        predictions,
    )
    baseline.write_csv(
        args.results_dir / "policy_status.csv",
        [
            "sample_id",
            "sentence_count",
            "successful_inference_calls",
            "request_attempts",
            "invariant_repair_count",
            "elapsed_seconds",
            "status",
            "error",
        ],
        statuses,
    )
    baseline.write_csv(
        args.results_dir / "api_attempts.csv",
        list(AttemptRecord.__dataclass_fields__),
        [asdict(record) for record in attempts],
    )
    return 0 if all(row["status"] == "success" for row in statuses) else 1


if __name__ == "__main__":
    raise SystemExit(main())
