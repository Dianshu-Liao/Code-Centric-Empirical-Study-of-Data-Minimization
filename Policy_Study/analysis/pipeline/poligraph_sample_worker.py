#!/usr/bin/env python3

import argparse
import csv
import importlib.resources as pkg_resources
import os
import time
import traceback
from pathlib import Path

import poligrapher
from poligrapher.annotators import (
    CollectionAnnotator,
    CoreferenceAnnotator,
    ListAnnotator,
    PurposeAnnotator,
    SubjectAnnotator,
    SubsumptionAnnotator,
)
from poligrapher.document import PolicyDocument
from poligrapher.graph_utils import yaml_dump_graph
from poligrapher.scripts.build_graph import GraphBuilder, trim_graph
from poligrapher.utils import setup_nlp_pipeline


STATUS_FIELDS = (
    "sample_id",
    "status",
    "init_seconds",
    "annotator_seconds",
    "graph_seconds",
    "runtime_seconds",
    "error_message",
)


def write_status(path: Path, rows: list[dict[str, str]]) -> None:
    temporary = path.with_suffix(".csv.tmp")
    with temporary.open("w", newline="", encoding="utf-8") as output_file:
        writer = csv.DictWriter(output_file, fieldnames=STATUS_FIELDS)
        writer.writeheader()
        writer.writerows(rows)
    temporary.replace(path)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--status-file", required=True, type=Path)
    parser.add_argument("workdirs", nargs="+", type=Path)
    args = parser.parse_args()

    nlp = setup_nlp_pipeline("")
    annotators = [
        SubsumptionAnnotator(nlp),
        CoreferenceAnnotator(nlp),
        CollectionAnnotator(nlp),
        PurposeAnnotator(nlp),
        ListAnnotator(nlp),
        SubjectAnnotator(nlp),
    ]
    with pkg_resources.path(poligrapher, "extra-data") as extra_data:
        graph_builder = GraphBuilder(
            extra_data / "phrase_map.yml",
            extra_data / "entity_info.json",
            extra_data / "purpose_classification",
            "extended",
        )

    rows = []
    for index, workdir in enumerate(args.workdirs, start=1):
        total_start = time.perf_counter()
        init_seconds = 0.0
        annotator_seconds = 0.0
        graph_seconds = 0.0
        status = "completed"
        error_message = ""

        try:
            graph_path = workdir / "graph-extended.yml"
            if graph_path.is_file():
                status = "already_completed"
            else:
                init_start = time.perf_counter()
                if (workdir / "document.pickle").is_file():
                    document = PolicyDocument.load(workdir, nlp)
                else:
                    document = PolicyDocument.initialize(workdir, nlp=nlp)
                    document.save()
                init_seconds = time.perf_counter() - init_start

                annotator_start = time.perf_counter()
                document.token_relationship.clear()
                for annotator in annotators:
                    annotator.annotate(document)
                document.save()
                annotator_seconds = time.perf_counter() - annotator_start

                graph_start = time.perf_counter()
                full_graph = graph_builder.build_graph(document)
                with (workdir / "graph-extended.full.yml").open(
                    "w", encoding="utf-8"
                ) as output_file:
                    yaml_dump_graph(full_graph, output_file)
                with graph_path.open("w", encoding="utf-8") as output_file:
                    yaml_dump_graph(trim_graph(full_graph), output_file)
                graph_seconds = time.perf_counter() - graph_start
        except Exception as error:
            status = "error"
            error_message = f"{type(error).__name__}: {error}"
            traceback.print_exc()

        rows.append(
            {
                "sample_id": workdir.name,
                "status": status,
                "init_seconds": f"{init_seconds:.3f}",
                "annotator_seconds": f"{annotator_seconds:.3f}",
                "graph_seconds": f"{graph_seconds:.3f}",
                "runtime_seconds": f"{time.perf_counter() - total_start:.3f}",
                "error_message": error_message,
            }
        )
        write_status(args.status_file, rows)
        print(
            f"[{index}/{len(args.workdirs)}] {workdir.name} "
            f"{status} {rows[-1]['runtime_seconds']}s",
            flush=True,
        )

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
