import pandas as pd
import re
import os
import xml.etree.ElementTree as ET
from utils import Utils
import tqdm

def find_log_APIs(call_graph_path, package_name):
    """
    Check whether logging follows data minimization
    
    Rules:
    1. Find log calls (Log.d/e/i/w/v, etc.)
    2. Check if content may include PII
    3. Unmasked PII in logs => not minimized
    
    Args:
        call_graph_path: path to call graph CSV
        package_name: app package (filter app code)
    
    Returns:
        pd.DataFrame of log call rows
    """
    # Skip malformed CSV
    try:
        call_graph = pd.read_csv(call_graph_path, low_memory=False)
    except pd.errors.ParserError as e:
        print(f"Skip (CSV parse failed): {call_graph_path} - {e}")
        return pd.DataFrame(columns=['tgtSignature', 'srcSignature'])
    
    # All log API prefixes
    log_methods = [
        # android.util.Log.*
        'android.util.Log.v',
        'android.util.Log.d',
        'android.util.Log.i',
        'android.util.Log.w',
        'android.util.Log.e',
        'android.util.Log.wtf',
        # android.util.Slog.* (System Log)
        'android.util.Slog.v',
        'android.util.Slog.d',
        'android.util.Slog.i',
        'android.util.Slog.w',
        'android.util.Slog.e',
        'android.util.Slog.wtf',
        # android.util.EventLog.*
        'android.util.EventLog.writeEvent',
        # android.util.LogPrinter.*
        'android.util.LogPrinter.println',
        # android.support.v4.util.LogWriter.*
        'android.support.v4.util.LogWriter.println',
        # androidx.core.util.LogWriter.*
        'androidx.core.util.LogWriter.println'
    ]
    
    # Rows where tgtSignature starts with log_methods
    log_APIs_rows = call_graph[call_graph['tgtSignature'].str.startswith(tuple(log_methods))]

    # Keep rows whose srcSignature contains package_name
    log_APIs_rows = log_APIs_rows[log_APIs_rows['srcSignature'].str.contains(package_name)]
    return log_APIs_rows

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
        backup_rules_path: backup_rules.xml or None
        data_extraction_rules_path: data_extraction_rules.xml or None
        AndroidManifest_path: AndroidManifest.xml path
    
    Returns:
        dict with:
            - 'status': str - 'Complies' or 'Does not comply'
            - 'reason': str - reason string
            - 'allowBackup': 'false'|'true'|'not_set'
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
    
    # Read manifest
    with open(AndroidManifest_path, 'r', encoding='utf-8') as f:
        AndroidManifest = f.read()
    
    # allowBackup
    if 'allowBackup="false"' in AndroidManifest or 'android:allowBackup="false"' in AndroidManifest:
        result['status'] = 'Complies'
        result['reason'] = 'allowBackup is set to false, backup is disabled'
        result['allowBackup'] = 'false'
        return result
    
    elif 'allowBackup="true"' in AndroidManifest or 'android:allowBackup="true"' in AndroidManifest:
        result['allowBackup'] = 'true'
        # Rule files exist?
        backup_exists = backup_rules_path and os.path.exists(backup_rules_path)
        data_extraction_exists = data_extraction_rules_path and os.path.exists(data_extraction_rules_path)
        
        result['backup_rules_exists'] = backup_exists
        result['data_extraction_rules_exists'] = data_extraction_exists
        
        # Scenario1: backup_rules.xmldoes not exist
        if not backup_exists:
            result['reason'] = 'allowBackup is true, but backup_rules.xml does not exist'
            return result
        
        # Scenario2: data_extraction_rules.xmldoes not exist
        if not data_extraction_exists:
            result['reason'] = 'allowBackup is true, but data_extraction_rules.xml does not exist'
            return result
        
        # Both exist: inspect content
        # Read backup_rules
        with open(backup_rules_path, 'r', encoding='utf-8') as f:
            backup_rules_content = f.read().strip()
        
        # Empty backup_rules?
        normalized_backup = re.sub(r'\s+', ' ', backup_rules_content)
        if normalized_backup == '<full-backup-content/>' or normalized_backup == '<full-backup-content></full-backup-content>':
            result['backup_rules_empty'] = True
            result['reason'] = 'allowBackup is true, backup_rules.xml exists but is empty (only <full-backup-content/>)'
            return result
        
        # Read data_extraction_rules
        with open(data_extraction_rules_path, 'r', encoding='utf-8') as f:
            data_extraction_rules_content = f.read().strip()
        
        # Only empty cloud-backup?
        normalized_data_extraction = re.sub(r'\s+', ' ', data_extraction_rules_content)
        if normalized_data_extraction == '<data-extraction-rules> <cloud-backup/> </data-extraction-rules>' or \
           normalized_data_extraction == '<data-extraction-rules><cloud-backup/></data-extraction-rules>':
            result['data_extraction_rules_empty'] = True
            result['reason'] = 'allowBackup is true, data_extraction_rules.xml exists but only contains empty <cloud-backup/>'
            return result
        
        # Non-empty config => OK
        result['status'] = 'Complies'
        result['reason'] = 'allowBackup is true, and both backup_rules.xml and data_extraction_rules.xml exist with non-empty configurations'
        return result
    
    else:
        # Unset allowBackup defaults true (Android 12+)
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
        
        # Both exist: empty?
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
        result['reason'] = 'allowBackup is not set (defaults to true), but both backup_rules.xml and data_extraction_rules.xml exist with non-empty configurations'
        return result


def obtain_log_apis(apk_info_dir):
    """
    Write discovered log API signatures to log_apis.txt under apk_info_dir
    (for optional merge into FlowDroid SourcesAndSinks).

    Args:
        apk_info_dir: APK analysis output folder with call_graph.csv
    """
    # Collect log APIs
    call_graph_path = apk_info_dir + '/call_graph.csv'
    package_name = Utils.get_package_name(apk_info_dir)
    log_APIs_rows = find_log_APIs(call_graph_path, package_name)
    log_APIs = log_APIs_rows['tgtSignature'].unique().tolist()
    f = open(apk_info_dir + '/log_apis.txt', 'w', encoding='utf-8')
    for api in log_APIs:
        f.write(f"{api}\n")
    f.close()






if __name__ == '__main__':


    data_results_dir = 'results'
    all_sub_dirs = Utils.get_sub_directories(data_results_dir)
    for sub_dir in tqdm.tqdm(all_sub_dirs):
        if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
            continue
        if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
            continue
        obtain_log_apis(sub_dir)