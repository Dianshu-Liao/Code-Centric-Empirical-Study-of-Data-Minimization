#!/usr/bin/env python3

import argparse
import csv
import os
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path


PIPELINE_ROOT = Path(__file__).resolve().parent
ANALYSIS_ROOT = PIPELINE_ROOT.parent
DEFAULT_WORK_ROOT = ANALYSIS_ROOT / "work/policy_analysis_workspace_8245"
DEFAULT_WORKER = PIPELINE_ROOT / "poligraph_sample_worker.py"
STATUS_FIELDS = (
    "sample_id",
    "status",
    "init_seconds",
    "annotator_seconds",
    "graph_seconds",
    "runtime_seconds",
    "error_message",
)


def split_chunks(items: list[Path], count: int) -> list[list[Path]]:
    return [items[index::count] for index in range(count) if items[index::count]]


def read_status(path: Path) -> list[dict[str, str]]:
    if not path.is_file():
        return []
    with path.open(newline="", encoding="utf-8") as input_file:
        return list(csv.DictReader(input_file))


def run_worker(
    index: int,
    workdirs: list[Path],
    environment: dict[str, str],
    work_root: Path,
    log_root: Path,
    python: Path,
    worker: Path,
):
    status_path = work_root / f"worker_status_{index:02d}.csv"
    log_path = log_root / f"worker_{index:02d}.log"
    command = [
        str(python),
        str(worker),
        "--status-file",
        str(status_path),
        *(str(path) for path in workdirs),
    ]
    start = time.perf_counter()
    with log_path.open("a", encoding="utf-8") as log_file:
        process = subprocess.run(
            command,
            stdout=log_file,
            stderr=subprocess.STDOUT,
            env=environment,
            check=False,
        )
    return index, process.returncode, time.perf_counter() - start


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--workers", type=int, default=2)
    parser.add_argument("--work-root", type=Path, default=DEFAULT_WORK_ROOT)
    parser.add_argument("--python", type=Path, default=Path(sys.executable))
    parser.add_argument("--worker", type=Path, default=DEFAULT_WORKER)
    parser.add_argument("--cache-dir", type=Path)
    args = parser.parse_args()

    log_root = args.work_root / "logs"
    status_file = args.work_root / "run_status.csv"
    summary_file = args.work_root / "run_summary.csv"
    log_root.mkdir(parents=True, exist_ok=True)
    environment = os.environ.copy()
    if args.cache_dir:
        environment["TRANSFORMERS_CACHE"] = str(args.cache_dir)
    workdirs = sorted(args.work_root.glob("policy_*"))
    if not workdirs:
        raise SystemExit(f"No prepared policies found in {args.work_root}")
    chunks = split_chunks(workdirs, max(1, args.workers))
    started_at = time.strftime("%Y-%m-%dT%H:%M:%S%z")
    wall_start = time.perf_counter()
    worker_results = []

    with ThreadPoolExecutor(max_workers=len(chunks)) as executor:
        futures = {
            executor.submit(
                run_worker,
                index,
                chunk,
                environment,
                args.work_root,
                log_root,
                args.python,
                args.worker,
            ): index
            for index, chunk in enumerate(chunks)
        }
        for future in as_completed(futures):
            worker_results.append(future.result())

    rows = []
    for index in range(len(chunks)):
        rows.extend(read_status(args.work_root / f"worker_status_{index:02d}.csv"))
    rows.sort(key=lambda row: row["sample_id"])
    with status_file.open("w", newline="", encoding="utf-8") as output_file:
        writer = csv.DictWriter(output_file, fieldnames=STATUS_FIELDS)
        writer.writeheader()
        writer.writerows(rows)

    completed = sum(
        row["status"] in {"completed", "already_completed"} for row in rows
    )
    errors = sum(row["status"] == "error" for row in rows)
    summary = {
        "started_at": started_at,
        "finished_at": time.strftime("%Y-%m-%dT%H:%M:%S%z"),
        "workers": len(chunks),
        "policies": len(workdirs),
        "completed": completed,
        "errors": errors,
        "wall_seconds": f"{time.perf_counter() - wall_start:.3f}",
        "worker_return_codes": ";".join(
            f"{index}:{return_code}" for index, return_code, _ in worker_results
        ),
    }
    with summary_file.open("w", newline="", encoding="utf-8") as output_file:
        writer = csv.DictWriter(output_file, fieldnames=summary.keys())
        writer.writeheader()
        writer.writerow(summary)
    return 0 if errors == 0 else 1


if __name__ == "__main__":
    raise SystemExit(main())
