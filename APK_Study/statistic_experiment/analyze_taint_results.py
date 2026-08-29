import sys
from pathlib import Path

# Add project root so we can import utils (script lives under statistic_experiment/, utils at repo root)
_project_root = Path(__file__).resolve().parent.parent
if str(_project_root) not in sys.path:
    sys.path.insert(0, str(_project_root))

from utils import Utils
import tqdm
import re
def check_if_flowdroid_analysis_result_txt_success_executed(flowdroid_analysis_result_txt_path: Path) -> bool:
    f = open(flowdroid_analysis_result_txt_path, 'r')
    content = f.read()
    f.close()
    
    # if ' - Found xxx leaks from xxx sources' in the content, return True. This is a pattern, it shouldn't be xxx, it should be a number.
    if re.search(r' - Found (\d+) leaks from (\d+) sources', content):
        return True
    else:
        return False



if __name__ == '__main__':
    _root = Path(__file__).resolve().parent.parent
    results_dir = _root / 'results'
    apk_dirs = [d for d in results_dir.iterdir() if d.is_dir()]
    all_txt_files_num = 0
    all_xml_files_num = 0
    all_txt_files_success_execution_num = 0

    for apk_dir in tqdm.tqdm(apk_dirs):
        flowdroid_analysis_result_xml_path = apk_dir / 'flowdroid_taint_analysis_result.xml'
        flowdroid_analysis_result_txt_path = apk_dir / 'flowdroid_taint_analysis_result.txt'
        if flowdroid_analysis_result_txt_path.exists():
            all_txt_files_num += 1
        else:
            continue

        if check_if_flowdroid_analysis_result_txt_success_executed(flowdroid_analysis_result_txt_path):
            all_txt_files_success_execution_num += 1

        if flowdroid_analysis_result_xml_path.exists():
            rows = Utils.parse_flowdroid_taint_flows_to_rows(flowdroid_analysis_result_xml_path)
            print(f"{len(rows)} flows total")
            # Optional CSV export
            csv_path = apk_dir / "flowdroid_flows.csv"
            Utils.flowdroid_xml_to_csv(flowdroid_analysis_result_xml_path, csv_path)
            print(f"Written: {csv_path}")
            all_xml_files_num += 1
    print(f"all_txt_files_num: {all_txt_files_num}")
    print(f"all_xml_files_num: {all_xml_files_num}")
    print(f"all_txt_files_success_execution_num: {all_txt_files_success_execution_num}")
