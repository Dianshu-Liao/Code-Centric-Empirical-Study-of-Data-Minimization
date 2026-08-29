
import csv
import re
import xml.etree.ElementTree as ET
from typing import List, Dict, Tuple, Optional, Set
from pathlib import Path
import os
import sys

import pandas as pd

# Separator between steps in FlowDroid path columns (for split/restore)
TAINT_PATH_SEP = "|||"

class Utils:
    @staticmethod
    def get_package_name_from_AndroidManifest(AndroidManifest_path: str) -> str:
        """
        Extract package name from AndroidManifest.xml.

        Args:
            AndroidManifest_path: Path to AndroidManifest.xml.

        Returns:
            Package name string.
        """
        with open(AndroidManifest_path, 'r', encoding='utf-8') as f:
            manifest_content = f.read()
        package_name = re.search(r'package="([^"]+)"', manifest_content).group(1)
        return package_name


    @staticmethod
    def get_source_to_sink_mapping(flowdroid_xml_path: str) -> List[Dict]:
        """
        Extract source-to-sink mappings from a FlowDroid XML result.

        Args:
            flowdroid_xml_path: Path to FlowDroid XML output.

        Returns:
            List of dicts with keys:
                - sink_api: Sink API signature (MethodSourceSinkDefinition)
                - sink_statement, sink_method
                - source_api, source_statement, source_method
                - access_path: AccessPath info (Value, Type, TaintSubFields, etc.)
        """
        if not os.path.exists(flowdroid_xml_path):
            print(f"Warning: FlowDroid XML not found: {flowdroid_xml_path}")
            return []

        results = []

        try:
            tree = ET.parse(flowdroid_xml_path)
            root = tree.getroot()

            # FlowDroid XML: <DataFlowResults><Results><Result><Sink>...</Sink><Sources>...</Sources></Result>
            for result in root.findall('.//Result'):
                sink_elem = result.find('Sink')
                if sink_elem is None:
                    continue

                # Sink: Statement, Method, MethodSourceSinkDefinition are attributes
                sink_statement = sink_elem.get('Statement', '')
                sink_method = sink_elem.get('Method', '')
                sink_api = sink_elem.get('MethodSourceSinkDefinition', '')

                sink_access_path = None
                sink_access_path_elem = sink_elem.find('AccessPath')
                if sink_access_path_elem is not None:
                    sink_access_path = {
                        'value': sink_access_path_elem.get('Value', ''),
                        'type': sink_access_path_elem.get('Type', ''),
                        'taint_sub_fields': sink_access_path_elem.get('TaintSubFields', 'false').lower() == 'true'
                    }

                sources_elem = result.find('Sources')
                if sources_elem is None:
                    continue

                for source_elem in sources_elem.findall('Source'):
                    source_statement = source_elem.get('Statement', '')
                    source_method = source_elem.get('Method', '')
                    source_api = source_elem.get('MethodSourceSinkDefinition', '')

                    source_access_path = None
                    source_access_path_elem = source_elem.find('AccessPath')
                    if source_access_path_elem is not None:
                        source_access_path = {
                            'value': source_access_path_elem.get('Value', ''),
                            'type': source_access_path_elem.get('Type', ''),
                            'taint_sub_fields': source_access_path_elem.get('TaintSubFields', 'false').lower() == 'true'
                        }

                    # Optional TaintPath: intermediate calls from source to sink
                    taint_path = []
                    taint_path_elem = result.find('TaintPath')
                    if taint_path_elem is not None:
                        for path_element in taint_path_elem.findall('PathElement'):
                            path_info = {
                                'statement': path_element.get('Statement', ''),
                                'method': path_element.get('Method', ''),
                                'source': path_element.get('Source', '')
                            }
                            taint_path.append(path_info)

                    results.append({
                        'sink_api': sink_api,
                        'sink_statement': sink_statement,
                        'sink_method': sink_method,
                        'sink_access_path': sink_access_path,
                        'source_api': source_api,
                        'source_statement': source_statement,
                        'source_method': source_method,
                        'source_access_path': source_access_path,
                        'taint_path': taint_path  # call chain between source and sink
                    })

        except ET.ParseError as e:
            print(f"Error: failed to parse XML: {e}")
            return []
        except Exception as e:
            print(f"Error: reading FlowDroid XML: {e}")
            return []

        return results

    @staticmethod
    def get_sub_directories(base_dir: str) -> List[str]:
        """Return paths of all immediate subdirectories under base_dir."""
        import os
        sub_dirs = []
        for entry in os.scandir(base_dir):
            if entry.is_dir():
                sub_dirs.append(entry.path)
        return sub_dirs


    @staticmethod
    def convert_signature_to_flowdroid_format(signature):
        """
        Convert call-graph tgtSignature to FlowDroid SourcesAndSinks.txt form.

        Input:  ClassName.methodName(paramTypes)returnType
        Example: 'androidx.core.app.CoreComponentFactory.<init>()void'

        Output: <ClassName: ReturnType methodName(ParamTypes)>
        Example: '<androidx.core.app.CoreComponentFactory: void <init>()>'

        Returns:
            FlowDroid-style signature, or None if parsing fails.
        """
        if not signature or '(' not in signature:
            return None

        try:
            # Split class.method from (params)returnType
            last_open_paren = signature.rfind('(')
            if last_open_paren == -1:
                return None

            class_method_part = signature[:last_open_paren]
            last_dot = class_method_part.rfind('.')
            if last_dot == -1:
                return None

            class_name = class_method_part[:last_dot]
            method_name = class_method_part[last_dot + 1:]

            close_paren = signature.find(')', last_open_paren)
            if close_paren == -1:
                return None

            param_types = signature[last_open_paren + 1:close_paren]
            return_type = signature[close_paren + 1:] if close_paren + 1 < len(signature) else 'void'

            if method_name == '<init>':
                method_name = '<init>'

            if param_types:
                formatted_params = param_types
            else:
                formatted_params = ''

            flowdroid_format = f"<{class_name}: {return_type} {method_name}({formatted_params})>"
            return flowdroid_format

        except Exception:
            return None


    @staticmethod
    def get_package_name(apk_info_dir) -> str:
        """
        Read package name from package_name.txt under apk_info_dir.
        apk_info_dir may be str or pathlib.Path.
        """
        package_name_path = Path(apk_info_dir) / 'package_name.txt'
        f = open(package_name_path, 'r')
        package_name = f.read().strip()
        f.close()
        return package_name

    @staticmethod
    def read_apk_dir_names(apk_dir_names_path: str) -> Set[str]:
        """Read APK folder names (one per line; skip blanks and strip)."""
        allowed: Set[str] = set()
        with open(apk_dir_names_path, "r", encoding="utf-8") as f:
            for line in f:
                name = line.strip()
                if name:
                    allowed.add(name)
        return allowed

    @staticmethod
    def filter_dataframe_by_apk_dir_names(
        df_path: str,
        apk_dir_names_path: str,
        apk_column: str = "apk_folder_name",
    ) -> pd.DataFrame:
        """
        Load CSV and apk name list; keep rows whose apk_column value is in the list.

        Args:
            df_path: CSV path.
            apk_dir_names_path: Text file with one folder name per line.
            apk_column: Column name for APK folder (default apk_folder_name).

        Returns:
            Filtered DataFrame.
        """
        allowed = Utils.read_apk_dir_names(apk_dir_names_path)
        df = pd.read_csv(df_path)
        if apk_column not in df.columns:
            raise KeyError(
                f"Column {apk_column!r} not in CSV; columns: {list(df.columns)}"
            )
        return df[df[apk_column].isin(allowed)].copy()

    @staticmethod
    def read_APIs_from_file(file_path: str) -> List[str]:
        """Read API list from a text file (one per line)."""
        APIs = []
        f = open(file_path, 'r')
        lines = f.readlines()
        f.close()
        for line in lines:
            APIs.append(line.strip())
        return APIs

    @staticmethod
    def get_sources_and_sinks_from_file(file_path: str) -> Tuple[List[str], List[str]]:
        source_apis = []
        sink_apis = []
        f = open(file_path, 'r')
        for line in f:
            if line.startswith('%'):
                continue
            api = line.split('->')[0].strip()
            if '_SOURCE_' in line:
                source_apis.append(line.strip())
            elif '_SINK_' in line:
                sink_apis.append(line.strip())
        f.close()
        return source_apis, sink_apis

    @staticmethod
    def _access_path_to_string(access_path_elem: Optional[ET.Element]) -> str:
        """Serialize AccessPath node for CSV columns source_access_path / sink_access_path."""
        if access_path_elem is None:
            return ""
        value = access_path_elem.get("Value", "")
        type_ = access_path_elem.get("Type", "")
        taint = access_path_elem.get("TaintSubFields", "")
        parts = [f"Value={value}", f"Type={type_}", f"TaintSubFields={taint}"]
        fields_elem = access_path_elem.find("Fields")
        if fields_elem is not None:
            for f in fields_elem.findall("Field"):
                fv, ft = f.get("Value", ""), f.get("Type", "")
                parts.append(f"Field({ft})={fv}")
        return "; ".join(parts)

    @staticmethod
    def parse_flowdroid_taint_flows_to_rows(flowdroid_analysis_result_xml_path: Path) -> List[Dict[str, str]]:
        """
        Parse FlowDroid taint XML into rows (one flow per row).
        Keys: flow_id, source_*, sink_*, path_length, taint_path, etc.
        """
        if not flowdroid_analysis_result_xml_path.exists():
            return []
        tree = ET.parse(flowdroid_analysis_result_xml_path)
        root = tree.getroot()
        # Tolerate XML namespaces
        def find_all(parent: ET.Element, tag: str) -> List[ET.Element]:
            if parent is None:
                return []
            local = tag.split("}")[-1] if "}" in tag else tag
            return [c for c in parent if (c.tag.split("}")[-1] if "}" in c.tag else c.tag) == local]

        def find_one(parent: ET.Element, tag: str) -> Optional[ET.Element]:
            if parent is None:
                return None
            for c in parent:
                local = c.tag.split("}")[-1] if "}" in c.tag else c.tag
                if local == tag.split("}")[-1]:
                    return c
            return None

        results_elem = find_one(root, "Results")
        if results_elem is None:
            return []

        rows: List[Dict[str, str]] = []
        flow_id = 0
        for result in find_all(results_elem, "Result"):
            sink_elem = find_one(result, "Sink")
            if sink_elem is None:
                continue
            sink_statement = sink_elem.get("Statement", "")
            sink_method = sink_elem.get("Method", "")
            sink_api = sink_elem.get("MethodSourceSinkDefinition", "")
            sink_ap_elem = find_one(sink_elem, "AccessPath")
            sink_access_path = Utils._access_path_to_string(sink_ap_elem)

            sources_elem = find_one(result, "Sources")
            if sources_elem is None:
                continue
            for source_elem in find_all(sources_elem, "Source"):
                flow_id += 1
                source_statement = source_elem.get("Statement", "")
                source_method = source_elem.get("Method", "")
                source_api = source_elem.get("MethodSourceSinkDefinition", "")
                source_ap_elem = find_one(source_elem, "AccessPath")
                source_access_path = Utils._access_path_to_string(source_ap_elem)

                taint_path_elem = find_one(source_elem, "TaintPath")
                path_parts: List[str] = []
                if taint_path_elem is not None:
                    for pe in find_all(taint_path_elem, "PathElement"):
                        method = pe.get("Method", "")
                        stmt = pe.get("Statement", "")
                        path_parts.append(f"{method}: {stmt}")
                taint_path_str = TAINT_PATH_SEP.join(path_parts)
                path_length = str(len(path_parts))

                rows.append({
                    "flow_id": str(flow_id),
                    "source_api": source_api,
                    "source_method": source_method,
                    "source_statement": source_statement,
                    "source_access_path": source_access_path,
                    "sink_api": sink_api,
                    "sink_method": sink_method,
                    "sink_statement": sink_statement,
                    "sink_access_path": sink_access_path,
                    "path_length": path_length,
                    "taint_path": taint_path_str,
                })
        return rows

    @staticmethod
    def flowdroid_xml_to_csv(
        flowdroid_analysis_result_xml_path: Path,
        output_csv_path: Path,
        encoding: str = "utf-8",
    ) -> List[Dict[str, str]]:
        """
        Parse FlowDroid XML and write all source->sink flows to CSV.
        Uses QUOTE_NONNUMERIC so commas/newlines in cells are quoted.
        Returns the same rows as written.
        """
        rows = Utils.parse_flowdroid_taint_flows_to_rows(flowdroid_analysis_result_xml_path)
        if not rows:
            output_csv_path.parent.mkdir(parents=True, exist_ok=True)
            with open(output_csv_path, "w", newline="", encoding=encoding) as f:
                w = csv.DictWriter(f, fieldnames=[
                    "flow_id", "source_api", "source_method", "source_statement", "source_access_path",
                    "sink_api", "sink_method", "sink_statement", "sink_access_path", "path_length", "taint_path"
                ], quoting=csv.QUOTE_NONNUMERIC)
                w.writeheader()
            return []
        fieldnames = list(rows[0].keys())
        output_csv_path.parent.mkdir(parents=True, exist_ok=True)
        with open(output_csv_path, "w", newline="", encoding=encoding) as f:
            w = csv.DictWriter(f, fieldnames=fieldnames, quoting=csv.QUOTE_NONNUMERIC)
            w.writeheader()
            w.writerows(rows)
        return rows

    @staticmethod
    def read_flowdroid_taint_analysis_results_xml(flowdroid_analysis_result_xml_path: Path) -> List[Dict[str, str]]:
        """
        Same as parse_flowdroid_taint_flows_to_rows; kept for compatibility.
        Prefer flowdroid_xml_to_csv when writing CSV.
        """
        return Utils.parse_flowdroid_taint_flows_to_rows(flowdroid_analysis_result_xml_path)

if __name__ == '__main__':
    if len(sys.argv) < 2:
        print("Usage: python utils.py <flowdroid_taint_analysis_result.xml>")
        sys.exit(1)
    flowdroid_analysis_result_xml_path = Path(sys.argv[1])
    rows = Utils.parse_flowdroid_taint_flows_to_rows(flowdroid_analysis_result_xml_path)
    print(f"Total flows: {len(rows)}")
    csv_path = flowdroid_analysis_result_xml_path.parent / "flowdroid_flows.csv"
    Utils.flowdroid_xml_to_csv(flowdroid_analysis_result_xml_path, csv_path)
    print(f"Written: {csv_path}")
