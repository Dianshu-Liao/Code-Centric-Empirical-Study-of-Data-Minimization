

import os
import sys
import pandas as pd
import tqdm
from collections import Counter
from pathlib import Path
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from utils import Utils
from RTM import check_retention_APIs

# Default results dir: <repo>/results (relative to this script)
DEFAULT_DATA_RESULTS_DIR = str(Path(__file__).resolve().parent.parent / 'results')


def _analyze_one(sub_dir: str, cg_path: str, package_name: str):
    """Analyze one APK; return row dict or None on error."""
    result = check_retention_APIs(cg_path, package_name)
    apk_folder_name = os.path.basename(os.fspath(sub_dir).rstrip(os.sep))
    src_list = result.get('src_signatures_cleanup') or []
    tgt_list = result.get('tgt_signatures_cleanup') or []
    cleanup_list = result.get('cleanup_apis') or []
    return {
        'apk_folder_name': apk_folder_name,
        'package_name': package_name,
        'call_graph_size': result.get('call_graph_size', 0),
        'compliance': result.get('status', ''),
        'src_signatures_cleanup': '|||'.join(src_list),
        'tgt_signatures_cleanup': '|||'.join(tgt_list),
        'cleanup_apis_count': result.get('cleanup_apis_count', 0),
        'reason': result.get('reason', ''),
    }, cleanup_list


def run_data_retention_batch(data_results_dir: str, output_csv_path: str = None):

    if output_csv_path is None:
        output_dir = os.path.join(os.path.dirname(__file__), 'statistic_results')
        os.makedirs(output_dir, exist_ok=True)
        output_csv_path = os.path.join(output_dir, 'data_retention_analysis_results.csv')

    sub_dirs = Utils.get_sub_directories(data_results_dir)

    # Only subdirs with non-empty call_graph.csv
    tasks = []
    for sub_dir in sub_dirs:
        cg_path = os.path.join(sub_dir, 'call_graph.csv')
        if not os.path.exists(cg_path) or os.path.getsize(cg_path) == 0:
            continue
        package_name = Utils.get_package_name(sub_dir)
        tasks.append((sub_dir, cg_path, package_name))

    rows = []
    api_counter = Counter()

    for sub_dir, cg_path, pkg in tqdm.tqdm(tasks, desc='DM8'):
        try:
            print(f"Analyzing {sub_dir}...")
            row, apis = _analyze_one(sub_dir, cg_path, pkg)
        except Exception as e:
            apk_folder_name = os.path.basename(os.path.abspath(sub_dir).rstrip(os.sep))
            row = {
                'apk_folder_name': apk_folder_name,
                'package_name': pkg or '',
                'call_graph_size': 0,
                'compliance': 'error',
                'src_signatures_cleanup': '',
                'tgt_signatures_cleanup': '',
                'cleanup_apis_count': 0,
                'reason': str(e)[:200],
            }
            apis = []
        if row is not None:
            rows.append(row)
            for api in apis:
                api_counter[api] += 1

    rows.sort(key=lambda r: (r['apk_folder_name'], r['package_name']))
    total = len(rows)
    complies = sum(1 for r in rows if r['compliance'] == 'Complies')
    does_not_comply = total - complies
    compliance_rate = (complies / total * 100) if total else 0.0

    df = pd.DataFrame(rows)
    df.to_csv(output_csv_path, index=False)

    return {
        'total': total,
        'complies': complies,
        'does_not_comply': does_not_comply,
        'compliance_rate': compliance_rate,
        'rows': rows,
        'api_counter': api_counter,
        'output_csv_path': output_csv_path,
    }


def main():
    _root = Path(__file__).resolve().parent.parent
    data_results_dir = str(_root / 'results')
    out_dir = _root / 'statistic_experiment/statistic_results'
    out_dir.mkdir(parents=True, exist_ok=True)
    output_csv_path = str(out_dir / 'data_retention_analysis_results.csv')
    if out_dir.exists():
        print(f"Output dir exists: {out_dir}")
    stats = run_data_retention_batch(data_results_dir, output_csv_path)

    print()
    print('========== DM8 stats ==========')
    print('APKs analyzed: %d' % stats['total'])
    print('Complies: %d' % stats['complies'])
    print('Does not comply: %d' % stats['does_not_comply'])
    print('Compliance rate: %.2f%%' % stats['compliance_rate'])
    print('Written: %s' % stats['output_csv_path'])


if __name__ == '__main__':
    main()
