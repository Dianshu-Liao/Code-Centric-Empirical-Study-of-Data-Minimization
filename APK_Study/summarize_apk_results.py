#!/usr/bin/env python3
import csv
from collections import Counter
from pathlib import Path
ROOT=Path(__file__).resolve().parent
DATA=ROOT/'statistic_experiment/statistic_results'
def load(name):
    with (DATA/name).open(newline='',encoding='utf-8-sig') as h:return list(csv.DictReader(h))
def integer(x): return int(float(x or 0))
sets={}
r=load('overclaim_results.csv'); sets['PDM']={x['apk_folder_name'] for x in r if integer(x['overdeclared_permissions_count'])>0}; assert (len(sets['PDM']),sum(integer(x['overdeclared_permissions_count']) for x in r))==(1952,3497)
r=load('wrong_timing_results.csv'); sets['PRM']={x['apk_folder_name'] for x in r if integer(x['wrong_timing_permissions_count'])>0}; assert len(sets['PRM'])==744
r=load('data_acquisition_results.csv'); sets['DAM']={x['apk_folder_name'] for x in r if integer(x['list1_apis_count'])+integer(x['list2_apis_count'])>0}; assert (len(sets['DAM']),sum(integer(x['list1_apis_count'])+integer(x['list2_apis_count']) for x in r))==(215,246)
r=load('data_transmission_source_to_sink_flows.csv'); complete=[x for x in r if x['source_api'].strip()]; sets['DTM']={x['apk_folder_name'] for x in complete}; assert (len(sets['DTM']),len(complete))==(846,2316)
r=load('analysis_logAPIs_results.csv'); sets['DLM']={x['apk_folder_name'] for x in r}; assert (len(sets['DLM']),len(r))==(700,3010)
r=load('analysis_backup_explicitly_configuration.csv'); assert len(r)==9875; sets['DBM']={x['apk_folder_name'] for x in r if x['backup_status']=='Does not comply'}; assert len(sets['DBM'])==5472; assert sum(x['backup_scenario']=='2' for x in r)==4345
r=load('keystore_usage.csv'); sets['KSM']={Path(x['apk_dir']).name for x in r}; assert (len(sets['KSM']),len(r))==(129,227)
r=load('biometric_auth_usage.csv'); sets['BHM']={Path(x['apk_dir']).name for x in r}; assert (len(sets['BHM']),len(r))==(56,113)
r=load('encryption_related_apis_usage.csv'); sets['DIM']={x['apk_folder_name'] for x in r}; assert (len(sets['DIM']),len(r))==(134,318)
r=load('data_retention_analysis_results.csv'); sets['RTM']={x['apk_folder_name'] for x in r if integer(x['cleanup_apis_count'])>0}; assert (len(sets['RTM']),sum(integer(x['cleanup_apis_count']) for x in r))==(566,1172)
union=set().union(*sets.values()); assert len(union)==7548
print('Indicator APKs: '+', '.join(f'{k}={len(v):,}' for k,v in sets.items()))
print('Union: 7,548/9,875 (76.44%)')
print('DTM note: 2,317 exported rows; one row lacks source_api, leaving 2,316 complete flows.')
print('DBM note: backup_status=Does not comply yields 5,472 APKs and is used in the 7,548 union.')
print('The separate paper statement 4,577 unrestricted-backup apps is not exactly reproducible from this frozen CSV; scenario 2 contains 4,345.')
