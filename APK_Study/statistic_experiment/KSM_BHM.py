import pandas as pd
import re
import os
import sys
import tqdm
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor, as_completed
from pandas.errors import ParserError

sys.path.append(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from utils import Utils

def _safe_read_csv(csv_path, low_memory=False):
    """
     CSV / None
    """
    try:
        return pd.read_csv(csv_path, low_memory=low_memory)
    except ParserError as e:
        print(f"Warning: CSV parse failed, skipped: {csv_path} - {e}")
        return None
    except Exception as e:
        print(f":  CSV : {csv_path} - {e}")
        return None

def is_sensitive_key(key_name):
    """
    
    
    Args:
        key_name: str - SharedPreferences 
    
    Returns:
        bool - 
    """
    if not key_name or pd.isna(key_name):
        return False
    
    key_lower = str(key_name).lower()
    
 # 
    for pattern in SENSITIVE_KEY_PATTERNS:
        if re.search(pattern, key_lower):
            return True
    
    return False

#  SharedPreferences 
SENSITIVE_KEY_PATTERNS = [
 # 
    r'key', r'encryption', r'secret', r'cipher', r'iv', r'nonce',
 # 
    r'token', r'auth', r'credential', r'password', r'pwd', r'pin',
 # API
    r'api[_-]?key', r'apikey', r'access[_-]?token', r'refresh[_-]?token',
 # 
    r'session', r'sessionid', r'session[_-]?key',
 # 
    r'private', r'certificate', r'cert', r'signature',
]

# Android KeyStore  API
KEYSTORE_APIS = [
    'java.security.KeyStore',
 # 'javax.crypto.KeyGenerator',
    'android.security.keystore.KeyGenParameterSpec',
    'android.security.keystore.KeyProperties',
    'android.security.keystore.KeyInfo',
    'android.security.keystore.KeyStoreParameter',
]

def extract_preferences_key_name(call_site, api_signature):
    """
    Call site API  SharedPreferences 
    
     Jimple 
    1. 
    2.  API 
    3.  "unknown" 
    
    Args:
        call_site: str - Jimple 
        api_signature: str - API 
    
    Returns:
        str -  "unknown"
    """
    key_name = None
    
 # 1: 
    if call_site and not pd.isna(call_site):
        call_site_str = str(call_site)
        
 # $r5 = "key_name"  "key_name"
        string_patterns = [
            r'["\']([^"\']+)["\']', #  "key_name"  'key_name'
            r'StringConstant\s+"([^"]+)"', #  StringConstant "key_name"
        ]
        
        for pattern in string_patterns:
            matches = re.findall(pattern, call_site_str)
            if matches:
 # 
                for match in matches:
 # 
                    if len(match) > 2 and not match.startswith('android.') and not match.startswith('java.'):
                        key_name = match
                        break
                if key_name:
                    break
    
 # 2: 
 #  Jimple 
    if not key_name or key_name == "unknown":
 #  "unknown"
        key_name = "unknown"
    
    return key_name

def find_sensitive_preferences_storage(call_graph_path, package_name):
    """
     SharedPreferences 
    
    Args:
        call_graph_path: str - CSV
        package_name: str - App
    
    Returns:
        list - 
    """
    all_call_sites=[]
    call_graph = _safe_read_csv(call_graph_path, low_memory=False)
    if call_graph is None:
        return []
    
 # App
    app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
 #  SharedPreferences 
    preferences_patterns = [
        r'SharedPreferences.*\.put(String|Int|Long|Float|Boolean|StringSet)\(',
        r'SharedPreferences.*Editor.*\.put(String|Int|Long|Float|Boolean|StringSet)\(',
    ]
    
    sensitive_storage = []
    
    for idx, row in app_code.iterrows():
        api_sig = str(row['tgtSignature'])
        
 #  SharedPreferences 
        is_prefs_storage = False
        for pattern in preferences_patterns:
            if re.search(pattern, api_sig):
                is_prefs_storage = True
                break
        
        if is_prefs_storage:
 # 
            call_site = row.get('Call site', '')
            all_call_sites.append(call_site)
            key_name = extract_preferences_key_name(call_site, api_sig)
            
 # 
 #  "unknown"
 # 
            is_sensitive = is_sensitive_key(key_name) if key_name != "unknown" else False
            
 # 
            if not is_sensitive and key_name == "unknown":
 # 
                call_site_str = str(call_site).lower()
                for pattern in SENSITIVE_KEY_PATTERNS:
                    if re.search(pattern, call_site_str):
                        is_sensitive = True
                        key_name = "unknown_but_sensitive_context"
                        break
            
            if is_sensitive:
                sensitive_storage.append({
                    'key_name': key_name,
                    'api': api_sig,
                    'location': row['srcSignature'],
                    'call_site': call_site,
                })
    
    return sensitive_storage, all_call_sites

def store_sentitive_data_to_shared_preferences(apk_info_dir):
    call_graph_path = apk_info_dir + '/call_graph.csv'
    package_name = Utils.get_package_name(apk_info_dir)

 # 
    sensitive_storage, all_call_sites = find_sensitive_preferences_storage(call_graph_path, package_name)
    return sensitive_storage, all_call_sites

def analyze_shared_preferences_storage(data_results_dir):
    all_sub_dirs = Utils.get_sub_directories(data_results_dir)
    
 #  set  list
    all_call_sites_set = set()
    
 # 
    output_dir = os.path.join(os.path.dirname(__file__), 'statistic_results')
 # os.makedirs(output_dir, exist_ok=True)
    
    for sub_dir in tqdm.tqdm(all_sub_dirs):
        if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
            continue
        if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
            continue
    
        sensitive_storage, sub_dir_all_call_sites = store_sentitive_data_to_shared_preferences(sub_dir)
        

        all_call_sites_set.update(sub_dir_all_call_sites)
        
        if len(sensitive_storage) > 0:
            print('sensitive_storage: ', sensitive_storage)
            print('sub_dir: ', sub_dir)
        
    all_call_sites_set = list(all_call_sites_set)

    
 # 
    f = open(os.path.join(output_dir, 'dm6_all_call_sites.txt'), 'w')
    for call_site in all_call_sites_set:
        f.write(str(call_site) + '\n')
    f.close()

def find_keystore_usage(call_graph_path, package_name):
    """
    tgtClassKEYSTORE_APIS
    
    Args:
        call_graph_path: str - CSV
        package_name: str - App
    
    Returns:
        list -  KeyStore 
    """
    call_graph = _safe_read_csv(call_graph_path, low_memory=False)
    if call_graph is None:
        return []
    
 # AppApp
    app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
 #  KEYSTORE_APIS  set 
    keystore_apis_set = set(KEYSTORE_APIS)
    
 #  tgtClass  KEYSTORE_APIS 
    keystore_rows = app_code[app_code['tgtClass'].isin(keystore_apis_set)]
    
 # “/” KeyStore.getDefaultType()
 #  keystore 
    keystore_rows = keystore_rows[
        ~keystore_rows['tgtSignature'].astype(str).str.contains(r'\(\)', na=False)
    ]

 # 
    keystore_usage = []
    for idx, row in keystore_rows.iterrows():
        keystore_usage.append({
            'tgtSignature': str(row['tgtSignature']),
            'tgtClass': str(row['tgtClass']),
            'srcSignature': str(row['srcSignature']),
            'call_site': str(row.get('Call site', '')),
        })
    
    return keystore_usage

def analyze_keystore_usage(data_results_dir, jobs=8):
    output_dir = os.path.join(os.path.dirname(__file__), 'statistic_results')

    all_sub_dirs = Utils.get_sub_directories(data_results_dir)
    candidate_sub_dirs = []
    for sub_dir in all_sub_dirs:
        call_graph_path = os.path.join(sub_dir, 'call_graph.csv')
        if not os.path.exists(call_graph_path):
            continue
        if os.path.getsize(call_graph_path) == 0:
            continue
        candidate_sub_dirs.append(sub_dir)

    jobs = int(jobs) if jobs is not None else 8
    if jobs < 1:
        jobs = 1

    all_keystore_usage = []

    def _worker(sub_dir):
        try:
            package_name = Utils.get_package_name(sub_dir)
            keystore_usage = find_keystore_usage(os.path.join(sub_dir, 'call_graph.csv'), package_name)
            if not keystore_usage:
                return []
            for item in keystore_usage:
                item['package_name'] = package_name
                item['apk_dir'] = os.path.basename(os.fspath(sub_dir))
            return keystore_usage
        except Exception as e:
            print(f"Warning: analysis failed, skipped {sub_dir}: {e}")
            return []

    with ThreadPoolExecutor(max_workers=jobs) as executor:
        futures = [executor.submit(_worker, sub_dir) for sub_dir in candidate_sub_dirs]
        for fut in tqdm.tqdm(as_completed(futures), total=len(futures)):
            keystore_usage = fut.result()
            if keystore_usage:
                all_keystore_usage.extend(keystore_usage)
    
    if len(all_keystore_usage) > 0:
        df = pd.DataFrame(all_keystore_usage)
        df.to_csv(os.path.join(output_dir, 'keystore_usage.csv'), index=False)
        print(f"KeyStore usage results saved to: {os.path.join(output_dir, 'keystore_usage.csv')}")
    else:
        print('No KeyStore usage found.')

# 
# 
CORRECT_BIOMETRIC_AUTH_CLASSES = [
 # android.hardware.biometrics AndroidAPI 28+
    'android.hardware.biometrics.BiometricPrompt',
    'android.hardware.biometrics.BiometricManager',
    
 # androidx.biometric AndroidX
    'androidx.biometric.BiometricPrompt',
    'androidx.biometric.BiometricManager',
    
 # android.hardware.fingerprint APIAPI 23-27
    'android.hardware.fingerprint.FingerprintManager',
    
 # androidx.core.hardware.fingerprint AndroidX
    'androidx.core.hardware.fingerprint.FingerprintManagerCompat',
]

def find_correct_biometric_auth_usage(call_graph_path, package_name):
    """
    AppAPIBiometricPrompt
    tgtClassCORRECT_BIOMETRIC_AUTH_CLASSES
    
    Args:
        call_graph_path: str - CSV
        package_name: str - App
    
    Returns:
        dict - API
    """
    call_graph = _safe_read_csv(call_graph_path, low_memory=False)
    if call_graph is None:
        return {
            'has_correct_usage': False,
            'total_calls': 0,
            'unique_apis': 0,
            'biometric_prompt_calls': 0,
            'fingerprint_manager_calls': 0,
            'biometric_manager_calls': 0,
            'details': []
        }
    
 # App
    app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
 #  CORRECT_BIOMETRIC_AUTH_CLASSES  set 
    correct_biometric_classes_set = set(CORRECT_BIOMETRIC_AUTH_CLASSES)
    
 #  tgtClass  CORRECT_BIOMETRIC_AUTH_CLASSES 
    correct_biometric_rows = app_code[app_code['tgtClass'].isin(correct_biometric_classes_set)]

 # <init>
    correct_biometric_rows = correct_biometric_rows[
        ~correct_biometric_rows['tgtSignature'].astype(str).str.contains(r'<init>\(', na=False)
    ]
    
    correct_biometric_usage = []
    for idx, row in correct_biometric_rows.iterrows():
        correct_biometric_usage.append({
            'api': str(row['tgtSignature']),
            'class': str(row['tgtClass']),
            'location': str(row['srcSignature']),
            'call_site': str(row.get('Call site', '')),
        })
    
 # 
    unique_apis = set([item['api'] for item in correct_biometric_usage])
    biometric_prompt_usage = [item for item in correct_biometric_usage 
                              if 'BiometricPrompt' in item['api']]
    fingerprint_manager_usage = [item for item in correct_biometric_usage 
                                 if 'FingerprintManager' in item['api']]
    biometric_manager_usage = [item for item in correct_biometric_usage 
                              if 'BiometricManager' in item['api']]
    
    result = {
        'has_correct_usage': len(correct_biometric_usage) > 0,
        'total_calls': len(correct_biometric_usage),
        'unique_apis': len(unique_apis),
        'biometric_prompt_calls': len(biometric_prompt_usage),
        'fingerprint_manager_calls': len(fingerprint_manager_usage),
        'biometric_manager_calls': len(biometric_manager_usage),
        'all_usage': correct_biometric_usage,
        'unique_api_list': list(unique_apis),
    }
    
    return result

def analyze_biometric_auth_usage(data_results_dir, jobs=8):
    output_dir = os.path.join(os.path.dirname(__file__), 'statistic_results')
    
    all_sub_dirs = Utils.get_sub_directories(data_results_dir)
    candidate_sub_dirs = []
    for sub_dir in all_sub_dirs:
        call_graph_path = os.path.join(sub_dir, 'call_graph.csv')
        if not os.path.exists(call_graph_path):
            continue
        if os.path.getsize(call_graph_path) == 0:
            continue
        candidate_sub_dirs.append(sub_dir)

    jobs = int(jobs) if jobs is not None else 8
    if jobs < 1:
        jobs = 1

    all_biometric_auth_usage = []

    def _worker(sub_dir):
        try:
            package_name = Utils.get_package_name(sub_dir)
            biometric_auth_result = find_correct_biometric_auth_usage(
                os.path.join(sub_dir, 'call_graph.csv'),
                package_name,
            )
            if not biometric_auth_result.get('has_correct_usage', False):
                return []
            usage_rows = biometric_auth_result.get('all_usage', [])
            for item in usage_rows:
                item['package_name'] = package_name
                item['apk_dir'] = sub_dir
            return usage_rows
        except Exception as e:
            print(f"Warning: analysis failed, skipped {sub_dir}: {e}")
            return []

    with ThreadPoolExecutor(max_workers=jobs) as executor:
        futures = [executor.submit(_worker, sub_dir) for sub_dir in candidate_sub_dirs]
        for fut in tqdm.tqdm(as_completed(futures), total=len(futures)):
            usage_rows = fut.result()
            if usage_rows:
                all_biometric_auth_usage.extend(usage_rows)
    
    if len(all_biometric_auth_usage) > 0:
        df = pd.DataFrame(all_biometric_auth_usage)
        df.to_csv(os.path.join(output_dir, 'biometric_auth_usage.csv'), index=False)
        print(f'Biometric auth usage results saved to: {os.path.join(output_dir, "biometric_auth_usage.csv")}')
    else:
        print('No biometric auth usage found.')

def statistic_sensitive_data_apis(results_dir):
    all_sub_dirs = Utils.get_sub_directories(results_dir)
    all_sensitive_data_apis = []
    for sub_dir in tqdm.tqdm(all_sub_dirs):
        sensitive_data_source_apis_path = sub_dir + '/sensitive_data_source_apis.txt'
        if not os.path.exists(sensitive_data_source_apis_path):
            continue
        with open(sensitive_data_source_apis_path, 'r') as f:
            sensitive_data_source_apis = f.readlines()
        sensitive_data_source_apis = [line.strip() for line in sensitive_data_source_apis]
        if len(sensitive_data_source_apis) == 0:
            continue
        print('sub_dir: ', sub_dir)
        for api in sensitive_data_source_apis:
            print('api: ', api)
        print('--------------------------------')

def statistic_shared_preferences_apis(results_dir):
    all_sub_dirs = Utils.get_sub_directories(results_dir)
    all_shared_preferences_apis = []
    for sub_dir in tqdm.tqdm(all_sub_dirs):
        shared_prefs_storage_apis_path = sub_dir + '/shared_prefs_storage_apis.txt'
        if not os.path.exists(shared_prefs_storage_apis_path):
            continue
        with open(shared_prefs_storage_apis_path, 'r') as f:
            shared_prefs_storage_apis = f.readlines()
        shared_prefs_storage_apis = [line.strip() for line in shared_prefs_storage_apis]
        if len(shared_prefs_storage_apis) == 0:
            continue
        print('sub_dir: ', sub_dir)

        for api in shared_prefs_storage_apis:
            print('api: ', api)
        print('--------------------------------')

if __name__ == '__main__':
 # apk_info_dir = 'data/saved_data/net_osmtracker'
    _root = Path(__file__).resolve().parent.parent
    results_dir = str(_root / 'results')
    output_dir = _root / 'statistic_experiment' / 'statistic_results'
    output_dir.mkdir(parents=True, exist_ok=True)

    analyze_keystore_usage(results_dir)
    analyze_biometric_auth_usage(results_dir)

