"""
DM2: Data Collection — identify data-read APIs.

Detects which APIs may read bulk or sensitive data for data-minimization analysis.
"""

import pandas as pd
import re
from typing import List, Set, Tuple
import os
from utils import Utils
import tqdm

API_list_that_retrieves_all_data = [
    # ========== APIs that clearly retrieve "everything" ==========
    # SharedPreferences — all keys/values
    'SharedPreferences.getAll',
    'PreferencesStore.getAll',

    # Package manager — all installed packages/apps
    'PackageManager.getInstalledPackages',
    'PackageManager.getInstalledApplications',

    # Activity manager — running tasks/processes/services
    'ActivityManager.getRunningTasks',
    'ActivityManager.getRunningAppProcesses',
    'ActivityManager.getRunningServices',

    # Sensors — all sensors (commented: list is capability metadata, not readings)
    # 'SensorManager.getSensorList',

    # Bluetooth — bonded devices
    'BluetoothAdapter.getBondedDevices',

    # Wi-Fi — configured networks / scan results
    'WifiManager.getConfiguredNetworks',
    'WifiManager.getScanResults',

    # Accounts — all accounts
    'AccountManager.getAccounts',
    'AccountManager.getAccountsByType',

    # WebStorage — all origins
    'WebStorage.getOrigins',

    # KeyStore — aliases (commented: app key management, not user data collection)
    # 'KeyStore.aliases',

    # ========== APIs that may retrieve everything depending on arguments ==========
    # When projection is null/unspecified, may return all columns
    'ContentResolver.query',  # all columns if projection null
    'ContentProvider.query',
    'SQLiteDatabase.query',
    'RoomDatabase.query',
    'SupportSQLiteDatabase.query',

    # rawQuery — SELECT * returns all columns
    'SQLiteDatabase.rawQuery',
    'SupportSQLiteDatabase.rawQuery',

    # UsageStats — may cover all apps
    'UsageStatsManager.queryUsageStats',
    'UsageStatsManager.queryEvents',
    'UsageStatsManager.queryAndAggregateUsageStats',
]


# ============================================================================
# Helpers
# ============================================================================

def identify_data_reading_apis(call_graph: pd.DataFrame, package_name: str) -> Tuple[pd.DataFrame, pd.DataFrame]:
    """
    Find APIs that may read all data (uses API_list_that_retrieves_all_data).

    Args:
        call_graph: call graph with tgtSignature column

    Returns:
        (list1: substring matches, list2: pattern matches excluding list1)
    """

    # Non-collection APIs (init providers, file share, thread enum) — skip for list1/list2
    APIs_should_be_ignored = [
        "InitializationProvider.query",
        "ProcessLifecycleOwnerInitializer.query",
        "WorkManagerInitializer.query",
        "KotprefInitProvider.query",
        "FileProvider.query",
        "androidx.core.a.b.query",
        "androidx.core.b.d.query",
        "androidx.core.content.b.query",
        "androidx.core.content.c.query",
        "androidx.core.content.d.query",
        "androidx.core.content.e.query",
        "androidx.core.content.i.query",
        "androidx.core.content.k.query",
        "androidx.core.content.m.query",
        "ThreadGroup.enumerate",
    ]

    def _should_ignore_api(sig, ignore_list):
        if not sig or not isinstance(sig, str):
            return False
        return any(ign in sig for ign in ignore_list)

    # Keep edges whose caller starts with package_name or dummyMainClass.
    app_or_dummy = (
        call_graph['srcSignature'].str.startswith(package_name, na=False) |
        call_graph['srcSignature'].str.startswith('dummyMainClass.', na=False)
    )
    call_graph = call_graph[app_or_dummy]
    system_api_patterns = ['android.', 'kotlin.', 'java.', 'javax.', 'androidx.', 'kotlinx.']
    tgt_is_system = call_graph['tgtSignature'].str.startswith(tuple(system_api_patterns), na=False)
    call_graph = call_graph[tgt_is_system]

    if call_graph.empty or 'tgtSignature' not in call_graph.columns:
        return pd.DataFrame(), pd.DataFrame()
    
    # ========== List 1: substring (str.contains) hits ==========
    startswith_matched_indices = set()

    # Match API_list_that_retrieves_all_data; skip ignored APIs
    for api_pattern in API_list_that_retrieves_all_data:
        contained_matches = call_graph[call_graph['tgtSignature'].str.contains(api_pattern, na=False, regex=False)]
        if not contained_matches.empty:
            for idx in contained_matches.index:
                if not _should_ignore_api(call_graph.loc[idx, 'tgtSignature'], APIs_should_be_ignored):
                    startswith_matched_indices.add(idx)
    
    list1 = call_graph.loc[list(startswith_matched_indices)].copy() if startswith_matched_indices else pd.DataFrame()

    # ========== List 2: regex patterns (excluding list1) ==========
    pattern_matched_indices = set()

    # .query(
    query_matches = call_graph[call_graph['tgtSignature'].str.contains(r'\.query\(', case=False, na=False, regex=True)]
    if not query_matches.empty:
        pattern_matched_indices.update(query_matches.index)
    
    # .getall(
    getall_matches = call_graph[call_graph['tgtSignature'].str.contains(r'\.getall\(', case=False, na=False, regex=True)]
    if not getall_matches.empty:
        pattern_matched_indices.update(getall_matches.index)

    # .enumerate(
    enumerate_matches = call_graph[call_graph['tgtSignature'].str.contains(r'\.enumerate\(', case=False, na=False, regex=True)]
    if not enumerate_matches.empty:
        pattern_matched_indices.update(enumerate_matches.index)

    # .scan(
    scan_matches = call_graph[call_graph['tgtSignature'].str.contains(r'\.scan\(', case=False, na=False, regex=True)]
    if not scan_matches.empty:
        pattern_matched_indices.update(scan_matches.index)

    pattern_matched_indices = pattern_matched_indices - startswith_matched_indices

    # Framework APIs only; drop ignored
    if pattern_matched_indices:
        pattern_matched_df = call_graph.loc[list(pattern_matched_indices)].copy()
        # Framework only
        system_api_patterns = ['android.', 'kotlin.', 'java.', 'javax.', 'androidx.', 'kotlinx.']
        pattern_mask = pattern_matched_df['tgtSignature'].str.startswith(tuple(system_api_patterns), na=False)
        ignore_mask = pattern_matched_df['tgtSignature'].apply(
            lambda s: _should_ignore_api(s, APIs_should_be_ignored)
        )
        list2 = pattern_matched_df[pattern_mask & ~ignore_mask].copy()
    else:
        list2 = pd.DataFrame()
    
    return list1, list2

def analyze_data_collection(apk_info_dir, package_name: str = None):
    """
    DM2 data-collection analysis.

    Args:
        apk_info_dir: folder with AndroidManifest.xml, call_graph.csv
        package_name: optional; else read from manifest

    Returns:
        dict with list1_apis, list2_apis (see identify_data_reading_apis)
    """
    # Package name: argument wins, else manifest
    if not package_name:
        AndroidManifest_path = os.path.join(apk_info_dir, 'AndroidManifest.xml')
        package_name = Utils.get_package_name_from_AndroidManifest(AndroidManifest_path) if os.path.exists(AndroidManifest_path) else ''
    package_name = package_name or ''

    call_graph_path = os.path.join(apk_info_dir, 'call_graph.csv')

    call_graph = pd.read_csv(call_graph_path, low_memory=False)

    print(f"\n{'=' * 60}")
    print(f"DM2: data collection — {package_name}")
    print(f"{'=' * 60}\n")

    list1, list2 = identify_data_reading_apis(call_graph, package_name)

    list1_apis = []
    if not list1.empty:
        print("\nList 1 (substring matches):")
        unique_apis1 = list1['tgtSignature'].unique()
        for api in unique_apis1[:]:
            print(f"  - {api}")
            list1_apis.append(api)

    list2_apis = []
    if not list2.empty:
        print("\nList 2 (pattern matches, excluding list 1):")
        unique_apis2 = list2['tgtSignature'].unique()
        for api in unique_apis2[:]:
            print(f"  - {api}")
            list2_apis.append(api)

    return {
        'list1_apis': list1_apis,
        'list2_apis': list2_apis
    }

if __name__ == '__main__':
    # all_apis_set = []
    # saved_data_dir = 'data/saved_data'
    # all_sub_dirs = Utils.get_sub_directories(saved_data_dir)
    # for sub_dir in all_sub_dirs:
    #     call_graph_path = f'{sub_dir}/call_graph.csv'
    #     if not os.path.exists(call_graph_path):
    #         # print(f"Call graph file not found: {call_graph_path}")
    #         # print('================================================================================')
    #         continue
    #     call_graph = pd.read_csv(call_graph_path, low_memory=False)

    #     # identify_data_reading_apis(call_graph)
    #     list1, list2 = identify_data_reading_apis(call_graph)

    #     if len(list1) == 0 and len(list2) == 0:
    #         continue

    #     print('file path:', call_graph_path)
    #     print(f"list1 rows: {len(list1)}")
    #     print(f"list2 rows: {len(list2)} (excl. list1)")

    #     if not list1.empty:
    #         print("\nList 1:")
    #         unique_apis1 = list1['tgtSignature'].unique()
    #         for api in unique_apis1[:]:
    #             print(f"  - {api}")

    #     if not list2.empty:
    #         print("\nList 2:")
    #         unique_apis2 = list2['tgtSignature'].unique()
    #         for api in unique_apis2[:]:
    #             print(f"  - {api}")
    #             all_apis_set.append(api)
        
    #     print('================================================================================')

    # all_apis_set = list(set(all_apis_set))
    #
    # package_name = 'org.privacymatters.safespace'
    # call_graph_path = 'data/saved_data/' + package_name.replace('.', '_') + '/call_graph.csv'
    # call_graph = pd.read_csv(call_graph_path)
    # list1, list2 = identify_data_reading_apis(call_graph)
    # print(f"list1: {len(list1)}")
    # print(f"list2: {len(list2)}")
    #
    # if not list1.empty:
    #     print("\nList 1:")
    #     unique_apis1 = list1['tgtSignature'].unique()
    #     for api in unique_apis1[:]:
    #         print(f"  - {api}")
    #
    # if not list2.empty:
    #     print("\nList 2:")
    #     unique_apis2 = list2['tgtSignature'].unique()
    #     for api in unique_apis2[:]:
    #         print(f"  - {api}")

    # set_of_list_1 = set()
    # set_of_list_2 = set()
    # dict_apk_to_data_collection_APIs = {'sub_dir': [], 'package_name': [], 'list1_apis': [], 'list2_apis': []}
    # saved_data_dir = 'data/saved_data'
    # all_sub_dirs = Utils.get_sub_directories(saved_data_dir)
    # for sub_dir in tqdm.tqdm(all_sub_dirs):
    #     # if call_graph.csv is not exist, skip
    #     if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
    #         continue
    #     result = analyze_DM2_data_collection(sub_dir)
    #     dict_apk_to_data_collection_APIs['sub_dir'].append(sub_dir)
    #     package_name = Utils.get_package_name_from_AndroidManifest(os.path.join(sub_dir, 'AndroidManifest.xml'))
    #     dict_apk_to_data_collection_APIs['package_name'].append(package_name)
    #     dict_apk_to_data_collection_APIs['list1_apis'].append(result['list1_apis'])
    #     dict_apk_to_data_collection_APIs['list2_apis'].append(result['list2_apis'])
    #     set_of_list_1.update(result['list1_apis'])
    #     set_of_list_2.update(result['list2_apis'])
    # df_apk_to_data_collection_APIs = pd.DataFrame(dict_apk_to_data_collection_APIs)
    # output_csv_path = 'data/empirical_analysis_for_Fdroid/DM2_data_collection_analysis_results.csv'
    # df_apk_to_data_collection_APIs.to_csv(output_csv_path, index=False)

    df = pd.read_csv('data/empirical_analysis_for_Fdroid/DM2_data_collection_analysis_results.csv')
    list1_apis = []
    list2_apis = []
    for index, row in df.iterrows():
        list2_apis.append(eval(row['list2_apis']))
        list1_apis.append(eval(row['list1_apis']))
    list1 = list(set([api for sublist in list1_apis for api in sublist]))
    list2 = list(set([api for sublist in list2_apis for api in sublist]))
    all_list = list1 + list2
    all_list = list(set(all_list))
    for api in all_list:
        print(api)

    # for index, row in df.iterrows():
    #     sub_dir = row['sub_dir']
    #     call_graph_path = os.path.join(sub_dir, 'call_graph.csv')
    #     call_graph = pd.read_csv(call_graph_path, low_memory=False)
    #     # rows that match list1 and list2
    #     matched_rows = call_graph[call_graph['tgtSignature'].isin(all_list)]
    #     for _, matched_row in matched_rows.iterrows():
    #         api = matched_row['tgtSignature']
    #         print(f"File: {call_graph_path} - API: {api}")
    #         call_site = matched_row['Call site']
    #         print(f'Call Site: {call_site}')
    #         src_signature = matched_row['srcSignature']
    #         print(f'Source Signature: {src_signature}')
    #         print('--------------------------------------------------')
