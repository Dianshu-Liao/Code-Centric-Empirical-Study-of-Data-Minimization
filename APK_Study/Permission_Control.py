import pandas as pd
from get_apk_info import get_package_name
from call_chain_extraction import extract_call_chain
import re
import xml.etree.ElementTree as ET
from pathlib import Path
import os
from utils import Utils

def get_launcher_activities(AndroidManifest_path):
    """
    Return fully qualified launcher activity class names from AndroidManifest.xml.

    A launcher activity has an intent-filter with MAIN action and LAUNCHER category.

    Args:
        AndroidManifest_path: Path to AndroidManifest.xml.

    Returns:
        List of launcher activity class names (package-qualified where needed).
    """
    manifest_path = Path(AndroidManifest_path)
    if not manifest_path.exists():
        return []
    
    try:
        tree = ET.parse(manifest_path)
        root = tree.getroot()
    except ET.ParseError:
        return []
    
    android_ns = '{http://schemas.android.com/apk/res/android}'
    launcher_activities = []
    
    package_name = root.get('package', '')

    for activity in root.findall('.//activity'):
        activity_name = activity.get(f'{android_ns}name')
        if not activity_name:
            activity_name = activity.get('name')
        
        if not activity_name:
            continue

        is_launcher = False
        for intent_filter in activity.findall('.//intent-filter'):
            has_main = False
            has_launcher = False
            
            for action in intent_filter.findall('.//action'):
                action_name = action.get(f'{android_ns}name') or action.get('name')
                if action_name == 'android.intent.action.MAIN':
                    has_main = True
                    
            for category in intent_filter.findall('.//category'):
                category_name = category.get(f'{android_ns}name') or category.get('name')
                if category_name == 'android.intent.category.LAUNCHER':
                    has_launcher = True
                    
            if has_main and has_launcher:
                is_launcher = True
                break
        
        if is_launcher:
            if activity_name.startswith('.'):
                activity_name = package_name + activity_name
            elif '.' not in activity_name:
                activity_name = package_name + '.' + activity_name
            launcher_activities.append(activity_name)
    
    return launcher_activities

def is_lifecycle_method(method_signature):
    """
    Activity/Fragment
    
    Args:
        method_signature: str -  "com.example.MainActivity.onCreate(android.os.Bundle)void"
        
    Returns:
        bool - 
    """
    lifecycle_methods = [
        'onCreate(',
        'onStart(',
        'onResume(',
        'onRestart(',
        'onCreateView(', # Fragment
        'onViewCreated(', # Fragment
        'onActivityCreated(', # Fragment
    ]
    
    for lifecycle in lifecycle_methods:
        if lifecycle in method_signature:
            return True
    return False

def is_user_interaction_callback(method_signature):
    """
    
    
    Args:
        method_signature: str - 
        
    Returns:
        bool - 
    """
    user_interaction_callbacks = [
        'onClick(',
        'onItemClick(',
        'onMenuItemClick(',
        'onOptionsItemSelected(',
        'onContextItemSelected(',
        'onNavigationItemSelected(',
        'onTouch(',
        'onLongClick(',
        'onCheckedChanged(',
        'onItemSelected(',
        'onTabSelected(',
        'onPageSelected(',
        'onRefresh(',
        'onSwipe(',
    ]
    
    for callback in user_interaction_callbacks:
        if callback in method_signature:
            return True
    return False

def get_class_from_signature(method_signature):
    """
    
    
    Args:
        method_signature: str -  "com.example.MainActivity.onCreate(android.os.Bundle)void"
        
    Returns:
        str -  "com.example.MainActivity"
    """
    if '(' in method_signature:
 # 
        class_and_method = method_signature[:method_signature.index('(')]
        if '.' in class_and_method:
 # 
            return class_and_method[:class_and_method.rindex('.')]
    return method_signature

def get_declared_permissions(AndroidManifest_path, package_name):
    """
    AndroidManifest.xml

    Args:
        AndroidManifest_path: str - AndroidManifest.xml
        package_name: str - App

    Returns: List[str] - 
    """
    import xml.etree.ElementTree as ET
    from pathlib import Path

    manifest_path = Path(AndroidManifest_path)
    if not manifest_path.exists():
        raise FileNotFoundError(f"AndroidManifest.xmldoes not exist: {AndroidManifest_path}")

 # XML
    try:
        tree = ET.parse(manifest_path)
        root = tree.getroot()
    except ET.ParseError as e:
        raise ValueError(f"AndroidManifest.xml: {e}")

 # uses-permissionandroid:name
    permissions = []

 # uses-permission
 # AndroidManifest.xmlandroid {namespace}name
    for perm in root.findall('.//uses-permission'):
 # android:name
 # 
        perm_name = perm.get('{http://schemas.android.com/apk/res/android}name')
        if perm_name is None:
 # name
            perm_name = perm.get('name')

        if perm_name:
 # package_name
            if not perm_name.startswith(package_name):
                permissions.append(perm_name)

    return permissions

def obtain_minimal_required_permissions(all_used_apis, API_permission_mapping_df):
    """
    API

    
    1. API
    2. single: 
    3. anyOf: 
    4. allOf: 
    5. 
    6. 

    Args:
        all_used_apis: List[str] - API
        API_permission_mapping_df: pd.DataFrame - API: API, Permission, Condition

    Returns: List[Set[str]] - 
    """
    import itertools

 # API
 # APIAPI
    api_permission_options = []

    for api in all_used_apis:
 # API
        api_rows = API_permission_mapping_df[API_permission_mapping_df['API'] == api]

 # # 
 # if api_rows.empty and ')' in api:
 # # .()
 #     method_sig = api[:api.rindex(')') + 1]
 # # 
 #     api_rows = API_permission_mapping_df[
 #         API_permission_mapping_df['API'].str.startswith(method_sig)
 #     ]

        if api_rows.empty:
 # API
            continue

 # API
        api_options = []

        for _, row in api_rows.iterrows():
            condition = row['Condition']
            permissions_str = str(row['Permission']).strip()

 # 
            permissions_list = [p.strip() for p in permissions_str.split(',') if p.strip()]
            has_multiple_permissions = len(permissions_list) > 1

            if condition == 'single':
                if has_multiple_permissions:
 # singledocs-Mappings.txt
 # anyOfScenarioanyOf
                    for perm in permissions_list:
                        api_options.append({perm})
                else:
 # 
                    api_options.append({permissions_str})
            elif condition == 'anyOf':
 # anyOf: 
                for perm in permissions_list:
                    api_options.append({perm})
            elif condition == 'allOf':
 # allOf: 
                permissions = set(permissions_list)
                if permissions: # 
                    api_options.append(permissions)

 # API
        if api_options:
            api_permission_options.append(api_options)

 # call graph  tgtSignature  AlarmManager  SCHEDULE_EXACT_ALARM
    if any('AlarmManager' in api for api in all_used_apis):
        api_permission_options.append([{'android.permission.SCHEDULE_EXACT_ALARM'}])

 # tgtSignature  UsageStatsManager / queryUsageStats / queryEvents / getAppStandbyBucket  PACKAGE_USAGE_STATS
    _usage_stats_keywords = ('UsageStatsManager', 'queryUsageStats', 'queryEvents', 'getAppStandbyBucket')
    if any(any(kw in api for kw in _usage_stats_keywords) for api in all_used_apis):
        api_permission_options.append([{'android.permission.PACKAGE_USAGE_STATS'}])

 # tgtSignature  AppWidgetManager / AppWidgetHost / bindAppWidgetIdIfAllowed / updateAppWidget  BIND_APPWIDGET
    _appwidget_keywords = ('AppWidgetManager', 'AppWidgetHost', 'bindAppWidgetIdIfAllowed', 'updateAppWidget')
    if any(any(kw in api for kw in _appwidget_keywords) for api in all_used_apis):
        api_permission_options.append([{'android.permission.BIND_APPWIDGET'}])

 # 
    if not api_permission_options:
        return [set()]

 # 
    all_combinations = []
    for combination in itertools.product(*api_permission_options):
 # combinationAPI
 # 
        combined_permissions = set()
        for perm_set in combination:
            combined_permissions.update(perm_set)
        all_combinations.append(combined_permissions)

 # 
    if not all_combinations:
        return [set()]

 # size
    min_size = min(len(perm_set) for perm_set in all_combinations)
    minimal_sets = [perm_set for perm_set in all_combinations if len(perm_set) == min_size]

 # 
    unique_minimal_sets = []
    seen = set()
    for perm_set in minimal_sets:
 # setfrozensetdictkey
        perm_set_frozen = frozenset(perm_set)
        if perm_set_frozen not in seen:
            seen.add(perm_set_frozen)
            unique_minimal_sets.append(perm_set)

    return unique_minimal_sets

def check_permission_overdeclared(minimal_required_permissions_set, declared_permissions):
    """
    Appover-declared permissionsoverdeclared

    
    -  declared_permissions  minimal_required_permissions_set  set
    -  declared_permissions  set 
    -  →  overdeclared
    -  → overdeclared

    Args:
        minimal_required_permissions_set: List[Set[str]] - 
        declared_permissions: List[str] - App AndroidManifest.xml 

    Returns:
        - overdeclared: False
        - overdeclared: Dict[frozenset, Set[str]] - 
          key =  overclaim
          value = overdeclared permissions
    """
 # set
    declared_set = set(declared_permissions)

 #  declared_permissions 
    for minimal_set in minimal_required_permissions_set:
        if declared_set == minimal_set or declared_set.issubset(minimal_set):
            return False #  overdeclared

 #  overdeclared
 #  overdeclared 
    overdeclared_permissions_dict = {}

    for minimal_set in minimal_required_permissions_set:
 #  declared 
        overdeclared_perms = declared_set - minimal_set
        if overdeclared_perms: # 
 # key  frozenset  key  value
            overdeclared_permissions_dict[frozenset(minimal_set)] = overdeclared_perms

    return overdeclared_permissions_dict

def analyze_permission_overdeclared(all_used_apis, API_permission_mapping_df, declared_permissions, package_name):
    minimal_required_permissions_set = obtain_minimal_required_permissions(all_used_apis, API_permission_mapping_df)
    permission_overdeclared = check_permission_overdeclared(minimal_required_permissions_set, declared_permissions)

    if permission_overdeclared:
        print(f"App {package_name} over-declared permissions")
        print(f"Extra permissions per minimal required set:")
        for minimal_set_frozen, overdeclared_perms in permission_overdeclared.items():
            minimal_set = set(minimal_set_frozen)
            print(f"  Minimal set that suffices: {minimal_set}")
            print(f"    Over-declared permissions: {overdeclared_perms}")
    else:
        print(f"App {package_name} No over-declared permissions")

    print(f"\nminimal_required_permissions_set: {minimal_required_permissions_set}")
    print(f"declared_permissions: {declared_permissions}")

def analyze_permission_request_timing_minimization(call_graph, package_name, AndroidManifest_path=None):
    """
    
    
     wrong timing 
    1.  Launcher Activity 
    2. onCreate/onStart/onResume
    3. onClick
    
    Args:
        call_graph: pd.DataFrame - 
        package_name: str - App
        AndroidManifest_path: str - AndroidManifest.xmlLauncher Activity
        
    Returns:
        dict -  permissionAPI, complianceTiming, neededPermissions, timing_details 
    """
    dict_permissionAPI_complianceTiming = {
        'permissionAPI': [], 
        'complianceTiming': [],
        'neededPermissions': [],
        'timing_details': [] # 
    }
    
    all_permission_request_APIs = [
        'androidx.core.app.ActivityCompat.requestPermissions',
        'androidx.fragment.app.Fragment.requestPermissions',
        'android.app.Activity.requestPermissions',
        'android.app.Fragment.requestPermissions',
        'android.support.v4.app.ActivityCompat.requestPermissions'
    ]
    
 # Launcher Activities
    launcher_activities = []
    if AndroidManifest_path:
        launcher_activities = get_launcher_activities(AndroidManifest_path)

 #  package App com.xvideostudio.vcamera  com.xvideostudio.videoeditor
 # “”App HomeActivity.a(int)
    package_names_for_chain = [package_name]
    parts = package_name.split('.')
    if len(parts) >= 2:
        package_names_for_chain.append(parts[0] + '.' + parts[1])

 # call_graphpermission request APIsmethods
    permission_request_API_signatures = []
    for api in all_permission_request_APIs:
        api_rows = call_graph[call_graph['tgtSignature'].str.startswith(api)]
        for _, row in api_rows.iterrows():
            permission_request_API_signatures.append(row['tgtSignature'])
    
    for permission_request_API in permission_request_API_signatures:
        needed_permissions = call_graph[call_graph['tgtSignature'] == permission_request_API][
            'RequestedPermissions'].unique().tolist()
        if len(needed_permissions) == 1:
            needed_permission = needed_permissions[0]
        elif len(needed_permissions) == 0:
            needed_permission = ''
        else:
 # 
            needed_permission = needed_permissions[0]
        
 # 
        call_chains = extract_call_chain(call_graph, [permission_request_API], package_names_for_chain)
        
 # 
        is_in_launcher = False
        is_from_lifecycle = False
        is_from_user_interaction = False
 # (chain[-1]) wrong_timing
        all_direct_callers_are_lifecycle = True
        call_chain_root = None
        containing_class = None
        has_any_chain = False
        
        for call_chain in call_chains:
            if not call_chain:
                continue
            has_any_chain = True
 # chain  requestPermissions 
            direct_caller = call_chain[-1] if call_chain else None
            if direct_caller:
                call_chain_root = direct_caller
                
 # 
                if is_lifecycle_method(direct_caller):
                    is_from_lifecycle = True
                else:
 #  a(int) wrong_timing
                    all_direct_callers_are_lifecycle = False
                    
 # 
                if is_user_interaction_callback(direct_caller):
                    is_from_user_interaction = True
                    
 # 
                root_class = get_class_from_signature(direct_caller)
                if root_class:
                    containing_class = root_class
 # Launcher Activity
                    if launcher_activities:
                        for launcher in launcher_activities:
                            if root_class == launcher or root_class.endswith('.' + launcher.split('.')[-1]):
                                is_in_launcher = True
                                break
            
 #  Launcher Activity
            for method in call_chain:
                method_class = get_class_from_signature(method)
                if method_class and launcher_activities:
                    for launcher in launcher_activities:
                        if method_class == launcher or method_class.endswith('.' + launcher.split('.')[-1]):
                            is_in_launcher = True
                            break
 # “”
            for method in call_chain:
                if is_user_interaction_callback(method):
                    is_from_user_interaction = True
                    break

 # 
        timing_detail = {
            'call_chain_root': call_chain_root,
            'containing_class': containing_class,
            'is_in_launcher_activity': is_in_launcher,
            'is_from_lifecycle_method': is_from_lifecycle,
            'is_from_user_interaction': is_from_user_interaction,
            'all_direct_callers_are_lifecycle': all_direct_callers_are_lifecycle,
            'launcher_activities': launcher_activities,
            'call_chain_available': call_chain_root is not None
        }
        
 # 
 # Wrong timing  Launcher  + + 
 #  a(int) just-in-time wrong_timing
        if call_chain_root is None:
            compliance = _check_permission_usage_in_call_chain(
                call_graph, call_chains, needed_permission, package_name
            )
            timing_detail['fallback_used'] = True
        elif is_in_launcher and is_from_lifecycle and all_direct_callers_are_lifecycle and not is_from_user_interaction:
 # Wrong timing: Launcher Activity
            compliance = 'wrong_timing'
            timing_detail['fallback_used'] = False
        elif is_from_user_interaction:
 #  - 
            compliance = 'yes'
            timing_detail['fallback_used'] = False
        elif not is_in_launcher:
 # Launcher Activity - 
            compliance = 'yes'
            timing_detail['fallback_used'] = False
        elif not is_from_lifecycle:
 #  - 
            compliance = 'yes'
            timing_detail['fallback_used'] = False
        else:
 # Scenariofallback
            compliance = _check_permission_usage_in_call_chain(
                call_graph, call_chains, needed_permission, package_name
            )
            timing_detail['fallback_used'] = True
        
        dict_permissionAPI_complianceTiming['permissionAPI'].append(permission_request_API)
        dict_permissionAPI_complianceTiming['complianceTiming'].append(compliance)
        dict_permissionAPI_complianceTiming['neededPermissions'].append(needed_permission)
        dict_permissionAPI_complianceTiming['timing_details'].append(timing_detail)

    return dict_permissionAPI_complianceTiming

def _check_permission_usage_in_call_chain(call_graph, call_chains, needed_permission, package_name):
    """
    fallback
    API
    """
    all_used_apis_in_all_call_chain = []
    for call_chain in call_chains:
        for API_signature in call_chain:
            used_apis_rows = call_graph[call_graph['srcSignature'] == API_signature]
            for _, used_api_row in used_apis_rows.iterrows():
                used_api = used_api_row['tgtSignature']
                all_used_apis_in_all_call_chain.append(used_api)

    all_used_apis_in_all_call_chain = list(set(all_used_apis_in_all_call_chain))
    actual_needed_permissions = set()

    context_alternative_classes = [
        'AppCompatActivity', 'FragmentActivity', 'Activity',
        'ContextThemeWrapper', 'Service', 'Application',
        'MutableContextWrapper', 'IsolatedContext', 'ContextWrapper',
    ]
    
    for api in all_used_apis_in_all_call_chain:
        api_rows = call_graph[call_graph['tgtSignature'] == api]
        
        if api_rows.empty:
            normalized_api = api
            for context_class in context_alternative_classes:
                normalized_api = normalized_api.replace(context_class, 'Context')
            
            if normalized_api != api:
                api_rows = call_graph[call_graph['tgtSignature'] == normalized_api]

        for _, row in api_rows.iterrows():
            api_requested_permissions = row['RequestedPermissions']
            if pd.isna(api_requested_permissions):
                continue
            api_requested_permissions_list = [p.strip() for p in api_requested_permissions.split(',') if p.strip()]
            for perm in api_requested_permissions_list:
                actual_needed_permissions.add(perm)
    
    if len(actual_needed_permissions) == 0:
        return 'no_needed_permission_found'
    elif needed_permission in actual_needed_permissions:
        return 'yes'
    else:
        return 'wrong_timing'

def find_all_permissions(API_permission_mapping_path):
    API_permission_mapping_df = pd.read_csv(API_permission_mapping_path)
    return list(API_permission_mapping_df['Permission'].unique())

def analyze_permission_overclaim(apk_info_dir, API_permission_mapping_path='data/API_TO_PERMISSION_MAPPING/API31_permission_mapping.csv'):
    """
     DM1 overclaim / overdeclared permissions
    
    Args:
        apk_info_dir: str - APKAndroidManifest.xml, call_graph.csv
        API_permission_mapping_path: str - API
    
    Returns:
        dict - declared_permissions, overdeclared_permissions, call_graph_size
    """
    all_permissions_the_current_mapping_can_cover = find_all_permissions(API_permission_mapping_path)
    normal_permissions = ['android.permission.ACCESS_NETWORK_STATE',
'android.permission.ACCESS_WIFI_STATE',
'android.permission.BLUETOOTH',
'android.permission.BLUETOOTH_ADMIN',
'android.permission.CHANGE_WIFI_STATE',
'android.permission.CHANGE_NETWORK_STATE',
'android.permission.FOREGROUND_SERVICE',
'android.permission.INTERNET',
'android.permission.NFC',
'android.permission.RECEIVE_BOOT_COMPLETED',
'android.permission.SET_WALLPAPER',
'android.permission.SET_WALLPAPER_HINTS',
'android.permission.VIBRATE',
'android.permission.WAKE_LOCK',
'android.permission.REORDER_TASKS',
'android.permission.BLUETOOTH_CONNECT',
'android.permission.WRITE_SETTINGS',
'android.permission.MODIFY_AUDIO_SETTINGS',
'android.permission.USE_BIOMETRIC',
'android.permission.USE_FINGERPRINT',
'android.permission.KILL_BACKGROUND_PROCESSES',
'android.permission.HIDE_OVERLAY_WINDOWS',
'android.permission.MANAGE_ONGOING_CALLS',
'android.permission.MANAGE_OWN_CALLS',
'android.permission.GET_PACKAGE_SIZE',
'android.permission.INSTALL_PACKAGES',
'android.permission.READ_SYNC_SETTINGS',
'android.permission.READ_SYNC_STATS',
'android.permission.USE_FINGERPRINT',
'android.permission.WRITE_SYNC_SETTINGS']

    context_related = ['android.permission.READ_CONTACTS', 'android.permission.READ_EXTERNAL_STORAGE', 'android.permission.READ_CALL_LOG', 'android.permission.CALL_PHONE']
    flowdroid_cannot_extract_apis_to_these_permissions = ['android.permission.CAMERA', 'android.permission.ACCESS_FINE_LOCATION', 'android.permission.ACCESS_COARSE_LOCATION', 'android.permission.WRITE_EXTERNAL_STORAGE',
    'android.permission.RECORD_AUDIO', 'android.permission.READ_PHONE_STATE', 'android.permission.RECORD_AUDIO', 'android.permission.SYSTEM_ALERT_WINDOW', 'android.permission.GET_ACCOUNTS', 'android.permission.READ_PHONE_NUMBERS',
    'android.permission.READ_PRIVILEGED_PHONE_STATE', 'android.permission.ANSWER_PHONE_CALLS', 'android.permission.BATTERY_STATS', 'android.permission.CLEAR_APP_USER_DATA', 'android.permission.DELETE_PACKAGES', 'android.permission.SET_TIME_ZONE',
    'android.permission.UPDATE_APP_OPS_STATS', 'android.permission.DEVICE_POWER', 'android.permission.GET_INTENT_SENDER_INTENT', 'android.permission.WRITE_MEDIA_STORAGE', '']
 # we should exclude the normal permissions, context_related, flowdroid_cannot_extract_apis_to_these_permissions from the all_permissions_the_current_mapping_can_cover
    all_permissions_the_current_mapping_can_cover = [p for p in all_permissions_the_current_mapping_can_cover if p not in normal_permissions and p not in context_related and p not in flowdroid_cannot_extract_apis_to_these_permissions]
    AndroidManifest_path = os.path.join(apk_info_dir, 'AndroidManifest.xml')
    package_name = Utils.get_package_name(apk_info_dir)
    call_graph_path = os.path.join(apk_info_dir, 'call_graph.csv')
    declared_permissions = get_declared_permissions(AndroidManifest_path, package_name)
    declared_permissions_that_the_current_mapping_can_cover = [
        p for p in declared_permissions if p in all_permissions_the_current_mapping_can_cover
    ]
    call_graph = pd.read_csv(call_graph_path, low_memory=False)
    call_graph_size = len(call_graph)
    all_used_apis = call_graph['tgtSignature'].unique().tolist()
    if not os.path.exists(API_permission_mapping_path):
        raise FileNotFoundError(f"APIdoes not exist: {API_permission_mapping_path}")
    API_permission_mapping_df = pd.read_csv(API_permission_mapping_path)

    print(f"\n{'='*60}")
    print(f"DM1 Overclaim:  - {package_name}")
    print(f"{'='*60}\n")
    minimal_required_permissions_set = obtain_minimal_required_permissions(all_used_apis, API_permission_mapping_df)
    permission_overdeclared = check_permission_overdeclared(
        minimal_required_permissions_set, declared_permissions_that_the_current_mapping_can_cover
    )
    overdeclared_permissions = []
    if permission_overdeclared:
        print(f"App {package_name} over-declared permissions")
        for minimal_set_frozen, overdeclared_perms in permission_overdeclared.items():
            minimal_set = set(minimal_set_frozen)
            print(f"  Minimal set that suffices: {minimal_set}")
            print(f"    Over-declared permissions: {overdeclared_perms}")
            overdeclared_permissions.extend(list(overdeclared_perms))
    else:
        print(f"App {package_name} No over-declared permissions")
    overdeclared_permissions = list(set(overdeclared_permissions))
    print(f"\nminimal_required_permissions_set: {minimal_required_permissions_set}")
    print(f"declared_permissions: {declared_permissions}")

    return {
        'declared_permissions': declared_permissions,
        'overdeclared_permissions': overdeclared_permissions,
        'call_graph_size': call_graph_size,
    }

def analyze_permission_request(apk_info_dir, API_permission_mapping_path='data/API_TO_PERMISSION_MAPPING/API31_permission_mapping.csv'):
    """
     DM1 wrong timing
    
    Args:
        apk_info_dir: str - APKAndroidManifest.xml, call_graph.csv
        API_permission_mapping_path: str - API call_graph  manifest
    
    Returns:
        dict - wrong_timing_permissions, timing_empty, timing_yes_count, timing_wrong_count, timing_skipped_due_to_size, call_graph_size
    """
    AndroidManifest_path = os.path.join(apk_info_dir, 'AndroidManifest.xml')
    package_name = Utils.get_package_name(apk_info_dir)
    call_graph_path = os.path.join(apk_info_dir, 'call_graph.csv')
    call_graph = pd.read_csv(call_graph_path, low_memory=False)
    call_graph_size = len(call_graph)
    timing_skipped_due_to_size = False

    dict_permissionAPI_complianceTiming = analyze_permission_request_timing_minimization(
        call_graph, package_name, AndroidManifest_path
    )

    print(f"\n{'='*60}")
    print("DM1 Wrong Timing: ")
    print(f"{'='*60}\n")
    wrong_timing_permissions = []
    timing_empty = False
    timing_yes_count = 0
    timing_wrong_count = 0
    if not dict_permissionAPI_complianceTiming['permissionAPI']:
        print("No permission request API calls found")
        timing_empty = True
    else:
        for i, (api, timing) in enumerate(zip(
            dict_permissionAPI_complianceTiming['permissionAPI'],
            dict_permissionAPI_complianceTiming['complianceTiming']
        ), 1):
            print(f"{i}. Permission request API: {api}")
            if timing == 'yes':
                print(f"   Compliance: ✓ ")
                timing_yes_count += 1
            elif timing == 'no_needed_permission_found':
                print(f"   Compliance: ✗ non-compliant (required permission not found)")
                timing_wrong_count += 1
                needed_permissions = call_graph[call_graph['tgtSignature'] == api]['RequestedPermissions'].unique().tolist()
                if needed_permissions:
                    first_val = needed_permissions[0]
                    if isinstance(first_val, str) and first_val.strip():
                        wrong_timing_permissions.extend([p.strip() for p in first_val.split(',') if p.strip()])
            else:
                print(f"   Compliance: ✗ non-compliant ({timing}")
                timing_wrong_count += 1
                needed_permissions = call_graph[call_graph['tgtSignature'] == api]['RequestedPermissions'].unique().tolist()
                if needed_permissions:
                    first_val = needed_permissions[0]
                    if isinstance(first_val, str) and first_val.strip():
                        wrong_timing_permissions.extend([p.strip() for p in first_val.split(',') if p.strip()])
            print()
    wrong_timing_permissions = list(set(wrong_timing_permissions))

    return {
        'wrong_timing_permissions': wrong_timing_permissions,
        'timing_empty': timing_empty,
        'timing_yes_count': timing_yes_count,
        'timing_wrong_count': timing_wrong_count,
        'timing_skipped_due_to_size': timing_skipped_due_to_size,
        'call_graph_size': call_graph_size,
    }

def analyze_Permission_Control(apk_info_dir, API_permission_mapping_path='data/API_TO_PERMISSION_MAPPING/API31_permission_mapping.csv'):
    """
     DM1 overclaim + wrong timing analyze_DM1_overclaim  analyze_DM1_wrong_timing 
    
    Args:
        apk_info_dir: str - APKAndroidManifest.xml, call_graph.csv
        API_permission_mapping_path: str - API
    
    Returns:
        dict - declared_permissions, overdeclared_permissions, wrong_timing_permissions,
              timing_empty, timing_yes_count, timing_wrong_count, timing_skipped_due_to_size, call_graph_size
    """
    overclaim_result = analyze_permission_overclaim(apk_info_dir, API_permission_mapping_path)
    timing_result = analyze_permission_request(apk_info_dir, API_permission_mapping_path)
    return {
        'declared_permissions': overclaim_result['declared_permissions'],
        'overdeclared_permissions': overclaim_result['overdeclared_permissions'],
        'wrong_timing_permissions': timing_result['wrong_timing_permissions'],
        'timing_empty': timing_result['timing_empty'],
        'timing_yes_count': timing_result['timing_yes_count'],
        'timing_wrong_count': timing_result['timing_wrong_count'],
        'timing_skipped_due_to_size': timing_result['timing_skipped_due_to_size'],
        'call_graph_size': timing_result['call_graph_size'],
    }

if __name__ == '__main__':

    API_permission_mapping_path = 'data/API_TO_PERMISSION_MAPPING/API_to_permissions_mappings/API31_permission_mapping.csv'
    directory = 'data/saved_data/business_braid_f_wallet/'

    _repo = os.path.dirname(os.path.abspath(__file__))
    # Example APK under repo (adjust to your local path)
    apk_path = os.path.join(_repo, 'data', 'downloaded_apks', 'business.braid.f_wallet_120.apk')

    call_graph_path = directory + 'call_graph.csv'
    AndroidManifest_path = directory + 'AndroidManifest.xml'
    package_name = get_package_name(apk_path)
    API_permission_mapping_df = pd.read_csv(API_permission_mapping_path)
    call_graph = pd.read_csv(call_graph_path)
    all_used_apis = call_graph['tgtSignature'].unique().tolist()
    declared_permissions = get_declared_permissions(AndroidManifest_path, package_name)

    analyze_permission_overdeclared(all_used_apis, API_permission_mapping_df, declared_permissions)

    dict_permissionAPI_complianceTiming = analyze_permission_request_timing_minimization(
        call_graph, package_name, AndroidManifest_path
    )
    
 # 
    print("\nPermission request timing results:")
    for i, (api, timing, perm, detail) in enumerate(zip(
        dict_permissionAPI_complianceTiming['permissionAPI'],
        dict_permissionAPI_complianceTiming['complianceTiming'],
        dict_permissionAPI_complianceTiming['neededPermissions'],
        dict_permissionAPI_complianceTiming['timing_details']
    )):
        print(f"\n{i+1}. API: {api}")
        print(f"   : {perm}")
        print(f"   Compliance: {timing}")
        print(f"   Details: {detail}")

    a = 1