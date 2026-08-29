import os
import pandas as pd


def union_two_csv_files(csv_file1, csv_file2, output_csv_path):
    df1 = pd.read_csv(csv_file1)
    df2 = pd.read_csv(csv_file2)
    df = pd.concat([df1, df2])
    df = df.drop_duplicates()
    os.makedirs(os.path.dirname(output_csv_path), exist_ok=True)
    df.to_csv(output_csv_path, index=False)


if __name__ == '__main__':
    base_dir = os.path.dirname(os.path.abspath(__file__))
    out_dir = os.path.join(base_dir, 'API_to_permissions_mappings')

    axplorer_25_csv_path = os.path.join(base_dir, 'API25_permission_mapping_axplorer.csv')
    APER_25_csv_path = os.path.join(base_dir, 'API25_permission_mapping_APER.csv')
    output_csv_path = os.path.join(out_dir, 'API25_permission_mapping.csv')
    union_two_csv_files(axplorer_25_csv_path, APER_25_csv_path, output_csv_path)

    axplorer_24_csv_path = os.path.join(base_dir, 'API24_permission_mapping_axplorer.csv')
    APER_24_csv_path = os.path.join(base_dir, 'API24_permission_mapping_APER.csv')
    output_csv_path = os.path.join(out_dir, 'API24_permission_mapping.csv')
    union_two_csv_files(axplorer_24_csv_path, APER_24_csv_path, output_csv_path)

    axplorer_23_csv_path = os.path.join(base_dir, 'API23_permission_mapping_axplorer.csv')
    APER_23_csv_path = os.path.join(base_dir, 'API23_permission_mapping_APER.csv')
    output_csv_path = os.path.join(out_dir, 'API23_permission_mapping.csv')
    union_two_csv_files(axplorer_23_csv_path, APER_23_csv_path, output_csv_path)

    axplorer_22_csv_path = os.path.join(base_dir, 'API22_permission_mapping_axplorer.csv')
    APER_22_csv_path = os.path.join(base_dir, 'API22_permission_mapping_APER.csv')
    output_csv_path = os.path.join(out_dir, 'API22_permission_mapping.csv')
    union_two_csv_files(axplorer_22_csv_path, APER_22_csv_path, output_csv_path)
