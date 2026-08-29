import pandas as pd
import os

def convert_framework_and_sdk_map_to_csv(framework_map_file_path, sdk_map_file_path, output_file_path):

    df_framework = convert_docs_txt_to_csv(framework_map_file_path)
    df_sdk = convert_docs_txt_to_csv(sdk_map_file_path)
    df_combined = pd.concat([df_framework, df_sdk]).drop_duplicates().reset_index(drop=True)
    df_combined = df_combined.drop_duplicates()
    df_combined.to_csv(output_file_path, index=False)



def convert_docs_txt_to_csv(docs_file_path):
    f = open(docs_file_path, 'r')
    lines = f.readlines()
    f.close()
    dict_mapping = {'API': [], 'Permission': [], 'Condition': []}
    for line in lines:
        line = line.strip()
        items = line.split(' :: ')
        if len(items) == 2:
            api = items[0].strip()
            permission = items[1].strip()
            condition = 'single'
            dict_mapping['API'].append(api)
            dict_mapping['Permission'].append(permission)
            dict_mapping['Condition'].append(condition)
    df = pd.DataFrame(dict_mapping)
    df = df.drop_duplicates()
    return df

if __name__ == '__main__':
    base_dir = os.path.dirname(os.path.abspath(__file__))
    ax_root = os.path.join(base_dir, 'axplorer-master')
    API25_framework_map_path = os.path.join(ax_root, 'api-25', 'framework-map-25.txt')
    API25_sdk_map_path = os.path.join(ax_root, 'api-25', 'sdk-map-25.txt')
    API25_output_file_path = os.path.join(base_dir, 'API25_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API25_framework_map_path, API25_sdk_map_path, API25_output_file_path)
    print(f"Converted {API25_framework_map_path} and {API25_sdk_map_path} -> {API25_output_file_path}")



    API24_framework_map_path = os.path.join(ax_root, 'api-24', 'framework-map-24.txt')
    API24_sdk_map_path = os.path.join(ax_root, 'api-24', 'sdk-map-24.txt')
    API24_output_file_path = os.path.join(base_dir, 'API24_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API24_framework_map_path, API24_sdk_map_path, API24_output_file_path)
    print(f"Converted {API24_framework_map_path} and {API24_sdk_map_path} -> {API24_output_file_path}")

    API23_framework_map_path = os.path.join(ax_root, 'api-23', 'framework-map-23.txt')
    API23_sdk_map_path = os.path.join(ax_root, 'api-23', 'sdk-map-23.txt')
    API23_output_file_path = os.path.join(base_dir, 'API23_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API23_framework_map_path, API23_sdk_map_path, API23_output_file_path)
    print(f"Converted {API23_framework_map_path} and {API23_sdk_map_path} -> {API23_output_file_path}")

    API22_framework_map_path = os.path.join(ax_root, 'api-22', 'framework-map-22.txt')
    API22_sdk_map_path = os.path.join(ax_root, 'api-22', 'sdk-map-22.txt')
    API22_output_file_path = os.path.join(base_dir, 'API22_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API22_framework_map_path, API22_sdk_map_path, API22_output_file_path)
    print(f"Converted {API22_framework_map_path} and {API22_sdk_map_path} -> {API22_output_file_path}")

    API21_framework_map_path = os.path.join(ax_root, 'api-21', 'framework-map-21.txt')
    API21_sdk_map_path = os.path.join(ax_root, 'api-21', 'sdk-map-21.txt')
    API21_output_file_path = os.path.join(base_dir, 'API21_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API21_framework_map_path, API21_sdk_map_path, API21_output_file_path)
    print(f"Converted {API21_framework_map_path} and {API21_sdk_map_path} -> {API21_output_file_path}")



    API19_framework_map_path = os.path.join(ax_root, 'api-19', 'framework-map-19.txt')
    API19_sdk_map_path = os.path.join(ax_root, 'api-19', 'sdk-map-19.txt')
    API19_output_file_path = os.path.join(base_dir, 'API19_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API19_framework_map_path, API19_sdk_map_path, API19_output_file_path)
    print(f"Converted {API19_framework_map_path} and {API19_sdk_map_path} -> {API19_output_file_path}")

    API18_framework_map_path = os.path.join(ax_root, 'api-18', 'framework-map-18.txt')
    API18_sdk_map_path = os.path.join(ax_root, 'api-18', 'sdk-map-18.txt')
    API18_output_file_path = os.path.join(base_dir, 'API18_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API18_framework_map_path, API18_sdk_map_path, API18_output_file_path)
    print(f"Converted {API18_framework_map_path} and {API18_sdk_map_path} -> {API18_output_file_path}")

    API17_framework_map_path = os.path.join(ax_root, 'api-17', 'framework-map-17.txt')
    API17_sdk_map_path = os.path.join(ax_root, 'api-17', 'sdk-map-17.txt')
    API17_output_file_path = os.path.join(base_dir, 'API17_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API17_framework_map_path, API17_sdk_map_path, API17_output_file_path)
    print(f"Converted {API17_framework_map_path} and {API17_sdk_map_path} -> {API17_output_file_path}")

    API16_framework_map_path = os.path.join(ax_root, 'api-16', 'framework-map-16.txt')
    API16_sdk_map_path = os.path.join(ax_root, 'api-16', 'sdk-map-16.txt')
    API16_output_file_path = os.path.join(base_dir, 'API16_permission_mapping_axplorer.csv')
    convert_framework_and_sdk_map_to_csv(API16_framework_map_path, API16_sdk_map_path, API16_output_file_path)
    print(f"Converted {API16_framework_map_path} and {API16_sdk_map_path} -> {API16_output_file_path}")

