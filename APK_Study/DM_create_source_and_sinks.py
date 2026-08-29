import tqdm
import os
import pandas as pd
from utils import Utils
import tqdm
def create_source_and_sinks(data_results_dir):
    for sub_dir in tqdm.tqdm(Utils.get_sub_directories(data_results_dir)):
        if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
            continue
        if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
            continue
        if not os.path.exists(os.path.join(sub_dir, 'third_party_APIs_for_send_to_server.txt')):
            continue
        package_name = Utils.get_package_name(sub_dir)
        try:
            call_graph = pd.read_csv(os.path.join(sub_dir, 'call_graph.csv'), low_memory=False)
        except pd.errors.ParserError as e:
            print(f"Skip (CSV parse failed): {sub_dir} - {e}")
            continue
        source_apis, sink_apis = Utils.get_sources_and_sinks_from_file('SourcesAndSinks.txt')

        biometric_data_source_apis = Utils.read_APIs_from_file(os.path.join(sub_dir, 'biometric_data_source_apis.txt'))
        local_storage_apis = Utils.read_APIs_from_file(os.path.join(sub_dir, 'local_storage_apis.txt'))
        log_apis = Utils.read_APIs_from_file(os.path.join(sub_dir, 'log_apis.txt'))
        shared_prefs_storage_apis = Utils.read_APIs_from_file(os.path.join(sub_dir, 'shared_prefs_storage_apis.txt'))
        third_party_APIs_for_send_to_server = Utils.read_APIs_from_file(os.path.join(sub_dir, 'third_party_APIs_for_send_to_server.txt'))
        sensitive_data_source_apis = Utils.read_APIs_from_file(os.path.join(sub_dir, 'sensitive_data_source_apis.txt'))

        added_sink_apis = list(set(local_storage_apis + log_apis + shared_prefs_storage_apis + third_party_APIs_for_send_to_server))
        added_source_apis = list(set(biometric_data_source_apis + sensitive_data_source_apis))
        for api in added_sink_apis:
            api_formatted = Utils.convert_signature_to_flowdroid_format(api) + ' -> _SINK_'
            sink_apis.append(api_formatted)
        for api in added_source_apis:
            api_formatted = Utils.convert_signature_to_flowdroid_format(api) + ' -> _SOURCE_'
            source_apis.append(api_formatted)
        sink_apis = list(set(sink_apis))
        source_apis = list(set(source_apis))
        f = open(os.path.join(sub_dir, 'source_and_sinks.txt'), 'w')
        for api in source_apis:
            f.write(api + '\n')
        for api in sink_apis:
            f.write(api + '\n')

        f.close()

# def create_command_script(data_results_dir):
#     command_template = "timeout 600 java -Xms2g -Xmx8g -XX:+UseG1GC -XX:MaxGCPauseMillis=500 -XX:TieredStopAtLevel=1 -jar soot-infoflow-cmd/target/soot-infoflow-cmd-jar-with-dependencies.jar -a {app_path} -p {platforms} -o {output_xml_path} -s {source_and_sinks_path} > {output_log_path} 2>&1"
#     commands = ''
#     
#     valid_dirs = []
#     for sub_dir in Utils.get_sub_directories(data_results_dir):
#         if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
#             continue
#         if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
#             continue
#         valid_dirs.append(sub_dir)
#     
#     total = len(valid_dirs)
#     for idx, sub_dir in enumerate(valid_dirs, 1):
#         apk_name = sub_dir.split('/')[-1]
#         app_path = '../../data/downloaded_apks/' + apk_name + '.apk'
#         platforms = '../platforms'
#         output_xml_path = '../results/' + apk_name + '/flowdroid_taint_analysis_result.xml'
#         source_and_sinks_path = '../results/' + apk_name + '/source_and_sinks.txt'
#         output_log_path = '../results/' + apk_name + '/flowdroid_taint_analysis_result.txt'
#         
#         progress_echo = f'echo "[{idx}/{total}] Analyzing: {apk_name}"'
#         command = command_template.format(app_path=app_path, platforms=platforms, output_xml_path=output_xml_path, source_and_sinks_path=source_and_sinks_path, output_log_path=output_log_path)
#         commands += progress_echo + '\n' + command + '\n'
#     
#     with open('command_script.sh', 'w') as f:
#         f.write(commands)


def create_command_script(data_results_dir, command_script_path):
    # JVM: G1GC + TieredStopAtLevel=1 to avoid JIT crashes, PreTouch to reduce runtime stalls
    # command_template = "timeout -k 10 600 java -Xms4g -Xmx12g -XX:+UseG1GC -XX:MaxGCPauseMillis=500 -XX:TieredStopAtLevel=1 -XX:+AlwaysPreTouch -jar soot-infoflow-cmd/target/soot-infoflow-cmd-jar-with-dependencies.jar -ne --pathreconstructionmode NONE -a {app_path} -p {platforms} -o {output_xml_path} -s {source_and_sinks_path} > {output_log_path} 2>&1"
    command_template = "timeout -k 10 600 java -Xms4g -Xmx12g -jar soot-infoflow-cmd/target/soot-infoflow-cmd-jar-with-dependencies.jar -ne --pathreconstructionmode NONE -a {app_path} -p {platforms} -o {output_xml_path} -s {source_and_sinks_path} > {output_log_path} 2>&1"

    commands = ""
    
    valid_dirs = []
    for sub_dir in Utils.get_sub_directories(data_results_dir):
        if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
            continue
        if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
            continue
        if os.path.exists(os.path.join(sub_dir, 'flowdroid_taint_analysis_result.txt')):
            continue
        valid_dirs.append(sub_dir)
    
    total = len(valid_dirs)
    for idx, sub_dir in enumerate(valid_dirs, 1):
        apk_name = sub_dir.split('/')[-1]
        app_path = '../../data/downloaded_apks/' + apk_name + '.apk'
        platforms = '../platforms'
        output_xml_path = '../results/' + apk_name + '/flowdroid_taint_analysis_result.xml'
        source_and_sinks_path = '../results/' + apk_name + '/source_and_sinks.txt'
        output_log_path = '../results/' + apk_name + '/flowdroid_taint_analysis_result.txt'
        
        command = command_template.format(app_path=app_path, platforms=platforms, output_xml_path=output_xml_path, source_and_sinks_path=source_and_sinks_path, output_log_path=output_log_path)
        commands += command + '\n'
    with open(command_script_path, 'w') as f:
        f.write(commands)

def main():
    data_results_dir = 'results'
    # create_source_and_sinks(data_results_dir)
    create_command_script(data_results_dir, 'FlowDroid-2.14/command_script.sh')

if __name__ == '__main__':
    main()
