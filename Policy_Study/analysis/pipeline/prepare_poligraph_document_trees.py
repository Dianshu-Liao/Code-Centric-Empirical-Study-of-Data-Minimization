#!/usr/bin/env python3

import argparse
import json
import re
from pathlib import Path


ANALYSIS_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_SAMPLE_DIR = ANALYSIS_ROOT / "work/poligraph_samples"
SENTENCE_BOUNDARY = re.compile(r"(?<=[.!?])\s+(?=[A-Z0-9])")


def split_long_line(line: str, limit: int = 1_000) -> list[str]:
    if len(line) <= limit:
        return [line]
    sentences = SENTENCE_BOUNDARY.split(line)
    chunks = []
    current = []
    current_length = 0
    for sentence in sentences:
        if current and current_length + len(sentence) + 1 > limit:
            chunks.append(" ".join(current))
            current = []
            current_length = 0
        current.append(sentence)
        current_length += len(sentence) + 1
    if current:
        chunks.append(" ".join(current))
    return chunks


def looks_like_heading(line: str) -> bool:
    if not 2 <= len(line) <= 100 or line.endswith((".", ";", ",")):
        return False
    words = line.split()
    if len(words) > 12:
        return False
    title_case_words = sum(word[:1].isupper() for word in words if word[:1].isalpha())
    return title_case_words >= max(1, len(words) // 2)


def text_node(text: str) -> dict:
    return {"role": "text", "name": text}


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--sample-dir", type=Path, default=DEFAULT_SAMPLE_DIR)
    args = parser.parse_args()

    sample_count = 0
    for sample_dir in sorted(args.sample_dir.glob("policy_*")):
        text_path = sample_dir / "input.txt"
        if not text_path.is_file():
            continue
        nodes = []
        for raw_line in text_path.read_text(encoding="utf-8", errors="replace").splitlines():
            line = " ".join(raw_line.split())
            if not line:
                continue
            for chunk in split_long_line(line):
                if looks_like_heading(chunk):
                    nodes.append({"role": "heading", "level": 2, "children": [text_node(chunk)]})
                else:
                    nodes.append({"role": "paragraph", "children": [text_node(chunk)]})
        tree = {"role": "document", "children": nodes}
        (sample_dir / "accessibility_tree.json").write_text(
            json.dumps(tree, ensure_ascii=False),
            encoding="utf-8",
        )
        sample_count += 1
    print(f"Prepared document trees for {sample_count} policies")


if __name__ == "__main__":
    main()
