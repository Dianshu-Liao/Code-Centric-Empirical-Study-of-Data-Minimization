#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Find third-party APIs (under results) that may send data to external servers.

Usage:
    python analyze_dm3.py <results_dir> [output_csv_path]

Args:
    results_dir: Path to the results directory
    output_csv_path: Optional CSV path (default: results_dir/dm3_analysis_results.csv)

Uses obtain_all_third_party_APIs where applicable.
"""

import os
import sys
import pandas as pd
from pathlib import Path
from typing import Dict, List, Any
import traceback
import tqdm

sys.path.insert(0, str(Path(__file__).parent.parent))

from Data_Transmission import retrieve_third_party_APIs
from filter_transmission_APIs import is_API_send_data_to_server
from utils import Utils


def has_parameters(api_signature: str) -> bool:
    """
    True if the method has at least one parameter (non-empty between parentheses).
    Format is typically ...methodName(ParamTypes)ReturnType; empty params is ()ReturnType.
    """
    idx = api_signature.find('(')
    if idx == -1:
        return False
    idx2 = api_signature.find(')', idx)
    if idx2 == -1:
        return False
    param_part = api_signature[idx + 1 : idx2].strip()
    return len(param_part) > 0


def read_package_name(package_name_txt_path: str) -> str:
    """
    Read package name from package_name.txt.

    Args:
        package_name_txt_path: Path to package_name.txt

    Returns:
        Package name, or empty string if missing or read fails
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


def get_call_graph_size(call_graph_path: str) -> int:
    """
    Row count of call_graph.csv (excluding header logic is implicit in len(df)).

    Args:
        call_graph_path: Path to call_graph.csv

    Returns:
        Number of rows, or 0 if missing or unreadable
    """
    try:
        if os.path.exists(call_graph_path):
            df = pd.read_csv(call_graph_path, low_memory=False)
            return len(df)
        return 0
    except Exception as e:
        print(f"Warning: failed to read call_graph.csv ({call_graph_path}): {e}")
        return 0


def analyze_single_apk(apk_dir: Path) -> Dict[str, Any]:
    """
    DM3-style analysis for one APK: third-party APIs only.

    Args:
        apk_dir: APK result directory

    Returns:
        dict of analysis fields
    """
    apk_folder_name = apk_dir.name

    result = {
        'apk_folder_name': apk_folder_name,
        'package_name': '',
        'call_graph_size': 0,
        'total_apis_count': 0,
        'third_party_apis_count': 0,
        'third_party_apis_ratio': 0.0,
        'third_party_apis': '',
        'analysis_status': '',
        'error_message': ''
    }

    call_graph_path = apk_dir / 'call_graph.csv'
    if not call_graph_path.exists():
        result['analysis_status'] = 'skipped_no_call_graph'
        result['error_message'] = 'call_graph.csv does not exist'
        return result

    package_name_txt_path = apk_dir / 'package_name.txt'
    if not package_name_txt_path.exists():
        result['analysis_status'] = 'skipped_no_package_name'
        result['error_message'] = 'package_name.txt does not exist'
        return result

    package_name = read_package_name(str(package_name_txt_path))
    if not package_name:
        result['analysis_status'] = 'error'
        result['error_message'] = 'package_name.txt empty or unreadable'
        return result

    result['package_name'] = package_name

    call_graph_size = get_call_graph_size(str(call_graph_path))
    result['call_graph_size'] = call_graph_size

    try:
        call_graph = pd.read_csv(call_graph_path, low_memory=False)

        total_apis = call_graph['tgtSignature'].nunique()
        result['total_apis_count'] = total_apis

        third_party_apis_df = retrieve_third_party_APIs(call_graph, package_name)
        third_party_apis = third_party_apis_df['tgtSignature'].unique().tolist()

        third_party_apis_count = len(third_party_apis)
        result['third_party_apis_count'] = third_party_apis_count

        if total_apis > 0:
            result['third_party_apis_ratio'] = third_party_apis_count / total_apis
        else:
            result['third_party_apis_ratio'] = 0.0

        result['third_party_apis'] = '|||'.join(sorted(third_party_apis))
        result['analysis_status'] = 'success'
        result['error_message'] = ''

    except Exception as e:
        result['analysis_status'] = 'error'
        result['error_message'] = f'Analysis error: {str(e)}'
        print(f"Error: analyzing {apk_folder_name} raised exception:")
        traceback.print_exc()

    return result

def obtain_all_third_party_APIs(output_csv_path, saved_txt):
    """
    Collect third-party APIs from CSV, split on |||, filter, dedupe, write sorted list.

    Args:
        output_csv_path: Path to input CSV
        saved_txt: Path to output text file
    """
    df = pd.read_csv(output_csv_path)

    all_apis = set()

    for third_party_apis_str in tqdm.tqdm(df['third_party_apis']):
        if pd.isna(third_party_apis_str) or third_party_apis_str.strip() == '':
            continue

        apis = [api.strip() for api in str(third_party_apis_str).split('|||')]

        for api in apis:
            if api and has_parameters(api):
                if is_API_send_data_to_server(api):
                    all_apis.add(api)

    sorted_apis = sorted(all_apis)

    with open(saved_txt, 'w', encoding='utf-8') as f:
        for api in sorted_apis:
            f.write(api + '\n')

    print(f"Saved all third-party APIs to {saved_txt} ({len(sorted_apis)} unique)")


def filter_source_to_sink_flows(source_to_sink_flows_path, column_name, list_of_apis):
    """Keep flows whose column_name (source_api or sink_api) is in list_of_apis."""
    source_to_sink_flows = pd.read_csv(source_to_sink_flows_path)
    source_to_sink_flows = source_to_sink_flows[source_to_sink_flows[column_name].isin(list_of_apis)]
    return source_to_sink_flows


def main():

    _root = Path(__file__).resolve().parent.parent
    results_dir = _root / 'results'
    output_dir = _root / 'statistic_experiment' / 'statistic_results'
    output_dir.mkdir(parents=True, exist_ok=True)
    output_csv_path = output_dir / 'dm3_analysis_results.csv'
    saved_txt = output_dir / 'dm3_all_third_party_APIs.txt'
    apk_dirs = [d for d in results_dir.iterdir() if d.is_dir()]
    all_source_to_sink_flows = []
    for apk_dir in tqdm.tqdm(apk_dirs):
        third_party_apis_path = apk_dir / 'third_party_APIs_for_send_to_server.txt'
        if not third_party_apis_path.exists():
            continue
        all_third_party_apis = []
        f = open(third_party_apis_path, 'r')
        all_third_party_apis = [line.strip() for line in f.readlines()]
        f.close()
        if len(all_third_party_apis) == 0:
            continue

        flowdroid_format_apis = [Utils.convert_signature_to_flowdroid_format(api) for api in all_third_party_apis]
        source_to_sink_flows_path = apk_dir / 'flowdroid_flows.csv'
        if not source_to_sink_flows_path.exists():
            print(f"warning: {source_to_sink_flows_path} does not exist")
            continue

        source_to_sink_flows = filter_source_to_sink_flows(source_to_sink_flows_path, 'sink_api', flowdroid_format_apis)
        source_to_sink_flows.insert(0, 'apk_folder_name', apk_dir.name)
        source_to_sink_flows = source_to_sink_flows.drop_duplicates(subset=['source_api', 'sink_api'])
        all_source_to_sink_flows.append(source_to_sink_flows)

    all_source_to_sink_flows = pd.concat(all_source_to_sink_flows)
    all_source_to_sink_flows = all_source_to_sink_flows.drop_duplicates()
    all_source_to_sink_flows.to_csv(output_dir / 'data_transmission_source_to_sink_flows.csv', index=False, encoding='utf-8-sig')

if __name__ == '__main__':

    main()
