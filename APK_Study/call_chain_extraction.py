import pandas as pd


def find_trigger_call_chain(call_graph, package_names, source_signature, visited=None):
    """
    Backward walk: all in-package chains that can reach source_signature.
    Recurse from source_signature to callers; keep only methods under any prefix in package_names.
    """
    if visited is None:
        visited = set()

    # Cycle avoidance
    if source_signature in visited:
        return []

    visited.add(source_signature)
    chains = []

    # Rows where someone calls source_signature
    rows = call_graph[call_graph['tgtSignature'] == source_signature]

    if rows.empty:
        # Chain start
        if check_if_signature_is_in_packages(source_signature, package_names):
            return [[source_signature]]
        return []

    for _, row in rows.iterrows():
        caller = row['srcSignature']
        # In-package callers only
        if check_if_signature_is_in_packages(caller, package_names):
            sub_chains = find_trigger_call_chain(call_graph, package_names, caller, visited.copy())

            if sub_chains:
                for sub_chain in sub_chains:
                    chains.append(sub_chain + [source_signature])
            else:
                chains.append([caller, source_signature])

    return chains

def find_usage_call_chain(call_graph, package_names, source_signature, visited=None, max_depth=5):
    """
    Forward walk: downstream in-package chains from source_signature.
    """
    if visited is None:
        visited = set()

    if source_signature in visited or max_depth <= 0:
        return []

    visited.add(source_signature)
    chains = []

    # Rows where source_signature is the caller
    rows = call_graph[call_graph['srcSignature'] == source_signature]

    if rows.empty:
        if check_if_signature_is_in_packages(source_signature, package_names):
            return [[source_signature]]
        return []

    for _, row in rows.iterrows():
        callee = row['tgtSignature']
        if check_if_signature_is_in_packages(callee, package_names):
            sub_chains = find_usage_call_chain(call_graph, package_names, callee, visited.copy(), max_depth-1)

            if sub_chains:
                for sub_chain in sub_chains:
                    chains.append([source_signature] + sub_chain)
            else:
                chains.append([source_signature, callee])

    return chains

def check_if_signature_is_in_package(signature, package_name):
    return signature.startswith('<' + package_name + '.')

def check_if_signature_is_in_packages(signature, package_names):
    """Whether signature belongs to any package in the list."""
    for package_name in package_names:
        if signature.startswith(package_name + '.'):
            return True
    return False

def find_package_function_in_chain(call_graph, target_signature, package_names, max_depth=10, visited=None):
    """
    Walk backward to the first function whose signature is under package_names.
    If target_signature is already in-package, return it; else walk callers.
    """
    if visited is None:
        visited = set()

    if max_depth <= 0 or target_signature in visited:
        return None

    visited.add(target_signature)

    if check_if_signature_is_in_packages(target_signature, package_names):
        return target_signature

    rows = call_graph[call_graph['tgtSignature'] == target_signature]

    if rows.empty:
        return None

    for _, row in rows.iterrows():
        caller = row['srcSignature']
        result = find_package_function_in_chain(call_graph, caller, package_names, max_depth-1, visited.copy())
        if result is not None:
            return result

    return None

def analyze_call_chain_sensitive_apis(call_chain, call_graph, sensitive_apis):
    """
    Sensitive APIs along one call chain.

    Returns:
        set of sensitive APIs hit in this chain.
    """
    sensitive_apis_in_chain = set()

    for method_signature in call_chain:
        method_calls = call_graph[call_graph['srcSignature'] == method_signature]

        for _, row in method_calls.iterrows():
            tgt_signature = row['tgtSignature']
            if tgt_signature in sensitive_apis:
                sensitive_apis_in_chain.add(tgt_signature)

    return sensitive_apis_in_chain

def extract_call_chain(call_graph, API_signatures, package_names=None):




    call_graph_of_target_API = call_graph[call_graph['tgtSignature'].isin(API_signatures)]

    if len(call_graph_of_target_API) == 0:
        return


    all_call_chains = []
    sensitive_api_info = []
    skip_no_package_count = 0  # skip when no in-package anchor (avoid log spam)
    trace_count = 0  # traced chains (limit printed lines)

    for index, row in call_graph_of_target_API.iterrows():
        source_signature = row['srcSignature']
        target_signature = row['tgtSignature']


        actual_source = find_package_function_in_chain(call_graph, source_signature, package_names)

        if actual_source is None:
            skip_no_package_count += 1
            if skip_no_package_count <= 3:
                print(f"No in-package function in chain, skip: {source_signature}")
            continue

        if actual_source != source_signature:
            trace_count += 1
            if trace_count <= 2:
                print(f"Traced chain: {source_signature} -> {actual_source}")
            source_signature = actual_source

        trigger_chains = find_trigger_call_chain(call_graph, package_names, source_signature)

        usage_chains = find_usage_call_chain(call_graph, package_names, source_signature)

        current_chains = []
        for trigger in trigger_chains:
            current_chains.append(trigger)
        for usage in usage_chains:
            current_chains.append(usage)

        # No forward/back in-package chain: still use current source as single-node chain for DM1 (launcher/lifecycle/UI)
        if not current_chains:
            current_chains.append([source_signature])

        for chain in current_chains:
            all_call_chains.append(chain)

    if skip_no_package_count > 3:
        print(f"No in-package function in chain; skipped total {skip_no_package_count} rows")
    if trace_count > 2:
        print(f"Traced chains total {trace_count} (showing first 2)")

    unique_chains = []
    seen_chains = set()
    chain_to_info = {}

    for i, chain in enumerate(all_call_chains):
        chain_tuple = tuple(chain)
        if chain_tuple not in seen_chains:
            seen_chains.add(chain_tuple)
            unique_chains.append(chain)
            chain_to_info[chain_tuple] = []

    return unique_chains


if __name__ == '__main__':

    call_graph_file = 'data/saved_data/net_osmtracker/call_graph.csv'
    API_signatures = ['androidx.core.app.ActivityCompat.requestPermissions(android.app.Activity,java.lang.String[],int)void']
    package_names = ['net.osmtracker']

    call_graph = pd.read_csv(call_graph_file)
    call_chains = extract_call_chain(call_graph, API_signatures, package_names)



