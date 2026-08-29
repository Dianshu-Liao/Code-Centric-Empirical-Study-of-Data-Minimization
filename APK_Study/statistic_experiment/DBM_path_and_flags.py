
import csv
import sys
from collections import Counter, defaultdict
from pathlib import Path


PATH_ALL_VALUES = ('', '.', './')


def _read_merged(merged_csv: Path):
    """Rows: (parent_section, element_tag, domain, path, frequency)."""
    rows = []
    with open(merged_csv, 'r', encoding='utf-8-sig', newline='') as f:
        r = csv.DictReader(f)
        for row in r:
            freq = int(row.get('frequency', 0))
            rows.append((row.get('parent_section', ''), row.get('element_tag', ''), row.get('domain', ''), row.get('path', ''), freq))
    return rows


def _read_by_section(by_section_csv: Path):
    """Rows: (parent_section, element_tag, domain, path, frequency)."""
    rows = []
    with open(by_section_csv, 'r', encoding='utf-8-sig', newline='') as f:
        r = csv.DictReader(f)
        for row in r:
            freq = int(row.get('frequency', 0))
            rows.append((row.get('parent_section', ''), row.get('element_tag', ''), row.get('domain', ''), row.get('path', ''), freq))
    return rows


def _read_rules(rules_csv: Path):
    """Rows: (parent_section, element_tag, requireFlags)."""
    rows = []
    with open(rules_csv, 'r', encoding='utf-8-sig', newline='') as f:
        r = csv.DictReader(f)
        for row in r:
            rows.append((row.get('parent_section', ''), row.get('element_tag', ''), row.get('requireFlags', '')))
    return rows


def analysis_4_path_granularity(merged_csv: Path, out_dir: Path) -> None:
    """Path granularity: freq for path=. vs single file per (parent_section, element_tag)."""
    rows = _read_merged(merged_csv)
    # (parent_section, element_tag) -> { 'dot': sum, 'single': sum }
    key_dot = defaultdict(int)
    key_single = defaultdict(int)
    for p, t, d, path, freq in rows:
        k = (p, t)
        if path == '.':
            key_dot[k] += freq
        elif path == 'single file':
            key_single[k] += freq

    keys = sorted(set(key_dot.keys()) | set(key_single.keys()))
    out_rows = []
    for k in keys:
        p, t = k
        fd = key_dot[k]
        fs = key_single[k]
        total = fd + fs
        pct_dot = round(fd / total, 4) if total else 0
        gran = 'whole_domain' if pct_dot >= 0.5 else 'single_file'
        out_rows.append({'parent_section': p, 'element_tag': t, 'freq_dot': fd, 'freq_single_file': fs, 'total': total, 'pct_dot': pct_dot, 'granularity': gran})

    out_path = out_dir / 'backup_path_granularity.csv'
    with open(out_path, 'w', newline='', encoding='utf-8-sig') as f:
        w = csv.DictWriter(f, fieldnames=['parent_section', 'element_tag', 'freq_dot', 'freq_single_file', 'total', 'pct_dot', 'granularity'])
        w.writeheader()
        w.writerows(out_rows)
    print(f"[analysis4] wrote path granularity -> {out_path}")

    # Aggregate by parent_section
    sec_dot = defaultdict(int)
    sec_single = defaultdict(int)
    for (p, t), fd in key_dot.items():
        sec_dot[p] += fd
    for (p, t), fs in key_single.items():
        sec_single[p] += fs
    sections = sorted(set(sec_dot.keys()) | set(sec_single.keys()))
    by_sec_rows = []
    total_dot, total_single = 0, 0
    for p in sections:
        fd = sec_dot[p]
        fs = sec_single[p]
        total = fd + fs
        total_dot += fd
        total_single += fs
        pct_dot = round(fd / total, 4) if total else 0
        gran = 'whole_domain' if pct_dot >= 0.5 else 'single_file'
        by_sec_rows.append({'parent_section': p, 'freq_dot': fd, 'freq_single_file': fs, 'total': total, 'pct_dot': pct_dot, 'granularity': gran})

    by_sec_path = out_dir / 'backup_path_granularity_by_section.csv'
    with open(by_sec_path, 'w', newline='', encoding='utf-8-sig') as f:
        w = csv.DictWriter(f, fieldnames=['parent_section', 'freq_dot', 'freq_single_file', 'total', 'pct_dot', 'granularity'])
        w.writeheader()
        w.writerows(by_sec_rows)
    print(f"[analysis4] wrote path granularity by section -> {by_sec_path}")

    tot = total_dot + total_single
    pct = total_dot / tot if tot else 0
    print(f"  Summary: path=. count {total_dot}, single-file count {total_single}, whole-domain share {pct:.1%}")


def analysis_5_high_freq_paths(by_section_csv: Path, out_dir: Path, top_n: int = 30) -> None:
    """High-frequency concrete paths: non-empty path not in . / ./, grouped by (element_tag, domain, path)."""
    rows = _read_by_section(by_section_csv)
    agg = Counter()
    for p, t, d, path, freq in rows:
        path_stripped = (path or '').strip()
        if path_stripped in PATH_ALL_VALUES:
            continue
        agg[(t, d, path)] += freq

    out_rows = [{'element_tag': k[0], 'domain': k[1], 'path': k[2], 'frequency': v} for k, v in sorted(agg.items(), key=lambda x: -x[1])]
    out_path = out_dir / 'backup_high_freq_paths.csv'
    with open(out_path, 'w', newline='', encoding='utf-8-sig') as f:
        w = csv.DictWriter(f, fieldnames=['element_tag', 'domain', 'path', 'frequency'])
        w.writeheader()
        w.writerows(out_rows)
    print(f"[analysis5] wrote high-freq paths -> {out_path}")

    inc = [x for x in out_rows if x['element_tag'] == 'include'][:top_n]
    exc = [x for x in out_rows if x['element_tag'] == 'exclude'][:top_n]
    print(f"  Top {top_n} include path (element_tag, domain, path, frequency):")
    for r in inc:
        print(f"    include | {r['domain']} | {r['path']} | {r['frequency']}")
    print(f"  Top {top_n} exclude path:")
    for r in exc:
        print(f"    exclude | {r['domain']} | {r['path']} | {r['frequency']}")


def analysis_6_require_flags(rules_csv: Path, out_dir: Path) -> None:
    """requireFlags usage: non-empty counts and distributions."""
    rows = _read_rules(rules_csv)
    n_total = len(rows)
    n_with_flags = sum(1 for _, _, rf in rows if (rf or '').strip() != '')
    pct = n_with_flags / n_total if n_total else 0

    by_section = defaultdict(lambda: {'total': 0, 'with_flags': 0})
    by_tag = defaultdict(lambda: {'total': 0, 'with_flags': 0})
    flags_vals = []
    for p, t, rf in rows:
        rf_str = (rf or '').strip()
        has = rf_str != ''
        by_section[p]['total'] += 1
        by_tag[t]['total'] += 1
        if has:
            by_section[p]['with_flags'] += 1
            by_tag[t]['with_flags'] += 1
            for part in rf_str.replace(',', '|').split('|'):
                part = part.strip()
                if part:
                    flags_vals.append(part)
    flags_dist = Counter(flags_vals)

    out_path = out_dir / 'backup_require_flags_usage.csv'
    with open(out_path, 'w', newline='', encoding='utf-8-sig') as f:
        f.write("summary\n")
        f.write(f"total_rules,{n_total}\n")
        f.write(f"with_requireFlags,{n_with_flags}\n")
        f.write(f"pct_with_requireFlags,{pct:.4f}\n")
        f.write("\nby_parent_section\n")
        w = csv.writer(f)
        w.writerow(['parent_section', 'total', 'with_flags', 'pct_with_flags'])
        for p in sorted(by_section.keys()):
            d = by_section[p]
            pct_sec = round(d['with_flags'] / d['total'], 4) if d['total'] else 0
            w.writerow([p, d['total'], d['with_flags'], pct_sec])
        f.write("\nby_element_tag\n")
        w.writerow(['element_tag', 'total', 'with_flags', 'pct_with_flags'])
        for t in sorted(by_tag.keys()):
            d = by_tag[t]
            pct_t = round(d['with_flags'] / d['total'], 4) if d['total'] else 0
            w.writerow([t, d['total'], d['with_flags'], pct_t])
        f.write("\nrequireFlags_value,count\n")
        for val, cnt in flags_dist.most_common():
            f.write(f"{val},{cnt}\n")
    print(f"[analysis6] wrote requireFlags usage -> {out_path}")
    print(f"  Summary: rules {n_total}, with requireFlags {n_with_flags} ({pct:.1%}); values: {dict(flags_dist)}")


def main():
    _root = Path(__file__).resolve().parent.parent
    # I/O under statistic_results/ like analyze_dm4_rules_elements.py
    out_dir = _root / 'statistic_experiment/statistic_results'
    merged_csv = out_dir / 'backup_rules_elements_by_section_merged.csv'
    by_section_csv = out_dir / 'backup_rules_elements_by_section.csv'
    rules_csv = out_dir / 'backup_rules_elements.csv'

    for p in (merged_csv, by_section_csv, rules_csv):
        if not p.exists():
            print(f"ERROR: missing {p}")
            print("  Run first: python statistic_experiment/analyze_backup_rules_elements.py")
            sys.exit(1)

    print("=" * 60)
    print("DM4 rules: path granularity, high-freq paths, requireFlags")
    print("=" * 60)

    analysis_4_path_granularity(merged_csv, out_dir)
    print()
    analysis_5_high_freq_paths(by_section_csv, out_dir)
    print()
    analysis_6_require_flags(rules_csv, out_dir)
    print("=" * 60)


if __name__ == '__main__':
    main()
