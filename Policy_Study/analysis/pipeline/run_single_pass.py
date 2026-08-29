#!/usr/bin/env python3
import argparse
import csv
import json
import shutil
import sys
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any

from openai import OpenAI


APPROACH_DIR = Path(__file__).resolve().parent
ANALYSIS_DIR = APPROACH_DIR.parent
DEFAULT_SOURCE_CSV = ANALYSIS_DIR / "work" / "sentence_annotation_dataset.csv"
DEFAULT_RESULTS_DIR = ANALYSIS_DIR / "work" / "single_pass_results"

MODEL = "gpt-5.4-mini-20260317"
MAX_API_ATTEMPTS = 3
RETRY_SECONDS = 5


SYSTEM_PROMPT = """You annotate every sentence-level text unit in one complete privacy policy.

Assign two binary labels to every supplied sentence ID.

DATA PROCESSING
Select a sentence when, interpreted in document context, it describes a concrete operation on data. Operations include collecting, receiving, accessing, using, analysing, storing, retaining, sharing, disclosing, selling, transferring, deleting, encrypting, decrypting, hashing, masking, anonymising, pseudonymising, aggregating, modifying, or otherwise transforming data. Negative statements such as "we do not collect location" still describe a data-processing practice. A list item may inherit an operation from its introductory sentence. Do not select ordinary headings, contact details, policy dates, definitions, generic legal or privacy statements, generic security assurances, or user rights that do not state a corresponding concrete data operation.

DATA-MINIMISATION CLAIM
Select a sentence when it describes data processing and explicitly limits the amount or type of data, the condition or functionality under which processing occurs, the permitted purpose, the recipient, the processing or storage location, the retention duration, or a condition triggering deletion or anonymisation. This includes collecting only necessary data, processing only while a feature is active, using data solely for a stated purpose, not collecting or using a data type, not selling or sharing data, processing only on the device, retaining data for a stated or necessary period, and deleting data after a stated event or when no longer needed. Ordinary processing or purpose descriptions without an explicit limitation are not data-minimisation claims. Encryption alone is data processing but not a data-minimisation claim.

Use the complete ordered policy for context. PoliGraph information is auxiliary evidence only: independently inspect every sentence because PoliGraph can miss relevant statements. When a reasonable reading satisfies a label, select the sentence; do not require special keywords.

Return only the IDs labelled 1. Every supplied ID omitted from a returned list is labelled 0. Every dm_claim_id must also appear in data_processing_ids."""


RESPONSE_FORMAT = {
    "type": "json_schema",
    "json_schema": {
        "name": "privacy_policy_positive_sentence_ids",
        "strict": True,
        "schema": {
            "type": "object",
            "properties": {
                "data_processing_ids": {
                    "type": "array",
                    "items": {"type": "string"},
                },
                "dm_claim_ids": {
                    "type": "array",
                    "items": {"type": "string"},
                },
            },
            "required": ["data_processing_ids", "dm_claim_ids"],
            "additionalProperties": False,
        },
    },
}


@dataclass
class AttemptRecord:
    sample_id: str
    attempt: int
    elapsed_seconds: float
    status: str
    prompt_tokens: int
    completion_tokens: int
    total_tokens: int
    error: str


class PolicyInferenceError(RuntimeError):
    def __init__(self, message: str, attempts: list[AttemptRecord]):
        super().__init__(message)
        self.attempts = attempts


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description=(
            "Classify each complete privacy policy in one independent LLM request. "
            "The script never reads human labels or earlier model predictions."
        )
    )
    parser.add_argument("--source-csv", type=Path, default=DEFAULT_SOURCE_CSV)
    parser.add_argument("--results-dir", type=Path, default=DEFAULT_RESULTS_DIR)
    parser.add_argument("--model", default=MODEL)
    parser.add_argument(
        "--policy-id",
        action="append",
        dest="policy_ids",
        help="Policy ID to process; repeat for multiple policies.",
    )
    parser.add_argument("--first", type=int, help="Process the first N non-empty policies.")
    parser.add_argument("--all", action="store_true", help="Process all non-empty policies.")
    parser.add_argument("--workers", type=int, default=1)
    parser.add_argument("--timeout", type=float, default=600.0)
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--overwrite", action="store_true")
    args = parser.parse_args()

    selectors = int(bool(args.policy_ids)) + int(args.first is not None) + int(args.all)
    if selectors != 1:
        parser.error("choose exactly one of --policy-id, --first, or --all")
    if args.first is not None and args.first <= 0:
        parser.error("--first must be greater than zero")
    if args.workers <= 0:
        parser.error("--workers must be greater than zero")
    return args


def sentence_sort_key(row: dict[str, str]) -> tuple[int, str]:
    value = row.get("sentence_order", "")
    try:
        return int(value), row["sentence_id"]
    except ValueError:
        return sys.maxsize, row["sentence_id"]


def load_policies(path: Path) -> dict[str, list[dict[str, str]]]:
    csv.field_size_limit(sys.maxsize)
    policies: dict[str, list[dict[str, str]]] = {}
    with path.open("r", encoding="utf-8-sig", newline="") as input_file:
        reader = csv.DictReader(input_file)
        required = {
            "sample_id",
            "sentence_id",
            "sentence_text",
            "sentence_order",
            "paragraph_id",
            "paragraph_role",
            "poligraph_selected",
            "poligraph_relations",
            "poligraph_actors",
            "poligraph_data_types",
            "poligraph_purpose_labels",
        }
        missing = required - set(reader.fieldnames or [])
        if missing:
            raise ValueError(f"Source CSV is missing columns: {sorted(missing)}")
        for row in reader:
            policies.setdefault(row["sample_id"], []).append(row)
    for rows in policies.values():
        rows.sort(key=sentence_sort_key)
    return policies


def parse_json_field(value: str) -> Any:
    value = value.strip()
    if not value:
        return None
    try:
        return json.loads(value)
    except json.JSONDecodeError:
        return value


def build_policy_payload(sample_id: str, rows: list[dict[str, str]]) -> dict[str, Any]:
    sentences = []
    for row in rows:
        sentence: dict[str, Any] = {
            "id": row["sentence_id"],
            "text": row["sentence_text"],
            "paragraph_id": row["paragraph_id"],
        }
        role = row["paragraph_role"].strip()
        if role and role != "paragraph":
            sentence["role"] = role
        if row["poligraph_selected"].strip() == "1":
            evidence = {}
            for output_name, source_name in (
                ("relations", "poligraph_relations"),
                ("actors", "poligraph_actors"),
                ("data_types", "poligraph_data_types"),
                ("purposes", "poligraph_purpose_labels"),
            ):
                value = parse_json_field(row[source_name])
                if value not in (None, "", []):
                    evidence[output_name] = value
            sentence["poligraph"] = evidence or {"selected": True}
        sentences.append(sentence)
    return {"policy_id": sample_id, "sentences": sentences}


def validate_response(
    rows: list[dict[str, str]], response_data: dict[str, Any]
) -> tuple[set[str], set[str], set[str]]:
    expected_ids = {row["sentence_id"] for row in rows}
    data_processing_ids = response_data.get("data_processing_ids")
    dm_claim_ids = response_data.get("dm_claim_ids")
    if not isinstance(data_processing_ids, list) or not isinstance(dm_claim_ids, list):
        raise ValueError("Response must contain two ID arrays")
    if not all(isinstance(value, str) for value in data_processing_ids + dm_claim_ids):
        raise ValueError("All returned IDs must be strings")

    data_processing = set(data_processing_ids)
    dm_claim = set(dm_claim_ids)
    unknown = (data_processing | dm_claim) - expected_ids
    if unknown:
        raise ValueError(f"Response contains unknown sentence IDs: {sorted(unknown)[:10]}")
    invariant_repairs = dm_claim - data_processing
    data_processing |= dm_claim
    return data_processing, dm_claim, invariant_repairs


def usage_values(response: Any) -> tuple[int, int, int]:
    usage = response.usage
    if usage is None:
        return 0, 0, 0
    return (
        int(getattr(usage, "prompt_tokens", 0) or 0),
        int(getattr(usage, "completion_tokens", 0) or 0),
        int(getattr(usage, "total_tokens", 0) or 0),
    )


def classify_policy(
    client: OpenAI,
    model: str,
    sample_id: str,
    rows: list[dict[str, str]],
    raw_dir: Path,
) -> tuple[set[str], set[str], set[str], list[AttemptRecord]]:
    payload = build_policy_payload(sample_id, rows)
    attempts: list[AttemptRecord] = []
    last_error = ""

    for attempt in range(1, MAX_API_ATTEMPTS + 1):
        started = time.monotonic()
        try:
            response = client.chat.completions.create(
                model=model,
                messages=[
                    {"role": "system", "content": SYSTEM_PROMPT},
                    {
                        "role": "user",
                        "content": json.dumps(
                            payload, ensure_ascii=False, separators=(",", ":")
                        ),
                    },
                ],
                response_format=RESPONSE_FORMAT,
                max_completion_tokens=32000,
            )
            response_text = response.choices[0].message.content or ""
            response_data = json.loads(response_text)
            data_processing, dm_claim, invariant_repairs = validate_response(
                rows, response_data
            )
            prompt_tokens, completion_tokens, total_tokens = usage_values(response)
            attempts.append(
                AttemptRecord(
                    sample_id,
                    attempt,
                    time.monotonic() - started,
                    "success",
                    prompt_tokens,
                    completion_tokens,
                    total_tokens,
                    "",
                )
            )
            raw_dir.mkdir(parents=True, exist_ok=True)
            (raw_dir / f"{sample_id}.json").write_text(
                json.dumps(
                    {
                        "sample_id": sample_id,
                        "model": model,
                        "system_prompt": SYSTEM_PROMPT,
                        "input": payload,
                        "response": response_data,
                        "deterministic_normalization": {
                            "dm_ids_added_to_data_processing_ids": sorted(
                                invariant_repairs
                            )
                        },
                        "usage": {
                            "prompt_tokens": prompt_tokens,
                            "completion_tokens": completion_tokens,
                            "total_tokens": total_tokens,
                        },
                    },
                    ensure_ascii=False,
                    indent=2,
                ),
                encoding="utf-8",
            )
            return data_processing, dm_claim, invariant_repairs, attempts
        except Exception as error:
            last_error = f"{type(error).__name__}: {error}"
            attempts.append(
                AttemptRecord(
                    sample_id,
                    attempt,
                    time.monotonic() - started,
                    "failed_attempt",
                    0,
                    0,
                    0,
                    last_error,
                )
            )
            if attempt < MAX_API_ATTEMPTS:
                time.sleep(RETRY_SECONDS)
    raise PolicyInferenceError(last_error, attempts)


def prediction_rows(
    rows: list[dict[str, str]], data_processing: set[str], dm_claim: set[str]
) -> list[dict[str, Any]]:
    output = []
    for row in rows:
        output.append(
            {
                "sample_id": row["sample_id"],
                "sentence_id": row["sentence_id"],
                "sentence_text": row["sentence_text"],
                "poligraph_selected": row["poligraph_selected"],
                "data_processing_predicted": int(row["sentence_id"] in data_processing),
                "dm_claim_predicted": int(row["sentence_id"] in dm_claim),
            }
        )
    return output


def process_policy(
    model: str,
    timeout: float,
    sample_id: str,
    rows: list[dict[str, str]],
    raw_dir: Path,
) -> tuple[list[dict[str, Any]], dict[str, Any], list[AttemptRecord]]:
    started = time.monotonic()
    client = OpenAI(timeout=timeout)
    try:
        data_processing, dm_claim, invariant_repairs, attempts = classify_policy(
            client, model, sample_id, rows, raw_dir
        )
        status = {
            "sample_id": sample_id,
            "sentence_count": len(rows),
            "successful_inference_calls": 1,
            "request_attempts": len(attempts),
            "invariant_repair_count": len(invariant_repairs),
            "elapsed_seconds": f"{time.monotonic() - started:.3f}",
            "status": "success",
            "error": "",
        }
        return prediction_rows(rows, data_processing, dm_claim), status, attempts
    except Exception as error:
        attempts = getattr(error, "attempts", [])
        status = {
            "sample_id": sample_id,
            "sentence_count": len(rows),
            "successful_inference_calls": 0,
            "request_attempts": len(attempts) or MAX_API_ATTEMPTS,
            "invariant_repair_count": 0,
            "elapsed_seconds": f"{time.monotonic() - started:.3f}",
            "status": "failed",
            "error": f"{type(error).__name__}: {error}",
        }
        return [], status, attempts


def write_csv(path: Path, fieldnames: list[str], rows: list[dict[str, Any]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="") as output_file:
        writer = csv.DictWriter(output_file, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)


def select_policy_ids(
    policies: dict[str, list[dict[str, str]]], args: argparse.Namespace
) -> list[str]:
    available = sorted(policies)
    if args.all:
        return available
    if args.first is not None:
        return available[: args.first]
    missing = sorted(set(args.policy_ids) - set(policies))
    if missing:
        raise ValueError(f"Policy IDs have no sentence rows: {missing}")
    return list(dict.fromkeys(args.policy_ids))


def main() -> int:
    args = parse_args()
    policies = load_policies(args.source_csv)
    selected_ids = select_policy_ids(policies, args)

    if args.dry_run:
        for sample_id in selected_ids:
            payload = build_policy_payload(sample_id, policies[sample_id])
            encoded = json.dumps(payload, ensure_ascii=False, separators=(",", ":"))
            print(
                f"{sample_id}: sentences={len(policies[sample_id])}, "
                f"input_characters={len(encoded)}, model={args.model}"
            )
        return 0

    if args.results_dir.exists() and any(args.results_dir.iterdir()):
        if not args.overwrite:
            raise FileExistsError(
                f"Results directory is not empty: {args.results_dir}; use --overwrite"
            )
        shutil.rmtree(args.results_dir)
    args.results_dir.mkdir(parents=True, exist_ok=True)
    raw_dir = args.results_dir / "raw_requests_and_responses"

    all_predictions: list[dict[str, Any]] = []
    all_statuses: list[dict[str, Any]] = []
    all_attempts: list[AttemptRecord] = []

    with ThreadPoolExecutor(max_workers=args.workers) as executor:
        futures = {
            executor.submit(
                process_policy,
                args.model,
                args.timeout,
                sample_id,
                policies[sample_id],
                raw_dir,
            ): sample_id
            for sample_id in selected_ids
        }
        for future in as_completed(futures):
            sample_id = futures[future]
            predictions, status, attempts = future.result()
            all_predictions.extend(predictions)
            all_statuses.append(status)
            all_attempts.extend(attempts)
            print(
                f"{sample_id}: sentences={status['sentence_count']}, "
                f"successful_calls={status['successful_inference_calls']}, "
                f"attempts={status['request_attempts']}, status={status['status']}",
                flush=True,
            )

    order = {sample_id: index for index, sample_id in enumerate(selected_ids)}
    sentence_order = {
        (sample_id, row["sentence_id"]): index
        for sample_id in selected_ids
        for index, row in enumerate(policies[sample_id])
    }
    all_predictions.sort(
        key=lambda row: (
            order[row["sample_id"]],
            sentence_order[(row["sample_id"], row["sentence_id"])],
        )
    )
    all_statuses.sort(key=lambda row: order[row["sample_id"]])
    all_attempts.sort(key=lambda row: (order[row.sample_id], row.attempt))

    write_csv(
        args.results_dir / "predictions.csv",
        [
            "sample_id",
            "sentence_id",
            "sentence_text",
            "poligraph_selected",
            "data_processing_predicted",
            "dm_claim_predicted",
        ],
        all_predictions,
    )
    write_csv(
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
        all_statuses,
    )
    write_csv(
        args.results_dir / "api_attempts.csv",
        [
            "sample_id",
            "attempt",
            "elapsed_seconds",
            "status",
            "prompt_tokens",
            "completion_tokens",
            "total_tokens",
            "error",
        ],
        [asdict(record) for record in all_attempts],
    )

    return 0 if all(row["status"] == "success" for row in all_statuses) else 1


if __name__ == "__main__":
    raise SystemExit(main())
