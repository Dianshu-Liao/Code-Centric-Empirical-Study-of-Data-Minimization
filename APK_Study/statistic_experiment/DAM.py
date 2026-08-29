#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Batch-analyze data_acquisition (DM2) for APKs under results/

Usage:
    python analyze_data_acquisition.py

    Defaults: <repo>/results in, <repo>/statistic_experiment/statistic_results (paths relative to repo root).
"""

import os
import sys
import pandas as pd
from pathlib import Path
from typing import Dict, List, Any
import tqdm
import traceback

# Parent dir on path for imports
sys.path.insert(0, str(Path(__file__).parent.parent))

from Data_Acquisition import analyze_data_collection


def read_package_name(package_name_txt_path: str) -> str:
    """
    Read package name from package_name.txt.

    Args:
        package_name_txt_path: path to package_name.txt
    Returns:
        Package name or empty string
    """
    try:
        if os.path.exists(package_name_txt_path):
            with open(package_name_txt_path, 'r', encoding='utf-8') as f:
                package_name = f.read().strip()
                return package_name
        return ""
    except Exception as e:
        print(f"WARN: could not read package_name.txt ({package_name_txt_path}): {e}")
        return ""


def get_call_graph_size(call_graph_path: str) -> int:
    """
    Row count of call_graph.csv.

    Args:
        call_graph_path: path to CSV
    Returns:
        Rows excluding header, or 0
    """
    try:
        if os.path.exists(call_graph_path):
            df = pd.read_csv(call_graph_path, low_memory=False)
            return len(df)
        return 0
    except Exception as e:
        print(f"WARN: could not read call_graph.csv ({call_graph_path}): {e}")
        return 0


def analyze_single_apk(apk_dir: Path) -> Dict[str, Any]:
    """
    DM2 analysis for one APK folder.

    Args:
        apk_dir: APK result directory
    Returns:
        Result dict
    """
    apk_folder_name = apk_dir.name
    
    # Result template
    result = {
        'apk_folder_name': apk_folder_name,
        'package_name': '',
        'call_graph_size': 0,
        'list1_apis_count': 0,
        'list1_apis': '',
        'list2_apis_count': 0,
        'list2_apis': '',
        'analysis_status': '',
        'error_message': ''
    }
    
    # Require call_graph.csv
    call_graph_path = apk_dir / 'call_graph.csv'
    if not call_graph_path.exists():
        result['analysis_status'] = 'skipped_no_call_graph'
        result['error_message'] = 'call_graph.csv missing'
        return result
    
    # package_name.txt
    package_name_txt_path = apk_dir / 'package_name.txt'
    package_name = read_package_name(str(package_name_txt_path))
    result['package_name'] = package_name
    
    # Call graph size
    call_graph_size = get_call_graph_size(str(call_graph_path))
    result['call_graph_size'] = call_graph_size
    
    # Run DM2
    try:
        data_acquisition_result = analyze_data_collection(str(apk_dir))
        
        # Fill
        list1_apis = data_acquisition_result.get('list1_apis', [])
        list2_apis = data_acquisition_result.get('list2_apis', [])
        
        result['list1_apis_count'] = len(list1_apis)
        result['list1_apis'] = '|||'.join(sorted(list1_apis))
        result['list2_apis_count'] = len(list2_apis)
        result['list2_apis'] = '|||'.join(sorted(list2_apis))
        result['analysis_status'] = 'success'
        result['error_message'] = ''
        
    except Exception as e:
        # Analysis error
        result['analysis_status'] = 'error'
        result['error_message'] = f'analysis error: {str(e)}'
        # Print traceback for debugging
        print(f"ERROR: analyzing {apk_folder_name}:")
        traceback.print_exc()
    
    return result


def extract_all_apis_from_csv(output_csv_path, column_name, output_txt_path):
    """
    Extract APIs from CSV column, split/join/dedupe to txt.

    Args:
        output_csv_path, column_name (list1_apis|list2_apis), output_txt_path
    """
    df = pd.read_csv(output_csv_path)
    
    # Collect APIs
    all_apis = set()
    
    for apis_str in df[column_name]:
        # Skip empty
        if pd.isna(apis_str) or str(apis_str).strip() == '':
            continue
        
        # Split on |||
        apis = [api.strip() for api in str(apis_str).split('|||')]
        
        # Dedupe
        for api in apis:
            if api:  # non-empty
                all_apis.add(api)
    
    # Sorted write
    sorted_apis = sorted(all_apis)
    
    with open(output_txt_path, 'w', encoding='utf-8') as f:
        for api in sorted_apis:
            f.write(api + '\n')
    
    print(f"Saved {column_name} -> {output_txt_path} ({len(sorted_apis)} unique APIs)")


def statistics_data_acquisition_apks(output_csv_path):
    list1_apis = []
    list2_apis = []
    # List files beside output_csv_path (statistic_results)
    base_dir = Path(output_csv_path).resolve().parent
    list1_path = base_dir / 'data_acquisition_list1_apis.txt'
    list2_path = base_dir / 'data_acquisition_list2_apis.txt'
    if list1_path.exists():
        with open(list1_path, 'r', encoding='utf-8') as f:
            for line in f:
                list1_apis.append(line.strip())
    if list2_path.exists():
        with open(list2_path, 'r', encoding='utf-8') as f:
            for line in f:
                list2_apis.append(line.strip())
    all_apis = list(set(list1_apis + list2_apis))
    '''
    remove 
    java.io.File.list()java.lang.String[]
    java.io.File.list(java.io.FilenameFilter)java.lang.String[]
    java.io.File.listFiles()java.io.File[]
    java.io.File.listFiles(java.io.FileFilter)java.io.File[]
    java.io.File.listFiles(java.io.FilenameFilter)java.io.File[]
    java.io.File.listRoots()java.io.File[]
    java.nio.file.Files.list(java.nio.file.Path)java.util.stream.Stream
    java.nio.file.Files.walk(java.nio.file.Path,int,java.nio.file.FileVisitOption[])java.util.stream.Stream
    java.nio.file.Files.walk(java.nio.file.Path,java.nio.file.FileVisitOption[])java.util.stream.Stream
    java.nio.file.Files.walkFileTree(java.nio.file.Path,java.nio.file.FileVisitor)java.nio.file.Path

    from the all_apis
    '''
    for api in all_apis:
        if api in ['java.io.File.list()', 'java.io.File.list(java.io.FilenameFilter)', 'java.io.File.listFiles()', 'java.io.File.listFiles(java.io.FileFilter)', 'java.io.File.listFiles(java.io.FilenameFilter)', 'java.io.File.listRoots()', 'java.nio.file.Files.list(java.nio.file.Path)', 'java.nio.file.Files.walk(java.nio.file.Path,int,java.nio.file.FileVisitOption[])', 'java.nio.file.Files.walk(java.nio.file.Path,java.nio.file.FileVisitOption[])', 'java.nio.file.Files.walkFileTree(java.nio.file.Path,java.nio.file.FileVisitor)', 'java.io.File.listFiles()java.io.File[]']:
            all_apis.remove(api)
    
    df_data_acquisition = pd.read_csv(output_csv_path)

    df_data_acquisition = df_data_acquisition[df_data_acquisition['analysis_status'] == 'success']
    total_success_apks = len(df_data_acquisition)

    total_apis_collections = 0
    number_of_apks_that_use_data_collection_apis = 0
    # Per-API APK usage count
    api_usage_count = {}

    for index, row in tqdm.tqdm(df_data_acquisition.iterrows()):
        list_1_apis_raw = row['list1_apis']
        list_1_apis = ('' if pd.isna(list_1_apis_raw) else str(list_1_apis_raw)).split('|||')
        list_1_apis_after_removal = []
        for api in list_1_apis:
            if api in all_apis:
                list_1_apis_after_removal.append(api)
        list_2_apis_raw = row['list2_apis']
        list_2_apis = ('' if pd.isna(list_2_apis_raw) else str(list_2_apis_raw)).split('|||')
        list_2_apis_after_removal = []
        for api in list_2_apis:
            if api in all_apis:
                list_2_apis_after_removal.append(api)
        total_apis_collections += len(list_1_apis_after_removal) + len(list_2_apis_after_removal)
        if len(list_1_apis_after_removal) > 0 or len(list_2_apis_after_removal) > 0:
            number_of_apks_that_use_data_collection_apis += 1
        # Per-API APK count (once per APK)
        for api in set(list_1_apis_after_removal + list_2_apis_after_removal):
            api_usage_count[api] = api_usage_count.get(api, 0) + 1

    print(f"total_apis_collections: {total_apis_collections}")
    print(f"number_of_apks_that_use_data_collection_apis: {number_of_apks_that_use_data_collection_apis}")
    print(f"average_number_of_apis_collections_per_apk: {total_apis_collections / number_of_apks_that_use_data_collection_apis}")

    # Sort by APK usage count descending
    api_ranking = sorted(api_usage_count.items(), key=lambda x: x[1], reverse=True)
    print()
    print("=" * 80)
    print("Data-collection API ranking by APK count (top 30)")
    print("=" * 80)
    for i, (api, count) in enumerate(api_ranking[:30], 1):
        rate_pct = count / total_success_apks * 100 if total_success_apks > 0 else 0
        print(f"  {i:2d}. [{count:4d} APKs, {rate_pct:5.2f}%] {api}")
    print("=" * 80)

    # Write full ranking CSV next to output_csv_path
    ranking_path = output_csv_path.parent / 'data_acquisition_api_usage_ranking.csv'
    ranking_df = pd.DataFrame([
        {'rank': i, 'api': api, 'apk_count': count,
         'usage_rate_pct': round(count / total_success_apks * 100, 2) if total_success_apks > 0 else 0}
        for i, (api, count) in enumerate(api_ranking, 1)
    ])
    ranking_df.to_csv(ranking_path, index=False, encoding='utf-8-sig')
    print(f"Full ranking: {ranking_path}")


    
def main():
    # Repo root
    _root = Path(__file__).resolve().parent.parent
    results_dir = _root / 'results'
    out_dir = _root / 'statistic_experiment/statistic_results'
    out_dir.mkdir(parents=True, exist_ok=True)
    output_csv_path = out_dir / 'data_acquisition_results.csv'
    print(output_csv_path)
    # if output_csv_path's dir exist, print its path
    if output_csv_path.parent.exists():
        print(f"output_csv parent exists: {output_csv_path.parent}")
    # Check results/
    if not results_dir.exists():
        print(f"ERROR: results missing: {results_dir}")
        sys.exit(1)

    print(f"Analyzing results: {results_dir}")
    print(f"Output CSV: {output_csv_path}")
    print("=" * 80)

    # List subfolders
    apk_dirs = [d for d in results_dir.iterdir() if d.is_dir()]
    total_apks = len(apk_dirs)

    if total_apks == 0:
        print("WARN: no subdirs under results")
        sys.exit(0)
    
    print(f"Found {total_apks} subdirs")
    print()
    

    statistics_data_acquisition_apks(output_csv_path)

if __name__ == '__main__':
    main()
