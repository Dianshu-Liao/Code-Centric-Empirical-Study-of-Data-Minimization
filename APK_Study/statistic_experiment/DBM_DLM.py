#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Batch-analyze DM4 data-storage compliance (backup rules only) for all APKs under results.

Usage:
    python analyze_dm4.py <results_dir> [output_csv_path]

Args:
    results_dir: Path to the results directory
    output_csv_path: Optional output CSV path (default: results_dir/dm4_analysis_results.csv)
"""

import os
import sys
import pandas as pd
from pathlib import Path
from typing import Dict, List, Any
import traceback
import tqdm
# Add parent directory to path for imports
sys.path.insert(0, str(Path(__file__).parent.parent))
from utils import Utils
import re

def analyze_backup_rules(backup_rules_path, data_extraction_rules_path, AndroidManifest_path):
    '''
    Checking rules: Check AndroidManifest.xml:
    If `allowBackup="false"`: Complies
    If `allowBackup="true"`:
    Check if `backup_rules.xml` and `data_extraction_rules.xml` exist
    If files do not exist: not comply
    If files exist:
    - Check if data domains containing PII are explicitly excluded (e.g., authentication information in `sharedpref`, sensitive data in `database`)
    - If explicitly excluded: Complies
    - If not explicitly excluded: Does not comply

    Args:
        backup_rules_path: str - Path to backup_rules.xml (or None if missing)
        data_extraction_rules_path: str - Path to data_extraction_rules.xml (or None if missing)
        AndroidManifest_path: str - Path to AndroidManifest.xml

    Returns:
        dict with keys:
            - 'status': 'Complies' or 'Does not comply'
            - 'reason': str - explanation
            - 'allowBackup': 'false', 'true', or 'not_set' (unset; defaults to true on newer Android)
            - 'backup_rules_exists': bool
            - 'data_extraction_rules_exists': bool
            - 'backup_rules_empty': bool
            - 'data_extraction_rules_empty': bool
    '''
    result = {
        'status': 'Does not comply',
        'reason': '',
        'allowBackup': 'not_set',
        'backup_rules_exists': False,
        'data_extraction_rules_exists': False,
        'backup_rules_empty': False,
        'data_extraction_rules_empty': False
    }

    # Read AndroidManifest.xml
    with open(AndroidManifest_path, 'r', encoding='utf-8') as f:
        AndroidManifest = f.read()

    # Check allowBackup
    if 'allowBackup="false"' in AndroidManifest or 'android:allowBackup="false"' in AndroidManifest:
        result['status'] = 'Complies'
        result['reason'] = 'allowBackup is set to false, backup is disabled'
        result['allowBackup'] = 'false'
        return result

    elif 'allowBackup="true"' in AndroidManifest or 'android:allowBackup="true"' in AndroidManifest:
        result['allowBackup'] = 'true'
        # Check rule files exist
        backup_exists = backup_rules_path and os.path.exists(backup_rules_path)
        data_extraction_exists = data_extraction_rules_path and os.path.exists(data_extraction_rules_path)

        result['backup_rules_exists'] = backup_exists
        result['data_extraction_rules_exists'] = data_extraction_exists

        # Missing backup_rules.xml
        if not backup_exists:
            result['reason'] = 'allowBackup is true, but backup_rules.xml does not exist'
            return result

        # Missing data_extraction_rules.xml
        if not data_extraction_exists:
            result['reason'] = 'allowBackup is true, but data_extraction_rules.xml does not exist'
            return result

        # Both files exist; inspect content
        # Read backup_rules.xml
        with open(backup_rules_path, 'r', encoding='utf-8') as f:
            backup_rules_content = f.read().strip()

        # Empty backup_rules (only <full-backup-content/>)
        normalized_backup = re.sub(r'\s+', ' ', backup_rules_content)
        if normalized_backup == '<full-backup-content/>' or normalized_backup == '<full-backup-content></full-backup-content>':
            result['backup_rules_empty'] = True
            result['reason'] = 'allowBackup is true, backup_rules.xml exists but is empty (only <full-backup-content/>)'
            return result

        # Read data_extraction_rules.xml
        with open(data_extraction_rules_path, 'r', encoding='utf-8') as f:
            data_extraction_rules_content = f.read().strip()

        # data_extraction_rules only has empty cloud-backup
        normalized_data_extraction = re.sub(r'\s+', ' ', data_extraction_rules_content)
        if normalized_data_extraction == '<data-extraction-rules> <cloud-backup/> </data-extraction-rules>' or \
                normalized_data_extraction == '<data-extraction-rules><cloud-backup/></data-extraction-rules>':
            result['data_extraction_rules_empty'] = True
            result[
                'reason'] = 'allowBackup is true, data_extraction_rules.xml exists but only contains empty <cloud-backup/>'
            return result

        # Non-empty configurations in both files
        result['status'] = 'Complies'
        result[
            'reason'] = 'allowBackup is true, and both backup_rules.xml and data_extraction_rules.xml exist with non-empty configurations'
        return result

    else:
        # allowBackup not set explicitly (defaults to true on Android 12+)
        result['allowBackup'] = 'not_set'
        result['reason'] = 'allowBackup is not explicitly set (defaults to true), '

        # Check rule files
        backup_exists = backup_rules_path and os.path.exists(backup_rules_path)
        data_extraction_exists = data_extraction_rules_path and os.path.exists(data_extraction_rules_path)

        result['backup_rules_exists'] = backup_exists
        result['data_extraction_rules_exists'] = data_extraction_exists

        if not backup_exists:
            result['reason'] += 'backup_rules.xml does not exist'
            return result

        if not data_extraction_exists:
            result['reason'] += 'data_extraction_rules.xml does not exist'
            return result

        # Both exist; check emptiness
        with open(backup_rules_path, 'r', encoding='utf-8') as f:
            backup_rules_content = f.read().strip()

        normalized_backup = re.sub(r'\s+', ' ', backup_rules_content)
        if normalized_backup == '<full-backup-content/>' or normalized_backup == '<full-backup-content></full-backup-content>':
            result['backup_rules_empty'] = True
            result['reason'] += 'backup_rules.xml exists but is empty'
            return result

        with open(data_extraction_rules_path, 'r', encoding='utf-8') as f:
            data_extraction_rules_content = f.read().strip()

        normalized_data_extraction = re.sub(r'\s+', ' ', data_extraction_rules_content)
        if normalized_data_extraction == '<data-extraction-rules> <cloud-backup/> </data-extraction-rules>' or \
                normalized_data_extraction == '<data-extraction-rules><cloud-backup/></data-extraction-rules>':
            result['data_extraction_rules_empty'] = True
            result['reason'] += 'data_extraction_rules.xml exists but only contains empty <cloud-backup/>'
            return result

        result['status'] = 'Complies'
        result[
            'reason'] = 'allowBackup is not set (defaults to true), but both backup_rules.xml and data_extraction_rules.xml exist with non-empty configurations'
        return result




def analyze_DM4_data_storage_backup_rules(apk_info_dir):
    """
    Analyze DM4 backup-rule compliance.

    Returns:
        dict - backup data minimization compliance analysis result
    """
    backup_rules_path = os.path.join(apk_info_dir, 'backup_rules.xml')
    data_extraction_rules_path = os.path.join(apk_info_dir, 'data_extraction_rules.xml')
    AndroidManifest_path = os.path.join(apk_info_dir, 'AndroidManifest.xml')
    compliance_backup_minimization = analyze_backup_rules(backup_rules_path, data_extraction_rules_path, AndroidManifest_path)
    
    # Verbose analysis output
    print('\n=== Backup Data Minimization Compliance Analysis ===')
    print(f"Status: {compliance_backup_minimization['status']}")
    print(f"Reason: {compliance_backup_minimization['reason']}")
    print(f"allowBackup setting: {compliance_backup_minimization['allowBackup']}")
    print(f"backup_rules.xml exists: {compliance_backup_minimization['backup_rules_exists']}")
    print(f"data_extraction_rules.xml exists: {compliance_backup_minimization['data_extraction_rules_exists']}")
    if compliance_backup_minimization['backup_rules_exists']:
        print(f"backup_rules.xml is empty: {compliance_backup_minimization['backup_rules_empty']}")
    if compliance_backup_minimization['data_extraction_rules_exists']:
        print(f"data_extraction_rules.xml is empty: {compliance_backup_minimization['data_extraction_rules_empty']}")
    print('=' * 50)
    
    return compliance_backup_minimization

def read_package_name(package_name_txt_path: str) -> str:
    """
    Read package name from package_name.txt
    
    Args:
        package_name_txt_path: str - Path to package_name.txt

    Returns:
        str - Package name, or empty string if missing or read fails
    """
    try:
        if os.path.exists(package_name_txt_path):
            with open(package_name_txt_path, 'r', encoding='utf-8') as f:
                package_name = f.read().strip()
                return package_name
        return ""
    except Exception as e:
        print(f"Warning: failed to read package_name.txt ({package_name_txt_path}): {e}")
        return ""


def is_backup_rules_empty(backup_rules_path: Path) -> bool:
    """
    Whether backup_rules.xml is an empty configuration.

    Args:
        backup_rules_path: Path to backup_rules.xml

    Returns:
        bool - True if empty config
    """
    if not backup_rules_path.exists():
        return False
    
    try:
        import re
        with open(backup_rules_path, 'r', encoding='utf-8') as f:
            content = f.read().strip()
        normalized = re.sub(r'\s+', ' ', content)
        return normalized == '<full-backup-content/>' or normalized == '<full-backup-content></full-backup-content>'
    except Exception:
        return False


def is_data_extraction_rules_empty(data_extraction_rules_path: Path) -> bool:
    """
    Whether data_extraction_rules.xml is an empty configuration.

    Args:
        data_extraction_rules_path: Path to data_extraction_rules.xml

    Returns:
        bool - True if empty config
    """
    if not data_extraction_rules_path.exists():
        return False
    
    try:
        import re
        with open(data_extraction_rules_path, 'r', encoding='utf-8') as f:
            content = f.read().strip()
        normalized = re.sub(r'\s+', ' ', content)
        return (normalized == '<data-extraction-rules> <cloud-backup/> </data-extraction-rules>' or
                normalized == '<data-extraction-rules><cloud-backup/></data-extraction-rules>')
    except Exception:
        return False


def determine_backup_scenario(backup_compliance: Dict[str, Any], apk_dir: Path) -> int:
    """
    Map backup-rule analysis to scenario id 1-10.

    Args:
        backup_compliance: dict returned by analyze_DM4_data_storage_backup_rules
        apk_dir: Path to APK result directory

    Returns:
        int - scenario id 1-10, or 0 if unknown
    """
    allowBackup = backup_compliance.get('allowBackup', '')
    
    # Scenario1: allowBackup="false"
    if allowBackup == 'false':
        return 1
    
    # Scenarios 2-10: allowBackup true or not_set
    if allowBackup in ['true', 'not_set']:
        # Re-check files on disk (analysis may have returned early)
        backup_rules_path = apk_dir / 'backup_rules.xml'
        data_extraction_rules_path = apk_dir / 'data_extraction_rules.xml'
        
        backup_rules_exists = backup_rules_path.exists()
        data_extraction_rules_exists = data_extraction_rules_path.exists()
        
        # backup_rules.xml missing
        if not backup_rules_exists:
            if not data_extraction_rules_exists:
                return 2  # both rule files missing
            else:
                if is_data_extraction_rules_empty(data_extraction_rules_path):
                    return 3  # backup_rules missing; data_extraction empty
                else:
                    return 4  # backup_rules missing; data_extraction non-empty
        
        backup_rules_empty = is_backup_rules_empty(backup_rules_path)
        if backup_rules_empty:
            if not data_extraction_rules_exists:
                return 5  # backup_rules empty; data_extraction missing
            else:
                if is_data_extraction_rules_empty(data_extraction_rules_path):
                    return 6  # both empty
                else:
                    return 7  # backup_rules empty; data_extraction non-empty
        
        # backup_rules non-empty
        if not data_extraction_rules_exists:
            return 8  # backup_rules non-empty; data_extraction missing
        else:
            if is_data_extraction_rules_empty(data_extraction_rules_path):
                return 9  # backup_rules non-empty; data_extraction empty
            else:
                return 10  # both non-empty
    
    return 0  # unknown


def analyze_single_apk(apk_dir: Path) -> Dict[str, Any]:
    """
    Analyze DM4 backup storage compliance for one APK (backup rules only).

    Args:
        apk_dir: Path to APK result directory

    Returns:
        dict - analysis fields
    """
    apk_folder_name = apk_dir.name
    
    # Initialize result dict
    result = {
        'apk_folder_name': apk_folder_name,
        'package_name': '',
        'backup_status': '',
        'backup_reason': '',
        'allowBackup': '',
        'backup_rules_exists': False,
        'data_extraction_rules_exists': False,
        'backup_rules_empty': False,
        'data_extraction_rules_empty': False,
        'backup_scenario': 0,  # scenario id 1-10
        'analysis_status': '',
        'error_message': ''
    }
    
    # Require AndroidManifest.xml
    android_manifest_path = apk_dir / 'AndroidManifest.xml'
    if not android_manifest_path.exists():
        result['analysis_status'] = 'skipped_no_manifest'
        result['error_message'] = 'AndroidManifest.xml does not exist'
        return result
    
    # Optional package_name.txt for labeling
    package_name_txt_path = apk_dir / 'package_name.txt'
    package_name = read_package_name(str(package_name_txt_path))
    result['package_name'] = package_name
    
    # Run DM4 backup rule analysis
    try:
        backup_compliance = analyze_DM4_data_storage_backup_rules(str(apk_dir))
        
        # Fill result
        result['backup_status'] = backup_compliance.get('status', '')
        result['backup_reason'] = backup_compliance.get('reason', '')
        result['allowBackup'] = backup_compliance.get('allowBackup', '')
        result['backup_rules_exists'] = backup_compliance.get('backup_rules_exists', False)
        result['data_extraction_rules_exists'] = backup_compliance.get('data_extraction_rules_exists', False)
        result['backup_rules_empty'] = backup_compliance.get('backup_rules_empty', False)
        result['data_extraction_rules_empty'] = backup_compliance.get('data_extraction_rules_empty', False)
        
        # Scenario id 1-10
        result['backup_scenario'] = determine_backup_scenario(backup_compliance, apk_dir)
        
        result['analysis_status'] = 'success'
        result['error_message'] = ''
        
    except Exception as e:
        # Analysis exception
        result['analysis_status'] = 'error'
        result['error_message'] = f'Analysis error: {str(e)}'
        # Debug: print stack trace
        print(f"Error: analyzing {apk_folder_name} raised exception:")
        traceback.print_exc()
    
    return result

def analyze_all_apks_by_backup_scenario(results_dir: Path, output_csv_path: Path):

    if not results_dir.exists():
        print(f"Error: results directory does not exist: {results_dir}")
        sys.exit(1)
    
    print(f"Analyzing results directory: {results_dir}")
    print(f"Output CSV: {output_csv_path}")
    print("=" * 80)
    
    # List subfolders
    apk_dirs = [d for d in results_dir.iterdir() if d.is_dir()]
    total_apks = len(apk_dirs)
    
    if total_apks == 0:
        print("Warning: no subfolders under results")
        sys.exit(0)
    
    print(f"Found {total_apks} subfolders")
    print()
    
    # Analyze each APK
    all_results = []
    success_count = 0
    skipped_no_manifest_count = 0
    error_count = 0
    
    scenario_counts = {i: 0 for i in range(1, 11)}  # scenarios 1-10
    
    for idx, apk_dir in enumerate(apk_dirs, 1):
        print(f"[{idx}/{total_apks}] Analyzing: {apk_dir.name}")
        if not (apk_dir / 'call_graph.csv').exists():
            print(f"  (skip: missing call_graph.csv)")
            continue
        # Skip dirs without manifest: not analyzed, not in CSV, only increment skip count
        if not (apk_dir / 'AndroidManifest.xml').exists():
            skipped_no_manifest_count += 1
            print(f"  (skip: no AndroidManifest.xml)")
            continue

        result = analyze_single_apk(apk_dir)
        all_results.append(result)
        
        # Tally
        status = result['analysis_status']
        if status == 'success':
            success_count += 1
            backup_status = result['backup_status']
            scenario = result.get('backup_scenario', 0)
            if scenario > 0:
                scenario_counts[scenario] = scenario_counts.get(scenario, 0) + 1
            print(f"  OK (backup status: {backup_status}, scenario: {scenario})")
        elif status == 'skipped_no_manifest':
            skipped_no_manifest_count += 1
            print(f"  (skip: no AndroidManifest.xml)")
        elif status == 'error':
            error_count += 1
            print(f"  Error: {result['error_message']}")
    
    # Save CSV
    df = pd.DataFrame(all_results)
    df.to_csv(output_csv_path, index=False, encoding='utf-8-sig')
    
    # Summary
    print()
    print("=" * 80)
    print("Analysis finished.")
    print("=" * 80)
    print(f"Total APKs: {total_apks}")
    print(f"  Succeeded: {success_count}")
    print(f"  Skipped (no AndroidManifest.xml): {skipped_no_manifest_count}")
    print(f"  Errors: {error_count}")
    
    if success_count > 0:
        print()
        print("=" * 80)
        print("Backup rule scenario counts (successful analyses only)")
        print("=" * 80)
        
        scenario_descriptions = {
            1: "allowBackup=\"false\"",
            2: "allowBackup true/not_set: both backup_rules.xml and data_extraction_rules.xml missing",
            3: "allowBackup true/not_set: backup_rules.xml missing; data_extraction_rules.xml present but empty",
            4: "allowBackup true/not_set: backup_rules.xml missing; data_extraction_rules.xml present and non-empty",
            5: "allowBackup true/not_set: backup_rules.xml empty; data_extraction_rules.xml missing",
            6: "allowBackup true/not_set: both files present but empty",
            7: "allowBackup true/not_set: backup_rules.xml empty; data_extraction_rules.xml non-empty",
            8: "allowBackup true/not_set: backup_rules.xml non-empty; data_extraction_rules.xml missing",
            9: "allowBackup true/not_set: backup_rules.xml non-empty; data_extraction_rules.xml empty",
            10: "allowBackup true/not_set: both files present and non-empty",
        }
        
        for scenario_num in range(1, 11):
            count = scenario_counts.get(scenario_num, 0)
            percentage = (count / success_count * 100) if success_count > 0 else 0
            print(f"Scenario{scenario_num}: {count:4d} ({percentage:5.2f}%) - {scenario_descriptions[scenario_num]}")
    
    print(f"\nResults saved to: {output_csv_path}")


    # Re-load CSV and recount scenarios 1-10
    df = pd.read_csv(output_csv_path)
    success_count = (df['analysis_status'] == 'success').sum()  # successful APK rows
    scenario_counts = {i: 0 for i in range(1, 11)}  # counts for scenarios 1-10
    for index, row in df.iterrows():
        print(f"[{index+1}/{len(df)}] Analyzing: {row['apk_folder_name']}")
        print(f"  Backup status: {row['backup_status']}")
        print(f"  Backup reason: {row['backup_reason']}")
        print(f"  allowBackup: {row['allowBackup']}")
        print(f"  backup_rules exists: {row['backup_rules_exists']}")
        print(f"  data_extraction_rules exists: {row['data_extraction_rules_exists']}")
        print(f"  backup_rules empty: {row['backup_rules_empty']}")
        print(f"  data_extraction_rules empty: {row['data_extraction_rules_empty']}")
        print(f"  Backup scenario: {row['backup_scenario']}")
        print("=" * 80)
        # Count scenarios only for successful rows (same rule as first pass)
        if row['analysis_status'] == 'success':
            s = row['backup_scenario']
            if pd.notna(s) and s in scenario_counts:
                scenario_counts[s] += 1
    print(scenario_counts)
    print(f"\nResults saved to: {output_csv_path}")
    print("=" * 80)
    print("Analysis finished.")
    print("=" * 80)

    if success_count > 0:
        print()
        print("=" * 80)
        print("Backup rule scenario counts (successful analyses only)")
        print("=" * 80)
        
        scenario_descriptions = {
            1: "allowBackup=\"false\"",
            2: "allowBackup true/not_set: both backup_rules.xml and data_extraction_rules.xml missing",
            3: "allowBackup true/not_set: backup_rules.xml missing; data_extraction_rules.xml present but empty",
            4: "allowBackup true/not_set: backup_rules.xml missing; data_extraction_rules.xml present and non-empty",
            5: "allowBackup true/not_set: backup_rules.xml empty; data_extraction_rules.xml missing",
            6: "allowBackup true/not_set: both files present but empty",
            7: "allowBackup true/not_set: backup_rules.xml empty; data_extraction_rules.xml non-empty",
            8: "allowBackup true/not_set: backup_rules.xml non-empty; data_extraction_rules.xml missing",
            9: "allowBackup true/not_set: backup_rules.xml non-empty; data_extraction_rules.xml empty",
            10: "allowBackup true/not_set: both files present and non-empty",
        }
        
        for scenario_num in range(1, 11):
            count = scenario_counts.get(scenario_num, 0)
            percentage = (count / success_count * 100) if success_count > 0 else 0
            print(f"Scenario{scenario_num}: {count:4d} ({percentage:5.2f}%) - {scenario_descriptions[scenario_num]}")
        print("=" * 80)
        print("Analysis finished.")
        print("=" * 80)

    print("=" * 80)
    print("Analysis finished. All done.")

# Filter source_to_sink_flows: keep rows whose column_name is in list_of_apis (column_name is 'source_api' or 'sink_api').
def filter_source_to_sink_flows(source_to_sink_flows_path, column_name, list_of_apis):
    source_to_sink_flows = pd.read_csv(source_to_sink_flows_path)
    source_to_sink_flows = source_to_sink_flows[source_to_sink_flows[column_name].isin(list_of_apis)]
    return source_to_sink_flows


def analyze_logAPIs_in_all_apks(results_dir: Path, output_csv_path: Path):
    apk_dirs = [d for d in results_dir.iterdir() if d.is_dir()]
    all_source_to_sink_flows = []
    for apk_dir in tqdm.tqdm(apk_dirs):
        log_apis_path = apk_dir / 'log_apis.txt'
        if not log_apis_path.exists():
            continue
        with open(log_apis_path, 'r') as f:
            log_apis = f.readlines()
        log_apis = [line.strip() for line in log_apis]
        if len(log_apis) == 0:
            continue

        flowdroid_format_apis = [Utils.convert_signature_to_flowdroid_format(api) for api in log_apis]
        source_to_sink_flows_path = apk_dir / 'flowdroid_flows.csv'
        if not source_to_sink_flows_path.exists():
            continue
        # filter source to sink flows based on only sink_api is in flowdroid_format_apis
        source_to_sink_flows = filter_source_to_sink_flows(source_to_sink_flows_path, 'sink_api', flowdroid_format_apis)
        source_to_sink_flows.insert(0, 'apk_folder_name', apk_dir.name)
        source_to_sink_flows = source_to_sink_flows.drop_duplicates(subset=['source_api', 'sink_api'])
        all_source_to_sink_flows.append(source_to_sink_flows)
    
    all_source_to_sink_flows = pd.concat(all_source_to_sink_flows)
    all_source_to_sink_flows = all_source_to_sink_flows.drop_duplicates()
    all_source_to_sink_flows.to_csv(output_csv_path, index=False, encoding='utf-8-sig')

def main():
    _root = Path(__file__).resolve().parent.parent
    results_dir = _root / 'results'
    output_dir = _root / 'statistic_experiment' / 'statistic_results'
    output_dir.mkdir(parents=True, exist_ok=True)
    output_csv_logAPIs_path = output_dir / 'analysis_logAPIs_results.csv'
    analyze_all_apks_by_backup_scenario(results_dir, output_dir / 'analysis_backup_explicitly_configuration.csv')
    analyze_logAPIs_in_all_apks(results_dir, output_csv_logAPIs_path)

if __name__ == '__main__':
    main()
