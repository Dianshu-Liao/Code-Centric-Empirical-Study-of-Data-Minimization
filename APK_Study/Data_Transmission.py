import pandas as pd
import re
import os
from utils import Utils
import tqdm
from filter_transmission_APIs import is_API_send_data_to_server

# Same helper as Utils.convert_signature_to_flowdroid_format (kept as local name for brevity).
convert_signature_to_flowdroid_format = Utils.convert_signature_to_flowdroid_format


def is_obfuscated_api(signature):
    """
    Heuristic: whether a call-graph API signature looks obfuscated or compiler-generated.

    Treats as obfuscated/synthetic when:
    - Signature contains non-ASCII (Unicode obfuscation).
    - Android desugar prefix ``j$.`` (e.g. ``j$.util.*``).
    - Kotlin coroutine synthetic ``_COROUTINE.*``.
    - Anonymous inner-class style ``$1``, ``$2`` before ``.`` or ``(``.
    - Short class/method names with digits, single-letter types, etc. (ProGuard-style).

    Args:
        signature: Call-graph style string, e.g. ``Z0.a.hashCode()int``.

    Returns:
        True if the signature should be filtered out as obfuscated/synthetic.
    """
    if not signature or '.' not in signature:
        return False

    # Non-ASCII signatures (non-Latin identifiers / exotic Unicode).
    if any(ord(c) > 127 for c in signature):
        return True

    # Android desugar: j$.util.*, j$.lang.*, etc.
    if signature.startswith('j$.'):
        return True

    # Kotlin coroutine synthetic classes
    if signature.startswith('_COROUTINE.'):
        return True

    # Anonymous inner class: ClassName$1, ClassName$2 (not Outer$Inner only)
    if '$' in signature:
        if re.search(r'\$\d+[\.\(]', signature):
            return True

    # Parse ``class...method(params`` from last '('; return type may follow ')'.
    method_start_idx = signature.rfind('(')
    if method_start_idx == -1:
        # No '(' — use first segment as class name (short obfuscated package part).
        class_name = signature.split('.')[0]
        if len(class_name) <= 3 and any(char.isdigit() for char in class_name):
            return True
        if len(class_name) == 1:
            return True
        if re.match(r'^[A-Za-z]\d+$', class_name):
            return True
        return False

    method_signature_part = signature[:method_start_idx]
    last_dot_idx = method_signature_part.rfind('.')
    if last_dot_idx == -1:
        return False

    method_name = method_signature_part[last_dot_idx + 1:]
    class_part = method_signature_part[:last_dot_idx]
    # Simple name may be Outer$Inner
    class_name = class_part.split('.')[-1] if '.' in class_part else class_part

    # Single-letter class (often obfuscated)
    if len(class_name) == 1:
        return True

    # Two-letter all-alpha (ProGuard-style short names)
    if len(class_name) == 2 and class_name.isalpha():
        return True

    # Short name with digits (e.g. Z0, A1OKAD)
    if len(class_name) <= 6 and any(char.isdigit() for char in class_name):
        return True

    # Letter + digits only (e.g. u2, D2)
    if re.match(r'^[A-Za-z]\d+$', class_name):
        return True

    # Any path segment looks obfuscated (nested short names)
    class_parts = re.split(r'[.$]', class_part)
    for part in class_parts:
        if len(part) == 1:
            return True
        if len(part) == 2 and part.isalpha():
            return True
        if len(part) <= 6 and any(char.isdigit() for char in part):
            return True
        if re.match(r'^[A-Za-z]\d+$', part):
            return True

    is_system_class = (
        signature.startswith('android.')
        or signature.startswith('java.')
        or signature.startswith('javax.')
    )

    # Single-char method names (except <init>/<clinit> markers): often obfuscated on app code.
    if len(method_name) == 1 and method_name not in ['<', '>']:
        if is_system_class:
            legitimate_single_char_methods = {'d', 'e', 'i', 'v', 'w'}  # Log.d, Log.e, ...
            if method_name not in legitimate_single_char_methods:
                return True
        else:
            return True

    # Short method names with digits on non-framework classes
    if not is_system_class and len(method_name) <= 8 and any(c.isdigit() for c in method_name):
        return True

    # Synthetic bridge-style names
    if method_name and all(c in 'JjIi' for c in method_name):
        return True

    return False

def retrieve_third_party_APIs(call_graph, package_name):
    """
    Keep callee APIs (tgtSignature) that look like third-party / non-framework code.

    Excludes:
    - App package prefix ``package_name``
    - ``android.*``, ``kotlin.*``, ``java.*``, ``javax.*``, ``androidx.*``, ``kotlinx.*``
    - ``dummyMainClass.*`` (FlowDroid synthetic)
    - ``com.android.*`` except ``com.android.volley.*`` (Volley allowed as third-party)
    - Obfuscated-looking signatures (see ``is_obfuscated_api``)
    - Constructors ``<init>`` and class initializers ``<clinit>``

    Args:
        call_graph: DataFrame with column ``tgtSignature`` (and ``srcSignature`` unused here).
        package_name: Application package prefix to exclude.

    Returns:
        Filtered DataFrame of third-party rows.
    """
    third_party_APIs = call_graph[~call_graph['tgtSignature'].str.startswith(package_name)]
    third_party_APIs = third_party_APIs[~third_party_APIs['tgtSignature'].str.startswith('android.')]
    third_party_APIs = third_party_APIs[~third_party_APIs['tgtSignature'].str.startswith('kotlin.')]
    third_party_APIs = third_party_APIs[~third_party_APIs['tgtSignature'].str.startswith('java.')]
    third_party_APIs = third_party_APIs[~third_party_APIs['tgtSignature'].str.startswith('javax.')]
    third_party_APIs = third_party_APIs[~third_party_APIs['tgtSignature'].str.startswith('androidx.')]
    third_party_APIs = third_party_APIs[~third_party_APIs['tgtSignature'].str.startswith('kotlinx.')]
    third_party_APIs = third_party_APIs[~third_party_APIs['tgtSignature'].str.startswith('dummyMainClass.')]
    if len(third_party_APIs) == 0:
        return third_party_APIs
    # Drop com.android.* except com.android.volley.* (keep Volley as third-party).
    com_android_mask = third_party_APIs['tgtSignature'].str.startswith('com.android.')
    volley_mask = third_party_APIs['tgtSignature'].str.startswith('com.android.volley.')
    third_party_APIs = third_party_APIs[~(com_android_mask & ~volley_mask)]
    if len(third_party_APIs) == 0:
        return third_party_APIs
    obfuscated_mask = third_party_APIs['tgtSignature'].apply(is_obfuscated_api)
    third_party_APIs = third_party_APIs[~obfuscated_mask]
    
    if len(third_party_APIs) == 0:
        return third_party_APIs

    def is_constructor_or_clinit(signature):
        """True if method name before '(' is <init> or <clinit>."""
        if not signature or '.' not in signature or '(' not in signature:
            return False

        open_paren = signature.rfind('(')
        if open_paren == -1:
            return False

        method_part = signature[:open_paren]
        last_dot = method_part.rfind('.')
        if last_dot == -1:
            return False

        method_name = signature[last_dot + 1:open_paren]
        return method_name == '<init>' or method_name == '<clinit>'

    constructor_clinit_mask = third_party_APIs['tgtSignature'].apply(is_constructor_or_clinit)
    third_party_APIs = third_party_APIs[~constructor_clinit_mask]
    
    return third_party_APIs

def generate_sources_and_sinks_file(third_party_apis, pii_sources, output_path):
    """
    Write a FlowDroid ``SourcesAndSinks.txt``: PII lines as _SOURCE_, third-party APIs as _SINK_.
    """
    with open(output_path, 'w', encoding='utf-8') as f:
        for source in pii_sources:
            if source.startswith('<') and source.endswith('>'):
                f.write(f"{source} -> _SOURCE_\n")
            else:
                converted = convert_signature_to_flowdroid_format(source)
                if converted:
                    f.write(f"{converted} -> _SOURCE_\n")

        f.write("\n")

        for api in third_party_apis:
            converted = convert_signature_to_flowdroid_format(api)
            if converted:
                f.write(f"{converted} -> _SINK_\n")

def read_source_file(source_file_path):
    """
    Read PII source API lines from a FlowDroid-style source file (e.g. merged Sources.txt).

    Expected line forms:
    - ``<Class: Ret method(...)> -> _SOURCE_``
    - Same with optional permission suffix before ``-> _SOURCE_``.

    Returns:
        List of API signature strings in angle-bracket FlowDroid form.
    """
    pii_sources = []
    try:
        with open(source_file_path, 'r', encoding='utf-8') as f:
            for line in f:
                line = line.strip()
                if not line or line.startswith('#'):
                    continue

                if ' -> _SOURCE_' in line:
                    line = line.replace(' -> _SOURCE_', '')
                else:
                    continue

                last_gt = line.rfind('>')
                if last_gt != -1:
                    api_signature = line[:last_gt + 1]
                    if api_signature.startswith('<') and api_signature.endswith('>'):
                        pii_sources.append(api_signature)
                    else:
                        if api_signature.startswith('<<'):
                            api_signature = api_signature[1:]
                            if api_signature.startswith('<') and api_signature.endswith('>'):
                                pii_sources.append(api_signature)
                else:
                    continue
    except FileNotFoundError:
        print(f"Warning: file {source_file_path} does not exist")
    except Exception as e:
        print(f"Error reading file: {e}")
    
    return pii_sources

def analyze_DM3_data_transmission(apk_info_dir):
    """
    DM3: find FlowDroid flows where PII sources reach third-party sink APIs.

    Expects under ``apk_info_dir``: ``call_graph.csv``, ``SourcesAndSinks.txt`` (PII sources),
    ``flowdroid_taint_analysis_result.xml``.

    Returns:
        dict with ``flows_to_third_party`` and ``third_party_apis``.
    """
    package_name = Utils.get_package_name(apk_info_dir)

    call_graph_path = os.path.join(apk_info_dir, 'call_graph.csv')
    try:
        call_graph = pd.read_csv(call_graph_path, low_memory=False)
    except pd.errors.ParserError as e:
        print(f"Skip (CSV parse failed): {apk_info_dir} - {e}")
        return {'flows_to_third_party': [], 'third_party_apis': []}
    third_party_APIs = retrieve_third_party_APIs(call_graph, package_name)['tgtSignature'].unique().tolist()
    source_and_sink_txt_path = os.path.join(apk_info_dir, 'SourcesAndSinks.txt')
    pii_sources = read_source_file(source_and_sink_txt_path)
    sink_APIs = []
    for api in third_party_APIs:
        converted = convert_signature_to_flowdroid_format(api)
        if converted:
            sink_APIs.append(converted)
    sink_APIs = list(set(sink_APIs))

    flowdroid_xml_path = os.path.join(apk_info_dir, 'flowdroid_taint_analysis_result.xml')
    source_to_sink_mapping = Utils.get_source_to_sink_mapping(flowdroid_xml_path)

    pii_sources_set = set(pii_sources)
    sink_APIs_set = set(sink_APIs)

    filtered_mappings = []
    for flow in source_to_sink_mapping:
        source_api = flow.get('source_api', '')
        sink_api = flow.get('sink_api', '')

        if source_api in pii_sources_set and sink_api in sink_APIs_set:
            filtered_mappings.append(flow)

    if filtered_mappings:
        for i, flow in enumerate(filtered_mappings[:], 1):
            print(f"\n{i}. Source API: {flow['source_api']}")
            print(f"   Sink API: {flow['sink_api']}")
            if flow.get('taint_path'):
                print(f"   Taint path length: {len(flow['taint_path'])}")
    else:
        print("\nNo matching flows (PII source -> third-party API sink)")

    return {
        'flows_to_third_party': filtered_mappings,
        'third_party_apis': third_party_APIs
    }

all_third_party_APIs_for_send_to_server = []

def obtain_third_party_APIs_for_send_to_server(apk_info_dir):
    """
    Collect third-party APIs that match server-send heuristics (see ``is_API_send_data_to_server``)
    and append to module-level list; also write ``third_party_APIs_for_send_to_server.txt``.
    """
    package_name_path = apk_info_dir + '/package_name.txt'
    f = open(package_name_path, 'r')
    package_name = f.read().strip()
    f.close()

    call_graph_path = os.path.join(apk_info_dir, 'call_graph.csv')
    try:
        call_graph = pd.read_csv(call_graph_path, low_memory=False)
    except pd.errors.ParserError as e:
        print(f"Skip (CSV parse failed): {apk_info_dir} - {e}")
        return
    third_party_APIs = retrieve_third_party_APIs(call_graph, package_name)['tgtSignature'].unique().tolist()
    third_party_APIs_for_send_to_server = []
    for api in third_party_APIs:
        if is_API_send_data_to_server(api):
            third_party_APIs_for_send_to_server.append(api)
    all_third_party_APIs_for_send_to_server.extend(third_party_APIs_for_send_to_server)
    third_party_APIs_for_send_to_server = list(set(third_party_APIs_for_send_to_server))

    f = open(apk_info_dir + '/third_party_APIs_for_send_to_server.txt', 'w', encoding='utf-8')
    for api in third_party_APIs_for_send_to_server:
        f.write(f"{api}\n")
    f.close()

if __name__ == '__main__':

    data_results_dir = 'results'
    all_sub_dirs = Utils.get_sub_directories(data_results_dir)
    for sub_dir in tqdm.tqdm(all_sub_dirs):
        if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
            continue
        
 # if the call_graph.csv is empty, skip
        if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
            continue

        obtain_third_party_APIs_for_send_to_server(sub_dir)

 # all_third_party_APIs_for_send_to_server = list(set(all_third_party_APIs_for_send_to_server))
 # print(len(all_third_party_APIs_for_send_to_server))
 # # package_name = 'net.osmtracker'
 # # package_name = 'org.privacymatters.safespace'
 # package_name = 'com.dimtion.shaarlier'
 #
 #
 # call_graph_path = 'data/saved_data/' + package_name.replace('.', '_') + '/call_graph.csv'
 #
 # call_graph = pd.read_csv(call_graph_path)
 # third_party_APIs = retrieve_third_party_APIs(call_graph, package_name)['tgtSignature'].unique().tolist()
 #
 # # PII sources (extend as needed)
 # pii_sources = read_source_file('Sources.txt')
 #
 # # Write SourcesAndSinks.txt
 # output_path = 'data/saved_data/' + package_name.replace('.', '_') + '/SourcesAndSinks.txt'
 # generate_sources_and_sinks_file(third_party_APIs, pii_sources, output_path)
 # print(f"WroteSourcesAndSinks.txt: {output_path}")
 # print(f"count {len(pii_sources)} PII sources")
 # print(f"count {len(third_party_APIs)} API sinks")

 # dict_subdir_source_sink_mapping = {'sub_dir': [], 'source_api': [], 'sink_api': []}
 # all_third_party_libraries_cleaned_path = 'data/empirical_analysis_for_Fdroid/DM3_all_third_party_libraries_cleaned.txt'
 # all_third_party_libraries_cleaned = set()
 # with open(all_third_party_libraries_cleaned_path, 'r', encoding='utf-8') as f:
 #     for line in f:
 #         line = line.strip()
 #         if not line or line.startswith('#'):
 #             continue
 #         third_party_library = convert_signature_to_flowdroid_format(line)
 #         all_third_party_libraries_cleaned.add(third_party_library)
 # all_third_party_libraries_cleaned = list(all_third_party_libraries_cleaned)
 #
 # all_third_party_libraries = set()
 # saved_data_dir = 'data/saved_data/'
 # all_sub_dirs = Utils.get_sub_directories(saved_data_dir)
 # for sub_dir in tqdm.tqdm(all_sub_dirs):
 #
 #     if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
 #         continue
 #     print(f"Analyzing {sub_dir}")
 #     print(f"{'=' * 60}")
 #     results = analyze_DM3_data_transmission(sub_dir)
 #
 #     third_party_apis = results['third_party_apis']
 #     all_third_party_libraries.update(third_party_apis)
 # #     flows_to_third_party = results['flows_to_third_party']
 # #     for flow in flows_to_third_party:
 # #
 # #         source_api = flow['source_api']
 # #         sink_api = flow['sink_api']
 # #         if sink_api in all_third_party_libraries_cleaned:
 # #             dict_subdir_source_sink_mapping['sub_dir'].append(sub_dir)
 # #             dict_subdir_source_sink_mapping['source_api'].append(source_api)
 # #             dict_subdir_source_sink_mapping['sink_api'].append(sink_api)
 # # df_subdir_source_sink_mapping = pd.DataFrame(dict_subdir_source_sink_mapping)
 # # df_subdir_source_sink_mapping = df_subdir_source_sink_mapping.drop_duplicates()
 # # df_subdir_source_sink_mapping.to_csv('data/empirical_analysis_for_Fdroid/DM3_subdir_source_sink_mapping.csv', index=False)
 #
 # # f = open('data/empirical_analysis_for_Fdroid/DM3_all_third_party_libraries.txt', 'w', encoding='utf-8')
 # # for api in all_third_party_libraries:
 # #     f.write(f"{api}\n")
 # # f.close()

 # APIs_send_to_external_path = 'data/empirical_analysis_for_Fdroid/APIs_send_to_external.txt'
 # APIs_send_to_external = set()
 # with open(APIs_send_to_external_path, 'r', encoding='utf-8') as f:
 #     for line in f:
 #         line = line.strip()
 #         if not line or line.startswith('#'):
 #             continue
 #         APIs_send_to_external.add(line)
 # APIs_send_to_external = list(set(APIs_send_to_external))
 # df_subdir_source_sink_mapping = pd.read_csv('data/empirical_analysis_for_Fdroid/DM3_subdir_source_sink_mapping.csv')

 # #sinkAPIs_send_to_external
 # # APIs_send_to_externalAPIFlowDroid)
 # APIs_send_to_external_flowdroid = set()
 # for api in APIs_send_to_external:
 # # APIs_send_to_external.txt: ClassName: ReturnType methodName(ParamTypes)
 # # : <ClassName: ReturnType methodName(ParamTypes)>
 #     if api.startswith('<') and api.endswith('>'):
 # # FlowDroid
 #         APIs_send_to_external_flowdroid.add(api)
 #     else:
 # # : ClassName: ReturnType methodName(ParamTypes)
 # # : <ClassName: ReturnType methodName(ParamTypes)>
 #         if ': ' in api and '(' in api:
 # # 
 #             flowdroid_format = f"<{api}>"
 #             APIs_send_to_external_flowdroid.add(flowdroid_format)
 #         else:
 # # convert_signature_to_flowdroid_format
 #             flowdroid_format = convert_signature_to_flowdroid_format(api)
 #             if flowdroid_format:
 #                 APIs_send_to_external_flowdroid.add(flowdroid_format)
    
 # # sink_apiAPIs_send_to_external_flowdroid
 # df_subdir_source_sink_mapping = df_subdir_source_sink_mapping[
 #     df_subdir_source_sink_mapping['sink_api'].isin(APIs_send_to_external_flowdroid)
 # ]
    
 # # drop rows that ['source_api'] and ['sink_api'] are both duplicated
 # # df_subdir_source_sink_mapping = df_subdir_source_sink_mapping.drop_duplicates(subset=['source_api', 'sink_api'])
 # df_subdir_source_sink_mapping.to_csv('data/empirical_analysis_for_Fdroid/DM3_subdir_source_sink_mapping_for_analysis.csv', index=False)
 # # all_sources = df_subdir_source_sink_mapping['source_api'].unique().tolist()
 # # all_sinks = df_subdir_source_sink_mapping['sink_api'].unique().tolist()
 # # for sink in all_sinks:
 # #     print(sink)