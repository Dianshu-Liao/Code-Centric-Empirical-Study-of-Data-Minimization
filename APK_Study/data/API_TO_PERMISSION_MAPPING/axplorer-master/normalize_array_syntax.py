#!/usr/bin/env python3
"""
Normalize Axplorer mapping API signatures: convert array notation from [TypeName to TypeName[],
and JVM single-letter arrays in return types (I[], B[], etc.) to Java names (int[], byte[], ...),
matching FlowDroid call graph output.
Only processes framework-map-*.txt and sdk-map-*.txt; does not modify cp-map ([R]/[W] are read/write flags).
"""
import re
from pathlib import Path

# Match array types in API signatures: one or more [ + type name + comma or )
# Type names may include alnum, ., _, $
ARRAY_PATTERN = re.compile(r'(\[+)([a-zA-Z0-9_.$]+)([,\)])')

# JVM single-letter array return types -> Java names (only after ), i.e. return type)
JVM_RETURN_ARRAYS = (
    (')I[]', ')int[]'),
    (')B[]', ')byte[]'),
    (')J[]', ')long[]'),
    (')Z[]', ')boolean[]'),
    (')S[]', ')short[]'),
    (')F[]', ')float[]'),
    (')D[]', ')double[]'),
    (')C[]', ')char[]'),
)


def convert_api_signature(api_part: str) -> str:
    """Turn [TypeName into TypeName[], [[TypeName into TypeName[][], etc."""
    def repl(m):
        brackets = m.group(1)
        typename = m.group(2)
        punct = m.group(3)
        return typename + '[]' * len(brackets) + punct
    return ARRAY_PATTERN.sub(repl, api_part)


def convert_jvm_return_arrays(api_part: str) -> str:
    """Convert JVM single-letter arrays in return types to Java names."""
    out = api_part
    for old, new in JVM_RETURN_ARRAYS:
        out = out.replace(old, new)
    return out


def process_file(filepath: Path) -> int:
    """Process one file; return number of modified lines."""
    with open(filepath, 'r', encoding='utf-8', errors='replace') as f:
        lines = f.readlines()
    changed = 0
    new_lines = []
    for line in lines:
        if '  ::  ' not in line:
            new_lines.append(line)
            continue
        parts = line.split('  ::  ', 1)
        if len(parts) != 2:
            new_lines.append(line)
            continue
        api_part, rest = parts
        new_api = convert_api_signature(api_part)
        new_api = convert_jvm_return_arrays(new_api)
        if new_api != api_part:
            changed += 1
        new_lines.append(new_api + '  ::  ' + rest)
    if changed > 0:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.writelines(new_lines)
    return changed


def main():
    base = Path(__file__).resolve().parent
    total_changed = 0
    for api_dir in sorted(base.iterdir()):
        if not api_dir.is_dir() or not api_dir.name.startswith('api-'):
            continue
        for name in ('framework-map-', 'sdk-map-'):
            for f in api_dir.glob(f'{name}*.txt'):
                n = process_file(f)
                if n > 0:
                    print(f'{f.relative_to(base)}: {n} lines converted')
                    total_changed += n
    print(f'Total lines modified: {total_changed}.' if total_changed else 'No changes needed.')


if __name__ == '__main__':
    main()
