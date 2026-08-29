import pandas as pd
import os

def convert_annotations_and_docs_txt_to_csv(dir_path, output_file_path):
    annotations_file_path = os.path.join(dir_path, 'annotations-Mappings.txt')
    docs_file_path = os.path.join(dir_path, 'docs-Mappings.txt')
    df_annotations = convert_annotations_txt_to_csv(annotations_file_path)
    df_docs = convert_docs_txt_to_csv(docs_file_path)
    df_combined = pd.concat([df_annotations, df_docs]).drop_duplicates().reset_index(drop=True)
    df_combined.to_csv(output_file_path, index=False)


def convert_annotations_txt_to_csv(annotations_file_path):
    f = open(annotations_file_path, 'r')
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
    API23_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API23')
    API23_output_file_path = os.path.join(base_dir, 'API23_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API23_dir_path, API23_output_file_path)
    print(f"Converted {API23_dir_path} -> {API23_output_file_path}")

    API24_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API24')
    API24_output_file_path = os.path.join(base_dir, 'API24_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API24_dir_path, API24_output_file_path)
    print(f"Converted {API24_dir_path} -> {API24_output_file_path}")

    API25_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API25')
    API25_output_file_path = os.path.join(base_dir, 'API25_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API25_dir_path, API25_output_file_path)
    print(f"Converted {API25_dir_path} -> {API25_output_file_path}")
    
    API26_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API26')
    API26_output_file_path = os.path.join(base_dir, 'API26_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API26_dir_path, API26_output_file_path)
    print(f"Converted {API26_dir_path} -> {API26_output_file_path}")

    API27_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API27')
    API27_output_file_path = os.path.join(base_dir, 'API27_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API27_dir_path, API27_output_file_path)
    print(f"Converted {API27_dir_path} -> {API27_output_file_path}")

    API28_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API28')
    API28_output_file_path = os.path.join(base_dir, 'API28_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API28_dir_path, API28_output_file_path)
    print(f"Converted {API28_dir_path} -> {API28_output_file_path}")

    API29_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API29')
    API29_output_file_path = os.path.join(base_dir, 'API29_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API29_dir_path, API29_output_file_path)
    print(f"Converted {API29_dir_path} -> {API29_output_file_path}")

    API30_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API30')
    API30_output_file_path = os.path.join(base_dir, 'API30_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API30_dir_path, API30_output_file_path)
    print(f"Converted {API30_dir_path} -> {API30_output_file_path}")

    API31_dir_path = os.path.join(base_dir, 'APER-mapping-master', 'API31')
    API31_output_file_path = os.path.join(base_dir, 'API31_permission_mapping_APER.csv')
    convert_annotations_and_docs_txt_to_csv(API31_dir_path, API31_output_file_path)
    print(f"Converted {API31_dir_path} -> {API31_output_file_path}")

# df = pd.read_csv('API31_permission_mapping.csv')
# f = open('docs-Mappings.txt', 'r')
# lines = f.readlines()
# f.close()

# dict_mapping = {'API': [], 'Permission': [], 'Condition': []}

# for line in lines:
#     line = line.strip()
#     items = line.split(' :: ')
#     if len(items) == 2:
#         api = items[0].strip()
#         permission = items[1].strip()
#         condition = 'single'
#         dict_mapping['API'].append(api)
#         dict_mapping['Permission'].append(permission)
#         dict_mapping['Condition'].append(condition)

#     elif len(items) == 3:
#         api = items[0].strip()
#         permission = items[1].strip()
#         condition = items[2].strip()
#         dict_mapping['API'].append(api)
#         dict_mapping['Permission'].append(permission)
#         dict_mapping['Condition'].append(condition)
#     else:
#         raise ValueError('Wrong format!')

# df_new = pd.DataFrame(dict_mapping)
# df_new = df_new.drop_duplicates()
# # Merge two DataFrames, dedupe
# df_combined = pd.concat([df, df_new]).drop_duplicates().reset_index(drop=True)
# a = 1
# df_combined.to_csv('API31_permission_mapping.csv', index=False)