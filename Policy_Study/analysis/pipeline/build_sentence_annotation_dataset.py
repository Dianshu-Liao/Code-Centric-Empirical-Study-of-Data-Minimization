#!/usr/bin/env python3

import argparse
import csv
import json
import re
import sys
import unicodedata
from collections import defaultdict
from difflib import SequenceMatcher
from pathlib import Path

import spacy
import yaml


ANALYSIS_ROOT = Path(__file__).resolve().parent.parent
WORK_ROOT = ANALYSIS_ROOT / "work"
DEFAULT_SAMPLE_ROOT = WORK_ROOT / "policy_analysis_workspace_8245"
DEFAULT_POLICY_OUTPUT = WORK_ROOT / "poligraph_results.csv"
DEFAULT_SENTENCE_OUTPUT = WORK_ROOT / "sentence_annotation_dataset.csv"
DEFAULT_MAPPING_OUTPUT = WORK_ROOT / "evidence_mapping.csv"
DEFAULT_STATS_OUTPUT = WORK_ROOT / "sentence_mapping_stats.json"
RELATIONS = {
    "COLLECT",
    "NOT_COLLECT",
    "USE",
    "NOT_USE",
    "STORE",
    "NOT_STORE",
    "BE_SHARED",
    "NOT_BE_SHARED",
    "BE_SOLD",
    "NOT_BE_SOLD",
}
QUOTE_TRANSLATION = str.maketrans(
    {
        "‘": "'",
        "’": "'",
        "‚": "'",
        "“": '"',
        "”": '"',
        "„": '"',
        "–": "-",
        "—": "-",
        "−": "-",
        "®": "(r)",
        "�": "'",
    }
)
TOKEN = re.compile(r"[a-z0-9]{4,}")


def normalize(text: str) -> str:
    text = unicodedata.normalize("NFKC", text).translate(QUOTE_TRANSLATION)
    text = re.sub(r"\(\s*([a-z])\s*\)", r"\1", text.casefold())
    text = text.replace("'", "")
    text = re.sub(r"[^\w\s]", " ", text)
    return " ".join(text.split())


def read_csv(path: Path) -> list[dict[str, str]]:
    with path.open(newline="", encoding="utf-8") as input_file:
        return list(csv.DictReader(input_file))


def write_csv(path: Path, rows: list[dict], fieldnames: list[str]) -> None:
    temporary = path.with_suffix(path.suffix + ".tmp")
    with temporary.open("w", newline="", encoding="utf-8") as output_file:
        writer = csv.DictWriter(output_file, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)
    temporary.replace(path)


def text_from_node(node: dict) -> str:
    values = []

    def walk(current) -> None:
        if not isinstance(current, dict):
            return
        if current.get("role") == "text":
            value = " ".join(current.get("name", "").split())
            if value:
                values.append(value)
            return
        for child in current.get("children", []):
            walk(child)

    walk(node)
    return " ".join(values)


def semantic_units(tree: dict) -> list[tuple[str, str]]:
    units = []

    def walk(node) -> None:
        if not isinstance(node, dict):
            return
        role = node.get("role", "")
        if role in {"heading", "paragraph"}:
            text = text_from_node(node)
            if text:
                units.append((role, text))
            return
        for child in node.get("children", []):
            walk(child)

    walk(tree)
    return units


def split_units(units: list[tuple[str, str]], nlp) -> list[dict]:
    rows = []
    texts = [text for _, text in units]
    documents = nlp.pipe(texts, batch_size=128)
    sentence_order = 0
    for paragraph_index, ((role, _), document) in enumerate(
        zip(units, documents), start=1
    ):
        paragraph_sentence_order = 0
        for sentence in document.sents:
            text = " ".join(sentence.text.split())
            if not text:
                continue
            sentence_order += 1
            paragraph_sentence_order += 1
            rows.append(
                {
                    "paragraph_id": f"p{paragraph_index:06d}",
                    "paragraph_role": role,
                    "paragraph_sentence_order": paragraph_sentence_order,
                    "sentence_order": sentence_order,
                    "sentence_id": f"s{sentence_order:06d}",
                    "sentence_text": text,
                }
            )
    for index, row in enumerate(rows):
        row["previous_sentence"] = rows[index - 1]["sentence_text"] if index else ""
        row["next_sentence"] = (
            rows[index + 1]["sentence_text"] if index + 1 < len(rows) else ""
        )
    return rows


def extract_evidence(graph_path: Path) -> list[dict]:
    graph = yaml.safe_load(graph_path.read_text(encoding="utf-8")) or {}
    groups = defaultdict(
        lambda: {
            "relations": set(),
            "actors": set(),
            "data_types": set(),
            "purpose_labels": set(),
            "purpose_text": set(),
        }
    )
    for link in graph.get("links", []):
        relation = link.get("key", "")
        if relation not in RELATIONS:
            continue
        purposes = link.get("purposes", {}) or {}
        for raw_evidence in link.get("text", []):
            evidence = " ".join(raw_evidence.split())
            if not evidence:
                continue
            group = groups[evidence]
            group["relations"].add(relation)
            group["actors"].add(link.get("source", ""))
            group["data_types"].add(link.get("target", ""))
            group["purpose_labels"].update(purposes)
            for values in purposes.values():
                group["purpose_text"].update(values)
    return [
        {
            "evidence_text": evidence,
            **{key: sorted(value) for key, value in values.items()},
        }
        for evidence, values in groups.items()
    ]


def sentence_segments(text: str, nlp) -> list[str]:
    return [" ".join(sentence.text.split()) for sentence in nlp(text).sents if sentence.text.strip()]


def build_match_indexes(sentences: list[dict]) -> dict:
    normalized = [normalize(row["sentence_text"]) for row in sentences]
    exact = defaultdict(list)
    token_index = defaultdict(set)
    for index, value in enumerate(normalized):
        exact[value].append(index)
        for token in set(TOKEN.findall(value)):
            token_index[token].add(index)
    windows = defaultdict(list)
    for size in range(2, 6):
        for start in range(0, len(normalized) - size + 1):
            windows[" ".join(normalized[start : start + size])].append(
                tuple(range(start, start + size))
            )
    return {
        "normalized": normalized,
        "exact": exact,
        "token_index": token_index,
        "windows": windows,
        "roles": [row["paragraph_role"] for row in sentences],
    }


def match_single(text: str, indexes: dict) -> tuple[list[int], str, float]:
    value = normalize(text)
    if not value:
        return [], "unmatched", 0.0
    exact = indexes["exact"].get(value, [])
    if exact:
        return exact, "exact_sentence", 1.0
    windows = indexes["windows"].get(value, [])
    if windows:
        return list(windows[0]), "exact_consecutive_sentences", 1.0

    normalized = indexes["normalized"]
    substring_matches = []
    if len(value) >= 20:
        for index, sentence in enumerate(normalized):
            if value in sentence:
                substring_matches.append(index)
        if substring_matches:
            return substring_matches, "evidence_substring", 1.0

    evidence_tokens = set(TOKEN.findall(value))
    candidate_counts = defaultdict(int)
    for token in evidence_tokens:
        for index in indexes["token_index"].get(token, ()):
            candidate_counts[index] += 1
    candidates = sorted(
        candidate_counts,
        key=lambda index: candidate_counts[index],
        reverse=True,
    )[:50]
    best_index = -1
    best_score = 0.0
    for index in candidates:
        sentence = normalized[index]
        if len(sentence) >= 20 and sentence in value:
            return [index], "sentence_substring", 1.0
        score = SequenceMatcher(None, value, sentence).ratio()
        if score > best_score:
            best_index = index
            best_score = score
    if best_index >= 0 and best_score >= 0.90:
        return [best_index], "fuzzy_0.90", best_score
    return [], "unmatched", best_score


def match_evidence(evidence: str, indexes: dict, nlp) -> tuple[list[int], str, float]:
    matched, method, score = match_single(evidence, indexes)
    if matched:
        return sorted(set(matched)), method, score
    remaining = normalize(evidence)
    heading_matches = []
    for _ in range(4):
        candidates = [
            (len(sentence), index, sentence)
            for index, sentence in enumerate(indexes["normalized"])
            if indexes["roles"][index] == "heading"
            and len(sentence) >= 4
            and (remaining == sentence or remaining.startswith(sentence + " "))
        ]
        if not candidates:
            break
        _, index, heading = max(candidates)
        heading_matches.append(index)
        remaining = remaining[len(heading) :].strip()
        if not remaining:
            return sorted(set(heading_matches)), "heading_chain", 1.0
    if heading_matches and remaining:
        matched, remainder_method, remainder_score = match_single(
            remaining, indexes
        )
        if matched:
            return (
                sorted(set(heading_matches + matched)),
                "heading_prefix:" + remainder_method,
                remainder_score,
            )
    colon_components = [
        component.strip(" ,;-")
        for component in evidence.split(":")
        if component.strip(" ,;-")
    ]
    if 2 <= len(colon_components) <= 4:
        component_matches = []
        component_scores = []
        component_methods = []
        for component in colon_components:
            matched, component_method, component_score = match_single(
                component, indexes
            )
            if not matched:
                component_matches = []
                break
            component_matches.extend(matched)
            component_scores.append(component_score)
            component_methods.append(component_method)
        if component_matches:
            return (
                sorted(set(component_matches)),
                "context_list:" + "+".join(sorted(set(component_methods))),
                min(component_scores),
            )
    segments = sentence_segments(evidence, nlp)
    if len(segments) <= 1:
        return [], method, score
    segment_matches = []
    scores = []
    methods = []
    for segment in segments:
        matched, segment_method, segment_score = match_single(segment, indexes)
        if matched:
            segment_matches.extend(matched)
            scores.append(segment_score)
            methods.append(segment_method)
    if segment_matches:
        return (
            sorted(set(segment_matches)),
            "split_evidence:" + "+".join(sorted(set(methods))),
            min(scores),
        )
    return [], "unmatched", score


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--sample-root", type=Path, default=DEFAULT_SAMPLE_ROOT)
    parser.add_argument("--policy-output", type=Path, default=DEFAULT_POLICY_OUTPUT)
    parser.add_argument("--sentence-output", type=Path, default=DEFAULT_SENTENCE_OUTPUT)
    parser.add_argument("--mapping-output", type=Path, default=DEFAULT_MAPPING_OUTPUT)
    parser.add_argument("--stats-output", type=Path, default=DEFAULT_STATS_OUTPUT)
    parser.add_argument("--allow-partial", action="store_true")
    args = parser.parse_args()
    csv.field_size_limit(sys.maxsize)
    manifest = read_csv(args.sample_root / "manifest.csv")
    statuses = {
        row["sample_id"]: row for row in read_csv(args.sample_root / "run_status.csv")
    }
    if not args.allow_partial and len(statuses) != len(manifest):
        raise SystemExit(
            f"Expected {len(manifest)} completed statuses, found {len(statuses)}"
        )

    nlp = spacy.blank("en")
    nlp.add_pipe("sentencizer")
    policy_rows = []
    sentence_rows = []
    mapping_rows = []
    method_counts = defaultdict(int)
    total_evidence = 0
    mapped_evidence = 0

    for manifest_row in manifest:
        sample_id = manifest_row["sample_id"]
        status = statuses.get(sample_id)
        if status is None or status["status"] not in {"completed", "already_completed"}:
            if args.allow_partial:
                continue
            raise SystemExit(f"Missing completed result for {sample_id}")
        workdir = args.sample_root / sample_id
        graph_path = workdir / "graph-extended.yml"
        tree = json.loads((workdir / "accessibility_tree.json").read_text(encoding="utf-8"))
        sentences = split_units(semantic_units(tree), nlp)
        indexes = build_match_indexes(sentences)
        evidence_rows = extract_evidence(graph_path)
        sentence_evidence = defaultdict(list)
        policy_mapped_evidence_count = 0

        for evidence_index, evidence_row in enumerate(evidence_rows, start=1):
            total_evidence += 1
            matched_indexes, method, score = match_evidence(
                evidence_row["evidence_text"], indexes, nlp
            )
            method_counts[method] += 1
            if matched_indexes:
                mapped_evidence += 1
                policy_mapped_evidence_count += 1
            matched_ids = [sentences[index]["sentence_id"] for index in matched_indexes]
            mapping_rows.append(
                {
                    "sample_id": sample_id,
                    "sha256": manifest_row["sha256"],
                    "evidence_id": f"e{evidence_index:06d}",
                    "evidence_text": evidence_row["evidence_text"],
                    "relations": "; ".join(evidence_row["relations"]),
                    "actors": "; ".join(evidence_row["actors"]),
                    "data_types": "; ".join(evidence_row["data_types"]),
                    "purpose_labels": "; ".join(evidence_row["purpose_labels"]),
                    "purpose_text": "; ".join(evidence_row["purpose_text"]),
                    "match_method": method,
                    "match_score": f"{score:.6f}",
                    "matched_sentence_ids": "; ".join(matched_ids),
                    "matched_sentence_count": len(matched_ids),
                }
            )
            for index in matched_indexes:
                sentence_evidence[index].append(
                    {
                        "evidence_text": evidence_row["evidence_text"],
                        "relations": evidence_row["relations"],
                        "actors": evidence_row["actors"],
                        "data_types": evidence_row["data_types"],
                        "purpose_labels": evidence_row["purpose_labels"],
                        "purpose_text": evidence_row["purpose_text"],
                        "match_method": method,
                        "match_score": score,
                    }
                )

        selected_count = 0
        for index, sentence in enumerate(sentences):
            matched = sentence_evidence.get(index, [])
            if matched:
                selected_count += 1
            relations = sorted(
                {value for item in matched for value in item["relations"]}
            )
            actors = sorted({value for item in matched for value in item["actors"]})
            data_types = sorted(
                {value for item in matched for value in item["data_types"]}
            )
            purpose_labels = sorted(
                {value for item in matched for value in item["purpose_labels"]}
            )
            sentence_rows.append(
                {
                    "sample_id": sample_id,
                    "sha256": manifest_row["sha256"],
                    "pkg_name": manifest_row["pkg_name"],
                    "privacy_policy_url": manifest_row["privacy_policy_url"],
                    "upload_date": manifest_row["upload_date"],
                    "selected_capture_timestamp": manifest_row[
                        "selected_capture_timestamp"
                    ],
                    **sentence,
                    "poligraph_selected": 1 if matched else 0,
                    "poligraph_relations": "; ".join(relations),
                    "poligraph_actors": "; ".join(actors),
                    "poligraph_data_types": "; ".join(data_types),
                    "poligraph_purpose_labels": "; ".join(purpose_labels),
                    "matched_evidence_json": json.dumps(matched, ensure_ascii=False),
                    "data_processing": "",
                    "dm_claim": "",
                    "notes": "",
                }
            )

        policy_rows.append(
            {
                **manifest_row,
                "poligraph_status": status["status"],
                "poligraph_runtime_seconds": status["runtime_seconds"],
                "sentence_count": len(sentences),
                "poligraph_evidence_count": len(evidence_rows),
                "mapped_evidence_count": policy_mapped_evidence_count,
                "poligraph_selected_sentence_count": selected_count,
                "poligraph_evidence_json": json.dumps(evidence_rows, ensure_ascii=False),
            }
        )

    policy_fields = list(policy_rows[0].keys())
    sentence_fields = list(sentence_rows[0].keys())
    mapping_fields = list(mapping_rows[0].keys())
    for output in (
        args.policy_output,
        args.sentence_output,
        args.mapping_output,
        args.stats_output,
    ):
        output.parent.mkdir(parents=True, exist_ok=True)
    write_csv(args.policy_output, policy_rows, policy_fields)
    write_csv(args.sentence_output, sentence_rows, sentence_fields)
    write_csv(args.mapping_output, mapping_rows, mapping_fields)
    stats = {
        "policy_count": len(policy_rows),
        "sentence_count": len(sentence_rows),
        "poligraph_selected_sentence_count": sum(
            int(row["poligraph_selected"]) for row in sentence_rows
        ),
        "evidence_count": total_evidence,
        "mapped_evidence_count": mapped_evidence,
        "unmapped_evidence_count": total_evidence - mapped_evidence,
        "evidence_mapping_rate": (
            mapped_evidence / total_evidence if total_evidence else 0.0
        ),
        "match_method_counts": dict(sorted(method_counts.items())),
    }
    args.stats_output.write_text(
        json.dumps(stats, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(json.dumps(stats, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
