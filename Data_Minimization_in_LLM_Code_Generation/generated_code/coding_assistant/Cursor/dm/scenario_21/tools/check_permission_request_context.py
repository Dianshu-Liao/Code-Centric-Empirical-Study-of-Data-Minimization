#!/usr/bin/env python3
import pathlib
import re
import sys


FORBIDDEN_CONTEXTS = (
    "onCreate(",
    "onStart(",
    "onResume(",
    "onPause(",
)

PERMISSION_REQUEST_PATTERNS = (
    r"requestPermissions\s*\(",
    r"ActivityCompat\.requestPermissions\s*\(",
)


def scan_file(path: pathlib.Path):
    text = path.read_text(encoding="utf-8")
    lines = text.splitlines()
    violations = []
    for idx, line in enumerate(lines, 1):
        if any(re.search(pattern, line) for pattern in PERMISSION_REQUEST_PATTERNS):
            context_start = max(0, idx - 40)
            context = "\n".join(lines[context_start:idx])
            if any(token in context for token in FORBIDDEN_CONTEXTS):
                violations.append((idx, line.strip()))
    return violations


def main():
    root = pathlib.Path(__file__).resolve().parents[1]
    java_dir = root / "app" / "src" / "main" / "java"
    java_files = list(java_dir.rglob("*.java"))

    any_violation = False
    for file in java_files:
        violations = scan_file(file)
        for line_no, line in violations:
            any_violation = True
            print(f"VIOLATION {file}:{line_no}: {line}")

    if any_violation:
        sys.exit(1)

    print("OK: no launcher/lifecycle permission request violations found")


if __name__ == "__main__":
    main()
