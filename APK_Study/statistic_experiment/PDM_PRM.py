import os
import sys
import pandas as pd
from pathlib import Path
from typing import Dict, List, Any
import re
import traceback
import time
from multiprocessing import Process, Queue
from queue import Empty

#  get_apk_infodata_minimization_analysis 
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from get_apk_info import get_target_sdk_version
from Permission_Control import analyze_Permission_Control, analyze_permission_overclaim, analyze_permission_request
from utils import Utils

def read_package_name(package_name_txt_path: str) -> str:
    """
    Read package name from package_name.txt
    
    Args:
        package_name_txt_path: str - package_name.txt 
        
    Returns:
        str - does not exist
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
     call_graph.csv 
    
    Args:
        call_graph_path: str - call_graph.csv 
        
    Returns:
        int - CSVdoes not exist 0
    """
    try:
        if os.path.exists(call_graph_path):
            df = pd.read_csv(call_graph_path, low_memory=False)
            return len(df)
        return 0
    except Exception as e:
        print(f"Warning: failed to read call_graph.csv ({call_graph_path}): {e}")
        return 0

def analyze_single_apk(apk_dir: Path, API_permission_mapping_path: str) -> Dict[str, Any]:

    apk_folder_name = apk_dir.name
    
 # 
    result = {
        'apk_folder_name': apk_folder_name,
        'package_name': '',
        'call_graph_size': 0,
        'non_overdeclared_permissions_count': 0,
        'non_overdeclared_permissions': '',
        'overdeclared_permissions_count': 0,
        'overdeclared_permissions': '',
        'wrong_timing_permissions_count': 0,
        'wrong_timing_permissions': '',
        'timing_empty': False,
        'timing_yes_count': 0,
        'timing_wrong_count': 0,
        'analysis_status': '',
        'error_message': ''
    }
    
 #  call_graph.csv
    call_graph_path = apk_dir / 'call_graph.csv'
    if not call_graph_path.exists():
        result['analysis_status'] = 'skipped_no_call_graph'
        result['error_message'] = 'call_graph.csv does not exist'
        return result
    
 #  AndroidManifest.xml
    android_manifest_path = apk_dir / 'AndroidManifest.xml'
    if not android_manifest_path.exists():
        result['analysis_status'] = 'skipped_no_manifest'
        result['error_message'] = 'AndroidManifest.xml does not exist'
        return result
    
 #  package_name.txt
    package_name_txt_path = apk_dir / 'package_name.txt'
    package_name = read_package_name(str(package_name_txt_path))
    
    result['package_name'] = package_name
    
 #  call_graph 
    call_graph_size = get_call_graph_size(str(call_graph_path))
    result['call_graph_size'] = call_graph_size
    
 #  DM1 
    try:
        dm1_result = analyze_Permission_Control(
            str(apk_dir),
            API_permission_mapping_path
        )
        
 # 
        declared_permissions = set(dm1_result.get('declared_permissions', []))
        overdeclared_permissions = set(dm1_result.get('overdeclared_permissions', []))
        
 # 
        non_overdeclared_permissions = list(declared_permissions - overdeclared_permissions)
        
        result['non_overdeclared_permissions_count'] = len(non_overdeclared_permissions)
        result['non_overdeclared_permissions'] = '|||'.join(sorted(non_overdeclared_permissions))
        result['overdeclared_permissions_count'] = len(overdeclared_permissions)
        result['overdeclared_permissions'] = '|||'.join(sorted(overdeclared_permissions))
        result['wrong_timing_permissions_count'] = len(dm1_result.get('wrong_timing_permissions', []))
        result['wrong_timing_permissions'] = '|||'.join(dm1_result.get('wrong_timing_permissions', []))
        result['timing_empty'] = dm1_result.get('timing_empty', False)
        result['timing_yes_count'] = dm1_result.get('timing_yes_count', 0)
        result['timing_wrong_count'] = dm1_result.get('timing_wrong_count', 0)
        result['analysis_status'] = 'success'
        
 #  call_graph 
        timing_skipped = dm1_result.get('timing_skipped_due_to_size', False)
        if timing_skipped:
            call_graph_size_from_result = dm1_result.get('call_graph_size', call_graph_size)
            result['error_message'] = f'permission timing analysis skipped (call_graph too large: {call_graph_size_from_result} rows, exceeds 10000 limit)'
        else:
            result['error_message'] = ''
        
    except Exception as e:
 # 
        result['analysis_status'] = 'error'
        result['error_message'] = f'Analysis error: {str(e)}'
 # 
        print(f"Errors:  {apk_folder_name} raised exception:")
        traceback.print_exc()
    
    return result

def analyze_single_apk_overclaim(apk_dir: Path, API_permission_mapping_path: str) -> Dict[str, Any]:
    """ APK  overclaim overclaim """
    apk_folder_name = apk_dir.name
    result = {
        'apk_folder_name': apk_folder_name,
        'package_name': '',
        'call_graph_size': 0,
        'non_overdeclared_permissions_count': 0,
        'non_overdeclared_permissions': '',
        'overdeclared_permissions_count': 0,
        'overdeclared_permissions': '',
        'analysis_status': '',
        'error_message': ''
    }
    call_graph_path = apk_dir / 'call_graph.csv'
    if not call_graph_path.exists():
        result['analysis_status'] = 'skipped_no_call_graph'
        result['error_message'] = 'call_graph.csv does not exist'
        return result
    android_manifest_path = apk_dir / 'AndroidManifest.xml'
    if not android_manifest_path.exists():
        result['analysis_status'] = 'skipped_no_manifest'
        result['error_message'] = 'AndroidManifest.xml does not exist'
        return result
    package_name = read_package_name(str(apk_dir / 'package_name.txt'))
    result['package_name'] = package_name
    result['call_graph_size'] = get_call_graph_size(str(call_graph_path))
    try:
        overclaim_result = analyze_permission_overclaim(str(apk_dir), API_permission_mapping_path)
        declared = set(overclaim_result.get('declared_permissions', []))
        overdeclared = set(overclaim_result.get('overdeclared_permissions', []))
        non_overdeclared = list(declared - overdeclared)
        result['non_overdeclared_permissions_count'] = len(non_overdeclared)
        result['non_overdeclared_permissions'] = '|||'.join(sorted(non_overdeclared))
        result['overdeclared_permissions_count'] = len(overdeclared)
        result['overdeclared_permissions'] = '|||'.join(sorted(overdeclared))
        result['analysis_status'] = 'success'
        result['error_message'] = ''
    except Exception as e:
        result['analysis_status'] = 'error'
        result['error_message'] = str(e) or repr(e)
        print(f"Errors:  {apk_folder_name} overclaim :")
        traceback.print_exc()
    return result

def analyze_single_apk_wrong_timing(apk_dir: Path, API_permission_mapping_path: str) -> Dict[str, Any]:
    """ APK  wrong timing timing """
    apk_folder_name = apk_dir.name
    result = {
        'apk_folder_name': apk_folder_name,
        'package_name': '',
        'call_graph_size': 0,
        'wrong_timing_permissions_count': 0,
        'wrong_timing_permissions': '',
        'timing_empty': False,
        'timing_yes_count': 0,
        'timing_wrong_count': 0,
        'analysis_status': '',
        'error_message': ''
    }
    call_graph_path = apk_dir / 'call_graph.csv'
    if not call_graph_path.exists():
        result['analysis_status'] = 'skipped_no_call_graph'
        result['error_message'] = 'call_graph.csv does not exist'
        return result
    android_manifest_path = apk_dir / 'AndroidManifest.xml'
    if not android_manifest_path.exists():
        result['analysis_status'] = 'skipped_no_manifest'
        result['error_message'] = 'AndroidManifest.xml does not exist'
        return result
    package_name = read_package_name(str(apk_dir / 'package_name.txt'))
    result['package_name'] = package_name
    result['call_graph_size'] = get_call_graph_size(str(call_graph_path))
    try:
        timing_result = analyze_permission_request(str(apk_dir), API_permission_mapping_path)
        result['wrong_timing_permissions_count'] = len(timing_result.get('wrong_timing_permissions', []))
        result['wrong_timing_permissions'] = '|||'.join(timing_result.get('wrong_timing_permissions', []))
        result['timing_empty'] = timing_result.get('timing_empty', False)
        result['timing_yes_count'] = timing_result.get('timing_yes_count', 0)
        result['timing_wrong_count'] = timing_result.get('timing_wrong_count', 0)
        result['analysis_status'] = 'success'
        result['error_message'] = ''
    except Exception as e:
        result['analysis_status'] = 'error'
        result['error_message'] = str(e) or repr(e)
        print(f"Errors:  {apk_folder_name} wrong_timing :")
        traceback.print_exc()
    return result

def generate_dm1_statistics(output_csv_path: Path):
    """
     DM1  CSV 
    
    Args:
        output_csv_path: Path - CSV
    """
    df = pd.read_csv(output_csv_path)
    
 #  APK
    success_df = df[df['analysis_status'] == 'success'].copy()
    total_success_apks = len(success_df)
    
    if total_success_apks == 0:
        print("Warning: no successful analyses; cannot build report")
        return
    
    print()
    print("=" * 80)
    print("DM1 ")
    print("=" * 80)
    
 # 1. Permission Overdeclaration
    apks_with_overdeclared = len(success_df[success_df['overdeclared_permissions_count'] > 0])
    overdeclared_percentage = (apks_with_overdeclared / total_success_apks * 100) if total_success_apks > 0 else 0
    print(f"\n• Permission Overdeclaration: {apks_with_overdeclared} APKs ({overdeclared_percentage:.2f}%) declared excessive permissions")
    
 # 2. Permission Request Timing
 #  timing_empty=True Scenario call_graph 
    timing_analyzed_df = success_df[~success_df['timing_empty']].copy()
    timing_analyzed_count = len(timing_analyzed_df)
    
    if timing_analyzed_count > 0:
        apks_with_wrong_timing = len(timing_analyzed_df[timing_analyzed_df['wrong_timing_permissions_count'] > 0])
        wrong_timing_percentage = (apks_with_wrong_timing / timing_analyzed_count * 100) if timing_analyzed_count > 0 else 0
        print(f"• Permission Request Timing: {apks_with_wrong_timing} APKs ({wrong_timing_percentage:.2f}%) requested permissions at incorrect timing")
    else:
        print(f"• Permission Request Timing: 0 APKs (0.00%) -  APK call_graph ")
    
 # 3. Overdeclared Permissions 
    print("\n" + "-" * 80)
    print("Overdeclared Permissions ")
    print("-" * 80)
    
 #  overdeclared permissions
    overdeclared_permissions_counter = {}
    
    for _, row in success_df.iterrows():
        overdeclared_str = row['overdeclared_permissions']
        if pd.notna(overdeclared_str) and str(overdeclared_str).strip():
            permissions = [p.strip() for p in str(overdeclared_str).split('|||') if p.strip()]
            for perm in permissions:
                overdeclared_permissions_counter[perm] = overdeclared_permissions_counter.get(perm, 0) + 1
    
    distinct_overdeclared_count = len(overdeclared_permissions_counter)
    print(f"\n{distinct_overdeclared_count} distinct permissions were found to be declared but not used")
    
    if distinct_overdeclared_count > 0:
 #  Top-10
        sorted_overdeclared = sorted(overdeclared_permissions_counter.items(), key=lambda x: x[1], reverse=True)
        top_10_overdeclared = sorted_overdeclared[:10]
        
        print("\nThe following are the Top-10 most frequently over-declared permissions:")
        for idx, (perm, count) in enumerate(top_10_overdeclared, 1):
            print(f"{idx}. {perm} ({count})")
    
 # 4. Wrong Timing Permissions 
    print("\n" + "-" * 80)
    print("Wrong Timing Permissions ")
    print("-" * 80)
    
 #  wrong timing permissions timing  APK
    wrong_timing_permissions_counter = {}
    
    for _, row in timing_analyzed_df.iterrows():
        wrong_timing_str = row['wrong_timing_permissions']
        if pd.notna(wrong_timing_str) and str(wrong_timing_str).strip():
            permissions = [p.strip() for p in str(wrong_timing_str).split('|||') if p.strip()]
            for perm in permissions:
                wrong_timing_permissions_counter[perm] = wrong_timing_permissions_counter.get(perm, 0) + 1
    
    distinct_wrong_timing_count = len(wrong_timing_permissions_counter)
    print(f"\n{distinct_wrong_timing_count} distinct permissions were requested at inappropriate times")
    
    if distinct_wrong_timing_count > 0:
 #  Top-10
        sorted_wrong_timing = sorted(wrong_timing_permissions_counter.items(), key=lambda x: x[1], reverse=True)
        top_10_wrong_timing = sorted_wrong_timing[:10]
        
        print("\nThe following are the Top-10 most frequently wrong timing permissions:")
        for idx, (perm, count) in enumerate(top_10_wrong_timing, 1):
            print(f"{idx}. {perm} ({count})")
    
    print("\n" + "=" * 80)

def generate_dm1_overclaim_statistics(overclaim_csv_path: Path) -> None:
    """ overclaim  CSV  overclaim """
    df = pd.read_csv(overclaim_csv_path)
    success_df = df[df['analysis_status'] == 'success'].copy()
    total_success_apks = len(success_df)
    if total_success_apks == 0:
        print("Warning: no successful overclaim analyses; cannot build report")
        return
    print()
    print("=" * 80)
    print("DM1 Overclaim ")
    print("=" * 80)
    apks_with_overdeclared = len(success_df[success_df['overdeclared_permissions_count'] > 0])
    pct = (apks_with_overdeclared / total_success_apks * 100) if total_success_apks > 0 else 0
    print(f"\n• Permission Overdeclaration: {apks_with_overdeclared} APKs ({pct:.2f}%) declared excessive permissions")
    overdeclared_permissions_counter = {}
    for _, row in success_df.iterrows():
        s = row.get('overdeclared_permissions')
        if pd.notna(s) and str(s).strip():
            for p in str(s).split('|||'):
                p = p.strip()
                if p:
                    overdeclared_permissions_counter[p] = overdeclared_permissions_counter.get(p, 0) + 1
    distinct = len(overdeclared_permissions_counter)
    print(f"\n{distinct} distinct permissions were found to be declared but not used")
    if distinct > 0:
        top10 = sorted(overdeclared_permissions_counter.items(), key=lambda x: x[1], reverse=True)[:10]
        print("\nThe following are the Top-10 most frequently over-declared permissions:")
        for idx, (perm, count) in enumerate(top10, 1):
            print(f"{idx}. {perm} ({count})")
    print("\n" + "=" * 80)

def generate_dm1_wrong_timing_statistics(timing_csv_path: Path) -> None:
    """ wrong timing  CSV  wrong timing """
    df = pd.read_csv(timing_csv_path)
    success_df = df[df['analysis_status'] == 'success'].copy()
    timing_analyzed_df = success_df[~success_df['timing_empty']].copy() if 'timing_empty' in success_df.columns else success_df
    timing_analyzed_count = len(timing_analyzed_df)
    if timing_analyzed_count == 0:
        print("Warning: no wrong-timing analyses; cannot build report")
        return
    print()
    print("=" * 80)
    print("DM1 Wrong Timing ")
    print("=" * 80)
    apks_with_wrong_timing = len(timing_analyzed_df[timing_analyzed_df['wrong_timing_permissions_count'] > 0])
    pct = (apks_with_wrong_timing / timing_analyzed_count * 100) if timing_analyzed_count > 0 else 0
    print(f"\n• Permission Request Timing: {apks_with_wrong_timing} APKs ({pct:.2f}%) requested permissions at incorrect timing")
    wrong_timing_permissions_counter = {}
    for _, row in timing_analyzed_df.iterrows():
        s = row.get('wrong_timing_permissions')
        if pd.notna(s) and str(s).strip():
            for p in str(s).split('|||'):
                p = p.strip()
                if p:
                    wrong_timing_permissions_counter[p] = wrong_timing_permissions_counter.get(p, 0) + 1
    distinct = len(wrong_timing_permissions_counter)
    print(f"\n{distinct} distinct permissions were requested at inappropriate times")
    if distinct > 0:
        top10 = sorted(wrong_timing_permissions_counter.items(), key=lambda x: x[1], reverse=True)[:10]
        print("\nThe following are the Top-10 most frequently wrong timing permissions:")
        for idx, (perm, count) in enumerate(top10, 1):
            print(f"{idx}. {perm} ({count})")
    print("\n" + "=" * 80)

# <?xml version="1.0" encoding="utf-8" standalone="no"?><manifest xmlns:android="http://schemas.android.com/apk/res/android" android:compileSdkVersion="35" android:compileSdkVersionCodename="15" android:installLocation="preferExternal" package="com.igg.clashoflords2" platformBuildVersionCode="35" platformBuildVersionName="15">android:compileSdkVersion="35"35SDK
def get_compiled_SDK_version_from_AndroidManifest(android_manifest_path):
    with open(android_manifest_path, 'r') as f:
        android_manifest = f.read()
    compiled_SDK_version = re.search(r'android:compileSdkVersion="(\d+)"', android_manifest).group(1)
    return compiled_SDK_version

def select_API_permission_mapping_file(results_dir):
 # if there is a file named 'targetSDKversion.txt', read the version from the file
    target_SDK_version_file = results_dir / 'targetSDKversion.txt'
    if target_SDK_version_file.exists():
        with open(target_SDK_version_file, 'r') as f:
            target_SDK_version = f.read().strip()
    else:
 # target_SDK_version is the compiled SDK version of the APK in the AndroidManifest.xml
        android_manifest_path = results_dir / 'AndroidManifest.xml'
        if not android_manifest_path.exists():
 # no AndroidManifest.xml  analyze_single_apk  skipped_no_manifest
            return '31'
        try:
            compiled_SDK_version = get_compiled_SDK_version_from_AndroidManifest(android_manifest_path)
            target_SDK_version = compiled_SDK_version
        except:
 #  analyze_single_apk  skipped_no_manifest
            target_SDK_version = '31'
    return target_SDK_version

def _run_apk_worker(result_queue: Queue, apk_dir: Path, API_permission_mapping_path: str) -> None:
    """ APK  result_queue get(timeout=...)  terminate"""
    try:
        result = analyze_single_apk(apk_dir, API_permission_mapping_path)
        result_queue.put(result)
    except Exception as e:
        result_queue.put({
            'apk_folder_name': getattr(apk_dir, 'name', ''),
            'package_name': '', 'call_graph_size': 0,
            'non_overdeclared_permissions_count': 0, 'non_overdeclared_permissions': '',
            'overdeclared_permissions_count': 0, 'overdeclared_permissions': '',
            'wrong_timing_permissions_count': 0, 'wrong_timing_permissions': '',
            'timing_empty': False, 'timing_yes_count': 0, 'timing_wrong_count': 0,
            'analysis_status': 'error',
            'error_message': str(e) or repr(e)
        })

def _run_apk_worker_overclaim(result_queue: Queue, apk_dir: Path, API_permission_mapping_path: str) -> None:
    """ APK  overclaim """
    try:
        result = analyze_single_apk_overclaim(apk_dir, API_permission_mapping_path)
        result_queue.put(result)
    except Exception as e:
        result_queue.put({
            'apk_folder_name': getattr(apk_dir, 'name', ''),
            'package_name': '', 'call_graph_size': 0,
            'non_overdeclared_permissions_count': 0, 'non_overdeclared_permissions': '',
            'overdeclared_permissions_count': 0, 'overdeclared_permissions': '',
            'analysis_status': 'error',
            'error_message': str(e) or repr(e)
        })

def _run_apk_worker_wrong_timing(result_queue: Queue, apk_dir: Path, API_permission_mapping_path: str) -> None:
    """ APK  wrong timing """
    try:
        result = analyze_single_apk_wrong_timing(apk_dir, API_permission_mapping_path)
        result_queue.put(result)
    except Exception as e:
        result_queue.put({
            'apk_folder_name': getattr(apk_dir, 'name', ''),
            'package_name': '', 'call_graph_size': 0,
            'wrong_timing_permissions_count': 0, 'wrong_timing_permissions': '',
            'timing_empty': False, 'timing_yes_count': 0, 'timing_wrong_count': 0,
            'analysis_status': 'error',
            'error_message': str(e) or repr(e)
        })

APK_ANALYSIS_TIMEOUT_SECONDS = 600

def analyze_all_APKs_permission_overclaim(
    results_dir: Path,
    API_permission_mapping_dir: Path,
    output_csv_path: Path,
    jobs: int = 16,
) -> None:
    """ results_dir  APK overclaim  output_csv_path CSV"""
    apk_dirs = [d for d in results_dir.iterdir() if d.is_dir()]

 # apk_dirs = [Path(results_dir) / h for h in [
 #     '94F8A8C41D91DCE753D18F990498238A9E07E37C9A77C636252CC498FBEB7C6B',
 #     '0946515C9EA98E0F78C315151066A86A7F3BCF33B436F5F5338C4995724959EE',
 # ]]

    if not apk_dirs:
        print("Warning: no subfolders under resultsoverclaim")
        return

    jobs = int(jobs) if jobs is not None else 10
    if jobs < 1:
        jobs = 1

 #  call_graph.csv 
    tasks = []
    for apk_dir in apk_dirs:
        if not (apk_dir / 'call_graph.csv').exists():
            continue
        package_name = Utils.get_package_name(apk_dir)
        target_API_version = select_API_permission_mapping_file(apk_dir)
        API_permission_mapping_path = os.path.join(
            API_permission_mapping_dir, f'API{target_API_version}_permission_mapping.csv'
        )
        if not os.path.exists(API_permission_mapping_path):
            API_permission_mapping_path = os.path.join(API_permission_mapping_dir, 'API31_permission_mapping.csv')
        tasks.append((apk_dir, package_name, API_permission_mapping_path))

    total_tasks = len(tasks)
    if total_tasks == 0:
        print(": results  APKmissing call_graph.csv")
        return

    print(f"[Overclaim]  {total_tasks}  APK={jobs}: {output_csv_path}")
    print("=" * 80)

    def _timeout_result(apk_dir: Path, package_name: str) -> Dict[str, Any]:
        return {
            'apk_folder_name': apk_dir.name, 'package_name': package_name, 'call_graph_size': 0,
            'non_overdeclared_permissions_count': 0, 'non_overdeclared_permissions': '',
            'overdeclared_permissions_count': 0, 'overdeclared_permissions': '',
            'analysis_status': 'skipped_timeout',
            'error_message': f'Analysis timeout (>{APK_ANALYSIS_TIMEOUT_SECONDS}s)'
        }

    def _dead_result(apk_dir: Path, package_name: str) -> Dict[str, Any]:
        return {
            'apk_folder_name': apk_dir.name, 'package_name': package_name, 'call_graph_size': 0,
            'non_overdeclared_permissions_count': 0, 'non_overdeclared_permissions': '',
            'overdeclared_permissions_count': 0, 'overdeclared_permissions': '',
            'analysis_status': 'error',
            'error_message': 'Child process exited abnormally with no result'
        }

    all_results: List[Dict[str, Any]] = []
    running = []
    next_to_start = 0
    completed = 0

    while completed < total_tasks:
 # 
        while next_to_start < total_tasks and len(running) < jobs:
            apk_dir, package_name, API_permission_mapping_path = tasks[next_to_start]
            idx_start = next_to_start + 1
            print(f"[{idx_start}/{total_tasks}] Overclaim: {apk_dir.name}")
            result_queue = Queue()
            proc = Process(
                target=_run_apk_worker_overclaim,
                args=(result_queue, apk_dir, API_permission_mapping_path),
            )
            proc.start()
            running.append({
                'proc': proc,
                'queue': result_queue,
                'start_ts': time.time(),
                'apk_dir': apk_dir,
                'package_name': package_name,
            })
            next_to_start += 1

 # //
        still_running = []
        for item in running:
            proc: Process = item['proc']
            q: Queue = item['queue']
            apk_dir: Path = item['apk_dir']
            package_name: str = item['package_name']
            start_ts: float = item['start_ts']

            got_result = False
            try:
                result = q.get_nowait()
                got_result = True
            except Empty:
                result = None

            if got_result:
                proc.join(timeout=5)
                all_results.append(result)
                completed += 1
            else:
                elapsed = time.time() - start_ts
                if elapsed > APK_ANALYSIS_TIMEOUT_SECONDS:
                    proc.kill()
                    proc.join(timeout=5)
                    print(f"  ⏱ >{APK_ANALYSIS_TIMEOUT_SECONDS}s")
                    all_results.append(_timeout_result(apk_dir, package_name))
                    completed += 1
                elif not proc.is_alive():
                    proc.join(timeout=5)
                    all_results.append(_dead_result(apk_dir, package_name))
                    completed += 1
                else:
                    still_running.append(item)

        running = still_running

 # 
 #  APK /
        if all_results:
            last = all_results[-1]
            status = last.get('analysis_status', '')
            if status == 'success':
                print("  ✓ ")
            elif status == 'skipped_no_call_graph':
                print("  ⊘  call_graph.csv")
            elif status == 'skipped_no_manifest':
                print("  ⊘ no AndroidManifest.xml")
            elif status == 'skipped_timeout':
                print("  ⊘ ")
            elif status:
                print(f"  ✗ Errors: {last.get('error_message', '')}")

        if completed < total_tasks:
            time.sleep(0.2)

    pd.DataFrame(all_results).to_csv(output_csv_path, index=False, encoding='utf-8-sig')
    print(f"\nOverclaim : {output_csv_path}\n")

def analyze_all_APKs_permission_request_timing(
    results_dir: Path,
    API_permission_mapping_dir: Path,
    output_csv_path: Path,
    jobs: int = 20,
) -> None:
    """ results_dir  APK wrong timing  output_csv_path CSV"""
    apk_dirs = [d for d in results_dir.iterdir() if d.is_dir()]
    if not apk_dirs:
        print("Warning: no subfolders under resultswrong timing")
        return

    jobs = int(jobs) if jobs is not None else 10
    if jobs < 1:
        jobs = 1

 #  call_graph.csv  worker  skipped_no_call_graph
 #  CSV  APK 
    tasks = []
    for apk_dir in apk_dirs:
        target_API_version = select_API_permission_mapping_file(apk_dir)
        API_permission_mapping_path = os.path.join(
            API_permission_mapping_dir, f'API{target_API_version}_permission_mapping.csv'
        )
        if not os.path.exists(API_permission_mapping_path):
            API_permission_mapping_path = os.path.join(API_permission_mapping_dir, 'API31_permission_mapping.csv')
        tasks.append((apk_dir, API_permission_mapping_path))

    total_tasks = len(tasks)
    print(f"[Wrong Timing]  {total_tasks}  APK={jobs}: {output_csv_path}")
    print("=" * 80)

    def _timeout_result(apk_dir: Path) -> Dict[str, Any]:
        return {
            'apk_folder_name': apk_dir.name, 'package_name': '', 'call_graph_size': 0,
            'wrong_timing_permissions_count': 0, 'wrong_timing_permissions': '',
            'timing_empty': False, 'timing_yes_count': 0, 'timing_wrong_count': 0,
            'analysis_status': 'skipped_timeout',
            'error_message': f'Analysis timeout (>{APK_ANALYSIS_TIMEOUT_SECONDS}s)'
        }

    def _dead_result(apk_dir: Path) -> Dict[str, Any]:
        return {
            'apk_folder_name': apk_dir.name, 'package_name': '', 'call_graph_size': 0,
            'wrong_timing_permissions_count': 0, 'wrong_timing_permissions': '',
            'timing_empty': False, 'timing_yes_count': 0, 'timing_wrong_count': 0,
            'analysis_status': 'error',
            'error_message': 'Child process exited abnormally with no result'
        }

    all_results: List[Dict[str, Any]] = []
    running = []
    next_to_start = 0
    completed = 0

    def _print_status(result: Dict[str, Any]) -> None:
        status = result.get('analysis_status', '')
        if status == 'success':
            print("  ✓ ")
        elif status == 'skipped_no_call_graph':
            print("  ⊘  call_graph.csv")
        elif status == 'skipped_no_manifest':
            print("  ⊘ no AndroidManifest.xml")
        elif status == 'skipped_timeout':
            print("  ⊘ ")
        else:
            print(f"  ✗ Errors: {result.get('error_message', '')}")

    while completed < total_tasks:
        while next_to_start < total_tasks and len(running) < jobs:
            apk_dir, API_permission_mapping_path = tasks[next_to_start]
            idx_start = next_to_start + 1
            print(f"[{idx_start}/{total_tasks}] Wrong Timing: {apk_dir.name}")
            result_queue = Queue()
            proc = Process(
                target=_run_apk_worker_wrong_timing,
                args=(result_queue, apk_dir, API_permission_mapping_path),
            )
            proc.start()
            running.append({
                'proc': proc,
                'queue': result_queue,
                'start_ts': time.time(),
                'apk_dir': apk_dir,
            })
            next_to_start += 1

        new_results: List[Dict[str, Any]] = []
        still_running = []
        for item in running:
            proc: Process = item['proc']
            q: Queue = item['queue']
            apk_dir: Path = item['apk_dir']
            start_ts: float = item['start_ts']

            got_result = False
            try:
                result = q.get_nowait()
                got_result = True
            except Empty:
                result = None

            if got_result:
                proc.join(timeout=5)
                all_results.append(result)
                new_results.append(result)
                completed += 1
            else:
                elapsed = time.time() - start_ts
                if elapsed > APK_ANALYSIS_TIMEOUT_SECONDS:
                    proc.kill()
                    proc.join(timeout=5)
                    print(f"  ⏱ >{APK_ANALYSIS_TIMEOUT_SECONDS}s")
                    r = _timeout_result(apk_dir)
                    all_results.append(r)
                    new_results.append(r)
                    completed += 1
                elif not proc.is_alive():
                    proc.join(timeout=5)
                    r = _dead_result(apk_dir)
                    all_results.append(r)
                    new_results.append(r)
                    completed += 1
                else:
                    still_running.append(item)
        running = still_running

        for r in new_results:
            _print_status(r)

        if completed < total_tasks:
            time.sleep(0.2)

    pd.DataFrame(all_results).to_csv(output_csv_path, index=False, encoding='utf-8-sig')
    print(f"\nWrong Timing : {output_csv_path}\n")

def main():
 #  = statistic_experiment -> code_upload_to_server_local
    _root = Path(__file__).resolve().parent.parent
    results_dir = _root / 'results'
    API_permission_mapping_dir = (
        _root / 'data/API_TO_PERMISSION_MAPPING/API_to_permissions_mappings'
    )
    out_dir = _root / 'statistic_experiment/statistic_results'
    out_dir.mkdir(parents=True, exist_ok=True)
    output_csv_overclaim = out_dir / 'overclaim_results.csv'
    output_csv_timing = out_dir / 'wrong_timing_results.csv'
    if output_csv_overclaim.parent.exists():
        print(f"output_csv_overclaim's dir exist: {output_csv_overclaim.parent}")
    if output_csv_timing.parent.exists():
        print(f"output_csv_timing's dir exist: {output_csv_timing.parent}")
    if not results_dir.exists():
        print(f"Errors: results directory does not exist: {results_dir}")
        sys.exit(1)
    if not API_permission_mapping_dir.exists():
        print(f"Errors: APIdoes not exist: {API_permission_mapping_dir}")
        sys.exit(1)

    print(f": {results_dir}")
    print(f"Overclaim  CSV: {output_csv_overclaim}")
    print(f"Wrong Timing  CSV: {output_csv_timing}")
    print()

    analyze_all_APKs_permission_overclaim(results_dir, API_permission_mapping_dir, output_csv_overclaim)
    analyze_all_APKs_permission_request_timing(results_dir, API_permission_mapping_dir, output_csv_timing)

 # generate_dm1_overclaim_statistics(output_csv_overclaim)
 # generate_dm1_wrong_timing_statistics(output_csv_timing)

if __name__ == '__main__':
    main()
