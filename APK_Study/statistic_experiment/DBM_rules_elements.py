#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
 backup_rules.xml  data_extraction_rules.xml  XML 

:
    python analyze_dm4_rules_elements.py [results_dir] [output_csv]

:
    - CSVapk_folder_name, source_file, parent_section, element_tag, domain, path, requireFlags, other_attrs
    -  source_file / parent_section / element_tag 
"""

import os
import re
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path
from typing import Dict, List, Any, Tuple

def _local_tag(elem: ET.Element) -> str:
    """"""
    if elem.tag and '}' in elem.tag:
        return elem.tag.split('}', 1)[1]
    return elem.tag or ''

def _attrs_dict(elem: ET.Element) -> Dict[str, str]:
    """"""
    d = {}
    for k, v in (elem.attrib or {}).items():
        key = k.split('}', 1)[1] if '}' in k else k
        d[key] = v
    return d

def is_backup_rules_empty(backup_rules_path: Path) -> bool:
    """ analyze_dm4 backup_rules.xml """
    if not backup_rules_path.exists():
        return False
    try:
        with open(backup_rules_path, 'r', encoding='utf-8') as f:
            content = f.read().strip()
        normalized = re.sub(r'\s+', ' ', content)
        return normalized == '<full-backup-content/>' or normalized == '<full-backup-content></full-backup-content>'
    except Exception:
        return False

def is_data_extraction_rules_empty(data_extraction_rules_path: Path) -> bool:
    """ analyze_dm4 data_extraction_rules.xml """
    if not data_extraction_rules_path.exists():
        return False
    try:
        with open(data_extraction_rules_path, 'r', encoding='utf-8') as f:
            content = f.read().strip()
        normalized = re.sub(r'\s+', ' ', content)
        return (normalized == '<data-extraction-rules> <cloud-backup/> </data-extraction-rules>' or
                normalized == '<data-extraction-rules><cloud-backup/></data-extraction-rules>')
    except Exception:
        return False

def collect_backup_rules(apk_dir: Path, apk_folder_name: str) -> List[Dict[str, Any]]:
    """
     backup_rules.xml XML 
     = full-backup-content include / exclude / domain 
    """
    rules = []
    path = apk_dir / 'backup_rules.xml'
    if not path.exists() or is_backup_rules_empty(path):
        return rules
    try:
        tree = ET.parse(path)
        root = tree.getroot()
        local = _local_tag(root)
        if local != 'full-backup-content':
            return rules
        for child in root:
            tag = _local_tag(child)
            if not tag:
                continue
            attrs = _attrs_dict(child)
            domain = attrs.get('domain', '')
            path_attr = attrs.get('path', '')
            require_flags = attrs.get('requireFlags', '')
            other = {k: v for k, v in attrs.items() if k not in ('domain', 'path', 'requireFlags')}
            other_attrs_str = '|'.join(f'{k}={v}' for k, v in sorted(other.items()))
            rules.append({
                'apk_folder_name': apk_folder_name,
                'source_file': 'backup_rules.xml',
                'parent_section': 'full-backup-content',
                'element_tag': tag,
                'domain': domain,
                'path': path_attr,
                'requireFlags': require_flags,
                'other_attrs': other_attrs_str,
            })
    except ET.ParseError:
        pass
    except Exception:
        pass
    return rules

def collect_data_extraction_rules(apk_dir: Path, apk_folder_name: str) -> List[Dict[str, Any]]:
    """
     data_extraction_rules.xml XML 
     = cloud-backup / device-transfer / key-value-backup  include/exclude/domain 
    """
    rules = []
    path = apk_dir / 'data_extraction_rules.xml'
    if not path.exists() or is_data_extraction_rules_empty(path):
        return rules
    try:
        tree = ET.parse(path)
        root = tree.getroot()
        if _local_tag(root) != 'data-extraction-rules':
            return rules
        for section in root:
            section_tag = _local_tag(section)
            if not section_tag:
                continue
            for child in section:
                tag = _local_tag(child)
                if not tag:
                    continue
                attrs = _attrs_dict(child)
                domain = attrs.get('domain', '')
                path_attr = attrs.get('path', '')
                require_flags = attrs.get('requireFlags', '')
                other = {k: v for k, v in attrs.items() if k not in ('domain', 'path', 'requireFlags')}
                other_attrs_str = '|'.join(f'{k}={v}' for k, v in sorted(other.items()))
                rules.append({
                    'apk_folder_name': apk_folder_name,
                    'source_file': 'data_extraction_rules.xml',
                    'parent_section': section_tag,
                    'element_tag': tag,
                    'domain': domain,
                    'path': path_attr,
                    'requireFlags': require_flags,
                    'other_attrs': other_attrs_str,
                })
    except ET.ParseError:
        pass
    except Exception:
        pass
    return rules

def main():
    _root = Path(__file__).resolve().parent.parent
 #  APK  backup_rules.xml / data_extraction_rules.xml
    data_results_dir = _root / 'results' if len(sys.argv) < 2 else Path(sys.argv[1]).resolve()
 #  analyze_dm4_path_and_flags.py  statistic_results/
    if len(sys.argv) >= 3:
        output_csv = Path(sys.argv[2]).resolve()
        out_dir = output_csv.parent
    else:
        out_dir = _root / 'statistic_experiment/statistic_results'
        output_csv = out_dir / 'backup_rules_elements.csv'
    out_dir.mkdir(parents=True, exist_ok=True)

    if not data_results_dir.exists():
        print(f"Errors: does not exist: {data_results_dir}")
        sys.exit(1)

    apk_dirs = [d for d in data_results_dir.iterdir() if d.is_dir()]
    all_rules: List[Dict[str, Any]] = []
    files_with_rules = {'backup_rules.xml': 0, 'data_extraction_rules.xml': 0}

    for apk_dir in apk_dirs:
        name = apk_dir.name
        br = collect_backup_rules(apk_dir, name)
        if br:
            files_with_rules['backup_rules.xml'] += 1
            all_rules.extend(br)
        der = collect_data_extraction_rules(apk_dir, name)
        if der:
            files_with_rules['data_extraction_rules.xml'] += 1
            all_rules.extend(der)

 #  CSV
    import csv
    if all_rules:
        fieldnames = ['apk_folder_name', 'source_file', 'parent_section', 'element_tag', 'domain', 'path', 'requireFlags', 'other_attrs']
        with open(output_csv, 'w', newline='', encoding='utf-8-sig') as f:
            w = csv.DictWriter(f, fieldnames=fieldnames, extrasaction='ignore')
            w.writeheader()
            w.writerows(all_rules)
        print(f" {len(all_rules)}  -> {output_csv}")

 #  parent_section  section  include/exclude  (domain, path)
        summary_counter: Counter = Counter()
        for r in all_rules:
            key = (r['parent_section'], r['element_tag'], r['domain'] or '', r['path'] or '')
            summary_counter[key] += 1
        summary_csv = output_csv.parent / (output_csv.stem + '_by_section.csv')
        summary_rows = [
            {'parent_section': p, 'element_tag': t, 'domain': d, 'path': path, 'frequency': c}
            for (p, t, d, path), c in sorted(summary_counter.items(), key=lambda x: (x[0][0], x[0][1], -x[1], x[0][2], x[0][3]))
        ]
        with open(summary_csv, 'w', newline='', encoding='utf-8-sig') as f:
            w = csv.DictWriter(f, fieldnames=['parent_section', 'element_tag', 'domain', 'path', 'frequency'])
            w.writeheader()
            w.writerows(summary_rows)
        print(f" parent_section -> {summary_csv}")

 # path ".""./" “ domain” path="."“” path="single file"
        PATH_ALL_VALUES = ("", ".", "./")

        def path_is_all(p: str) -> bool:
            return (p or "").strip() in PATH_ALL_VALUES

        merged_counter: Counter = Counter()
        for (p, t, d, path), c in summary_counter.items():
            key_path = "." if path_is_all(path) else "single file"
            merged_counter[(p, t, d, key_path)] += c

 # domain "."*rootdevice_root  "." parent_section, element_tag, path  "."
        def domain_is_all(d: str) -> bool:
            return (d or "").strip().lower() in ("", ".", "*", "root", "device_root")

        final_counter: Counter = Counter()
        for (p, t, d, path), c in merged_counter.items():
            d_key = "." if domain_is_all(d) else d
            final_counter[(p, t, d_key, path)] += c

 # shared_prefssharedprefdevice_sharedpref  sharedpref parent_section, element_tag, path 
        SHAREDPREF_DOMAINS = ("shared_prefs", "sharedpref", "device_sharedpref")
 # device_databasedatabasedatabases  database
        DATABASE_DOMAINS = ("database", "device_database", "databases")
 # device_filefilefiles  file
        FILE_DOMAINS = ("file", "device_file", "files")

        def domain_normalize(d: str) -> str:
            d = (d or "").strip()
            d_lower = d.lower()
            if d_lower in (x.lower() for x in SHAREDPREF_DOMAINS):
                return "sharedpref"
            if d_lower in (x.lower() for x in DATABASE_DOMAINS):
                return "database"
            if d_lower in (x.lower() for x in FILE_DOMAINS):
                return "file"
            return d

        out_counter: Counter = Counter()
        for (p, t, d, path), c in final_counter.items():
            d_key = domain_normalize(d)
            out_counter[(p, t, d_key, path)] += c

        merged_csv = output_csv.parent / (output_csv.stem + '_by_section_merged.csv')
        def merged_sort_key(item):
            (p, t, d, path), c = item
            path_order = 0 if path == "." else 1 # "." "single file" 
            return (p, t, d, path_order, -c)

        merged_rows = [
            {'parent_section': p, 'element_tag': t, 'domain': d, 'path': path, 'frequency': c}
            for (p, t, d, path), c in sorted(out_counter.items(), key=merged_sort_key)
        ]
        with open(merged_csv, 'w', newline='', encoding='utf-8-sig') as f:
            w = csv.DictWriter(f, fieldnames=['parent_section', 'element_tag', 'domain', 'path', 'frequency'])
            w.writeheader()
            w.writerows(merged_rows)
        print(f"path /././ → . → single filedomain /./*/root/device_root → .shared_prefs/sharedpref/device_sharedpref → sharedprefdatabase/device_database/databases → databasefile/device_file/files → file-> {merged_csv}")

 #  path (parent_section, element_tag, domain) 
        by_domain_counter: Counter = Counter()
        for (p, t, d, path), c in out_counter.items():
            by_domain_counter[(p, t, d)] += c
        by_domain_csv = output_csv.parent / (output_csv.stem + '_by_section_merged_by_domain.csv')
        by_domain_rows = [
            {'parent_section': p, 'element_tag': t, 'domain': d, 'frequency': c}
            for (p, t, d), c in sorted(by_domain_counter.items(), key=lambda x: (x[0][0], x[0][1], -x[1], x[0][2]))
        ]
        with open(by_domain_csv, 'w', newline='', encoding='utf-8-sig') as f:
            w = csv.DictWriter(f, fieldnames=['parent_section', 'element_tag', 'domain', 'frequency'])
            w.writeheader()
            w.writerows(by_domain_rows)
        print(f" domain  path-> {by_domain_csv}")
    else:
        print(" CSV")

 #  XML 
    key_count: Counter = Counter()
    for r in all_rules:
        key_count[(r['source_file'], r['parent_section'], r['element_tag'])] += 1

    print()
    print("=" * 80)
    print(" source_file / parent_section / element_tag  XML ")
    print("=" * 80)
    print(f" backup_rules.xml : {files_with_rules['backup_rules.xml']}")
    print(f" data_extraction_rules.xml : {files_with_rules['data_extraction_rules.xml']}")
    print(f": {len(all_rules)}")
    print()
    for (src, parent, tag), count in sorted(key_count.items(), key=lambda x: (-x[1], x[0], x[1])):
        print(f"  {src} | {parent} | {tag}: {count}")
    print("=" * 80)

if __name__ == '__main__':
    main()
