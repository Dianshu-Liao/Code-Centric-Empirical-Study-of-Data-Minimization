import os
import re
from collections import Counter


def _read_text(file_path: str):
    if not os.path.exists(file_path):
        return None
    try:
        with open(file_path, 'r', encoding='utf-8', errors='ignore') as f:
            return f.read()
    except Exception:
        return None


def _extract_int_by_key(text: str, key: str):
    if not text:
        return None
    # Typical quoted form
    m = re.search(rf'{re.escape(key)}\s*=\s*"(\d+)"', text)
    if m:
        return int(m.group(1))
    # Unquoted or single-quoted
    m = re.search(rf'{re.escape(key)}\s*=\s*[\'"]?(\d+)[\'"]?', text)
    if m:
        return int(m.group(1))
    return None


def extract_target_sdk_version(android_manifest_path: str):
    """
    Extract targetSdkVersion from AndroidManifest.xml.
    Prefer android:targetSdkVersion on uses-sdk.
    """
    text = _read_text(android_manifest_path)
    return _extract_int_by_key(text, 'android:targetSdkVersion')


def extract_best_sdk_version(sub_dir: str):
    """
    Resolve SDK version by priority:
    1) targetSDKversion.txt
    2) AndroidManifest.xml android:targetSdkVersion
    3) AndroidManifest.xml android:compileSdkVersion
    4) AndroidManifest.xml platformBuildVersionCode
    Returns: (version, source)
    """
    # 1) targetSDKversion.txt
    target_sdk_txt = os.path.join(sub_dir, 'targetSDKversion.txt')
    txt = _read_text(target_sdk_txt)
    if txt:
        m = re.search(r'(\d+)', txt.strip())
        if m:
            return int(m.group(1)), 'targetSDKversion.txt'

    # 2-4) Manifest
    android_manifest_path = os.path.join(sub_dir, 'AndroidManifest.xml')
    manifest_text = _read_text(android_manifest_path)
    if not manifest_text:
        print(f'File not found: {android_manifest_path}')
        return None, None

    v = _extract_int_by_key(manifest_text, 'android:targetSdkVersion')
    if v is not None:
        return v, 'manifest:targetSdkVersion'
    else:
        print(f'targetSdkVersion not found: {android_manifest_path}')

    v = _extract_int_by_key(manifest_text, 'android:compileSdkVersion')
    if v is not None:
        return v, 'manifest:compileSdkVersion'

    v = _extract_int_by_key(manifest_text, 'platformBuildVersionCode')
    if v is not None:
        return v, 'manifest:platformBuildVersionCode'

    return None, None


def main():
    sub_dirs = []
    apk_list_path = 'apk_folder_name_list.txt'
    if not os.path.exists(apk_list_path):
        print(f'File not found: {apk_list_path}')
        return

    with open(apk_list_path, 'r', encoding='utf-8', errors='ignore') as f:
        lines = f.readlines()

    for line in lines:
        name = line.strip()
        if name:
            sub_dirs.append(os.path.join('results', name))

    all_target_versions = []
    source_counter = Counter()
    analyzed_apks = 0

    for sub_dir in sub_dirs:
        call_graph_path = os.path.join(sub_dir, 'call_graph.csv')
        if not os.path.exists(call_graph_path):
            print(f'File not found: {call_graph_path}')
            continue
        if os.path.getsize(call_graph_path) == 0:
            continue

        analyzed_apks += 1
        target_sdk, source = extract_best_sdk_version(sub_dir)
        if target_sdk is not None:
            all_target_versions.append(target_sdk)
            source_counter[source] += 1
        else:
            print(f'targetSdkVersion not found: {sub_dir}')

    counter = Counter(all_target_versions)
    total_with_target = sum(counter.values())

    print('=' * 80)
    print('targetSdkVersion statistics')
    print('=' * 80)
    print(f'APK directories listed: {len(sub_dirs)}')
    print(f'APKs passing call_graph validity filter: {analyzed_apks}')
    print(f'APKs with extracted targetSdkVersion: {total_with_target}')
    print('-' * 80)

    if total_with_target == 0:
        print('No targetSdkVersion values extracted.')
        return

    # Ascending by version for readability
    for version in sorted(counter.keys()):
        count = counter[version]
        pct = count / total_with_target * 100
        print(f'targetSdkVersion={version}: {count} ({pct:.2f}%)')

    print('-' * 80)
    print('Source distribution:')
    for source, count in source_counter.most_common():
        pct = count / total_with_target * 100
        print(f'{source}: {count} ({pct:.2f}%)')

    print('=' * 80)


if __name__ == '__main__':
    main()
