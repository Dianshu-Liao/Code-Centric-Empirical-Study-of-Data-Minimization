import pandas as pd
import re
import os
import xml.etree.ElementTree as ET
import tqdm
from pathlib import Path
from utils import Utils

# # slide
# DATA_NEEDING_CLEANUP_PATTERNS = [
# # 
#     r'cache', r'Cache', r'LruCache', r'DiskLruCache', r'MemoryCache',
# # 
#     r'temp', r'Temporary', r'tmp', r'',
# # 
#     r'expire', r'Expired', r'expiry', r'TTL', r'ttl', r'',
# # 
#     r'log', r'Log', r'',
# ]

# # API
# CACHE_STORAGE_APIS = [
# # Android LruCache
#     'android.util.LruCache.put(java.lang.Object,java.lang.Object)java.lang.Object',
#     'androidx.collection.LruCache.put(java.lang.Object,java.lang.Object)java.lang.Object',
    
# # DiskLruCache (OkHttp)
#     'okhttp3.internal.cache.DiskLruCache.Editor.commit()void',
#     'okhttp3.internal.cache.DiskLruCache.Editor.set(int,java.lang.String)okhttp3.internal.cache.DiskLruCache$Editor',
    
# # Cache
#     'java.util.Map.put(java.lang.Object,java.lang.Object)java.lang.Object',
#     'java.util.HashMap.put(java.lang.Object,java.lang.Object)java.lang.Object',
#     'java.util.concurrent.ConcurrentHashMap.put(java.lang.Object,java.lang.Object)java.lang.Object',
    
# # 
#     'java.io.FileOutputStream.write(byte[])void',
#     'java.io.FileWriter.write(java.lang.String)void',
# ]

# # SourcesFlowDroidsources
# # APIvaluekey
# CACHE_SOURCE_APIS = [
# # LruCache.put()
#     'android.util.LruCache.put(java.lang.Object,java.lang.Object)java.lang.Object',
#     'androidx.collection.LruCache.put(java.lang.Object,java.lang.Object)java.lang.Object',
    
# # Map.put()
#     'java.util.Map.put(java.lang.Object,java.lang.Object)java.lang.Object',
#     'java.util.HashMap.put(java.lang.Object,java.lang.Object)java.lang.Object',
#     'java.util.concurrent.ConcurrentHashMap.put(java.lang.Object,java.lang.Object)java.lang.Object',
    
# # DiskLruCache.Editor.set()
#     'okhttp3.internal.cache.DiskLruCache.Editor.set(int,java.lang.String)okhttp3.internal.cache.DiskLruCache$Editor',
# ]

# # SinksFlowDroidsinks
# # APIkeyObject
# CLEANUP_SINK_APIS = [
# # key
#     'java.util.Map.remove(java.lang.Object)java.lang.Object',
#     'java.util.HashMap.remove(java.lang.Object)java.lang.Object',
#     'java.util.concurrent.ConcurrentHashMap.remove(java.lang.Object)java.lang.Object',
#     'android.util.LruCache.remove(java.lang.Object)java.lang.Object',
#     'androidx.collection.LruCache.remove(java.lang.Object)java.lang.Object',
    
# # 
#     'java.util.Collection.remove(java.lang.Object)boolean',
#     'java.util.Set.remove(java.lang.Object)boolean',
#     'java.util.List.remove(java.lang.Object)boolean',
#     'java.util.ArrayList.remove(java.lang.Object)boolean',
    
# # removeIfPredicate
#     'java.util.Collection.removeIf(java.util.function.Predicate)boolean',
#     'java.util.Set.removeIf(java.util.function.Predicate)boolean',
#     'java.util.List.removeIf(java.util.function.Predicate)boolean',
#     'java.util.ArrayList.removeIf(java.util.function.Predicate)boolean',
# ]

# # API
# # API
# CLEANUP_METHOD_APIS = [
# # 
#     'android.util.LruCache.evictAll()void',
#     'androidx.collection.LruCache.evictAll()void',
#     'okhttp3.internal.cache.DiskLruCache.evictAll()void',
#     'java.util.Map.clear()void',
#     'java.util.HashMap.clear()void',
#     'java.util.concurrent.ConcurrentHashMap.clear()void',
#     'java.util.Collection.clear()void',
#     'java.util.List.clear()void',
#     'java.util.ArrayList.clear()void',
    
# # 
#     'java.io.File.delete()boolean',
#     'java.io.File.deleteOnExit()void',
#     'java.nio.file.Files.delete(java.nio.file.Path)void',
#     'java.nio.file.Files.deleteIfExists(java.nio.file.Path)boolean',
# ]

# # 
# CLEANUP_METHOD_PATTERNS = [
#     r'\.evictAll\(',
#     r'\.clear\(',
#     r'\.delete\(',
#     r'\.remove\(',
#     r'\.removeIf\(',
#     r'\.removeExpired\(',
#     r'\.cleanup\(',
#     r'\.removeOld\(',
#     r'\.purge\(',
# ]

# # API
# # API
# EXPIRATION_MECHANISM_APIS = [
# # Guava Cache
#     'com.google.common.cache.CacheBuilder.expireAfterWrite(long,java.util.concurrent.TimeUnit)com.google.common.cache.CacheBuilder',
#     'com.google.common.cache.CacheBuilder.expireAfterAccess(long,java.util.concurrent.TimeUnit)com.google.common.cache.CacheBuilder',
    
# # Caffeine Cache
#     'com.github.benmanes.caffeine.cache.Caffeine.expireAfterWrite(java.time.Duration)com.github.benmanes.caffeine.cache.Caffeine',
#     'com.github.benmanes.caffeine.cache.Caffeine.expireAfterAccess(java.time.Duration)com.github.benmanes.caffeine.cache.Caffeine',
    
# # 
# # call graph
# ]

# # API
# EXPIRATION_MECHANISM_PATTERNS = [
# # 
#     r'\.setExpiryTime\(',
#     r'\.setTTL\(',
#     r'\.setExpireAfter\(',
#     r'\.setMaxAge\(',
#     r'\.setExpiration\(',
#     r'\.expireAfter\(',
#     r'\.expireAfterWrite\(',
#     r'\.expireAfterAccess\(',
#     r'\.setTimeToLive\(',
#     r'\.setTimeToIdle\(',
#     r'\.withExpiration\(',
# ]

# # API
# LOG_APIS = [
#     'android.util.Log.v(java.lang.String,java.lang.String)int',
#     'android.util.Log.d(java.lang.String,java.lang.String)int',
#     'android.util.Log.i(java.lang.String,java.lang.String)int',
#     'android.util.Log.w(java.lang.String,java.lang.String)int',
#     'android.util.Log.e(java.lang.String,java.lang.String)int',
#     'android.util.Log.wtf(java.lang.String,java.lang.String)int',
# ]

# # API
# TEMPORARY_FILE_APIS = [
#     'android.content.Context.getCacheDir()java.io.File',
#     'android.content.Context.getExternalCacheDir()java.io.File',
#     'java.io.File.createTempFile(java.lang.String,java.lang.String)java.io.File',
#     'java.io.File.createTempFile(java.lang.String,java.lang.String,java.io.File)java.io.File',
# ]

# def find_cache_operations(call_graph_path, package_name):
#     """
#     
    
#     Args:
#         call_graph_path: str - CSV
#         package_name: str - App
    
#     Returns:
#         pd.DataFrame - 
#     """
#     call_graph = pd.read_csv(call_graph_path)
    
# # App
#     app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
# # API
#     cache_operations = []
#     for api in CACHE_STORAGE_APIS:
# # startswithAPI
#         matches = app_code[app_code['tgtSignature'].str.startswith(api.split('(')[0], na=False)]
#         if not matches.empty:
#             cache_operations.append(matches)
    
#     if cache_operations:
#         return pd.concat(cache_operations)
#     return pd.DataFrame()

# def find_cleanup_methods(call_graph_path, package_name):
#     """
#     
    
#     Args:
#         call_graph_path: str - CSV
#         package_name: str - App
    
#     Returns:
#         pd.DataFrame - 
#     """
#     call_graph = pd.read_csv(call_graph_path)
    
# # App
#     app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
# # 
#     cleanup_methods = []
#     for pattern in CLEANUP_METHOD_PATTERNS:
#         matches = app_code[app_code['tgtSignature'].str.contains(pattern, na=False, regex=True)]
#         if not matches.empty:
#             cleanup_methods.append(matches)
    
#     if cleanup_methods:
#         return pd.concat(cleanup_methods)
#     return pd.DataFrame()

# def find_expiration_mechanisms(call_graph_path, package_name):
#     """
#     TTL
    
#     
#     1. EXPIRATION_MECHANISM_APISAPI
#     2. setExpiryTime, setTTL
    
#     Args:
#         call_graph_path: str - CSV
#         package_name: str - App
    
#     Returns:
#         pd.DataFrame - API
#     """
#     call_graph = pd.read_csv(call_graph_path)
    
# # App
#     app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
#     expiration_methods = []
    
# # 1APIGuava Cache, Caffeine Cache
#     for api in EXPIRATION_MECHANISM_APIS:
# # startswithAPI
#         api_prefix = api.split('(')[0]
#         matches = app_code[app_code['tgtSignature'].str.startswith(api_prefix, na=False)]
#         if not matches.empty:
#             expiration_methods.append(matches)
    
# # 2
#     for pattern in EXPIRATION_MECHANISM_PATTERNS:
#         matches = app_code[app_code['tgtSignature'].str.contains(pattern, na=False, regex=True)]
#         if not matches.empty:
#             expiration_methods.append(matches)
    
#     if expiration_methods:
# # 
#         result = pd.concat(expiration_methods)
#         return result.drop_duplicates()
#     return pd.DataFrame()

# def find_log_operations(call_graph_path, package_name):
#     """
#     
    
#     Args:
#         call_graph_path: str - CSV
#         package_name: str - App
    
#     Returns:
#         pd.DataFrame - 
#     """
#     call_graph = pd.read_csv(call_graph_path)
    
# # App
#     app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
# # API
#     log_operations = []
#     for api in LOG_APIS:
#         matches = app_code[app_code['tgtSignature'].str.startswith(api.split('(')[0], na=False)]
#         if not matches.empty:
#             log_operations.append(matches)
    
#     if log_operations:
#         return pd.concat(log_operations)
#     return pd.DataFrame()

# def find_temporary_file_operations(call_graph_path, package_name):
#     """
#     
    
#     Args:
#         call_graph_path: str - CSV
#         package_name: str - App
    
#     Returns:
#         pd.DataFrame - 
#     """
#     call_graph = pd.read_csv(call_graph_path)
    
# # App
#     app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
# # API
#     temp_file_operations = []
#     for api in TEMPORARY_FILE_APIS:
#         matches = app_code[app_code['tgtSignature'].str.startswith(api.split('(')[0], na=False)]
#         if not matches.empty:
#             temp_file_operations.append(matches)
    
#     if temp_file_operations:
#         return pd.concat(temp_file_operations)
#     return pd.DataFrame()

# def add_cache_sources_and_cleanup_sinks_to_sources_and_sinks(output_path):
#     """
#     APISourcesAndSinks.txtsources
#     APIsinks
    
#     
#     1. SourcesAndSinks.txtsourcessinks
#     2. CACHE_SOURCE_APISAPIFlowDroidsources
#     3. CLEANUP_SINK_APISFlowDroidsinks
#     4. 
    
#     FlowDroid
#     - APIremove(key) → 
#     - API → 
    
#     Args:
#         output_path: str - SourcesAndSinks.txt
#     """
#     from DM3_data_transmission import convert_signature_to_flowdroid_format
    
# # SourcesAndSinks.txt
#     existing_sources = []
#     existing_sinks = []
    
#     if os.path.exists(output_path):
#         with open(output_path, 'r', encoding='utf-8') as f:
#             for line in f:
#                 line = line.strip()
#                 if not line or line.startswith('#'):
#                     continue
#                 if ' -> _SOURCE_' in line:
#                     source = line.replace(' -> _SOURCE_', '').strip()
#                     if source.startswith('<') and source.endswith('>'):
#                         existing_sources.append(source)
#                 elif ' -> _SINK_' in line:
#                     sink = line.replace(' -> _SINK_', '').strip()
#                     if sink.startswith('<') and sink.endswith('>'):
#                         existing_sinks.append(sink)
    
# # sourcesFlowDroid
#     cache_sources_flowdroid = []
#     for api in CACHE_SOURCE_APIS:
#         converted = convert_signature_to_flowdroid_format(api)
#         if converted:
#             cache_sources_flowdroid.append(converted)
    
# # sinksFlowDroid
#     cleanup_sinks_flowdroid = []
#     for api in CLEANUP_SINK_APIS:
#         converted = convert_signature_to_flowdroid_format(api)
#         if converted:
#             cleanup_sinks_flowdroid.append(converted)
    
# # 
#     all_sources = list(set(existing_sources + cache_sources_flowdroid))
#     all_sinks = list(set(existing_sinks + cleanup_sinks_flowdroid))
    
# # 
#     with open(output_path, 'w', encoding='utf-8') as f:
# # sources
#         for source in sorted(all_sources):
#             f.write(f"{source} -> _SOURCE_\n")
        
# # 
#         if all_sources:
#             f.write("\n")
        
# # sinks
#         for sink in sorted(all_sinks):
#             f.write(f"{sink} -> _SINK_\n")
    
#     print(f"SourcesAndSinks.txt: {output_path}")
#     print(f" {len(all_sources)} sources {len(cache_sources_flowdroid)} sources")
#     print(f" {len(all_sinks)} sinks {len(cleanup_sinks_flowdroid)} sinks")

# def analyze_flowdroid_result_for_cache_cleanup(flowdroid_xml_path, flowdroid_txt_path):
#     """
#     FlowDroid
    
#     
#     - sourcesink → 
#     -  → 
    
#     Args:
#         flowdroid_xml_path: str - FlowDroid XML
#         flowdroid_txt_path: str - FlowDroid TXT
    
#     Returns:
#         dict - 
#     """
#     cache_cleanup_flows = []
    
# # sources
#     cache_sources_set = set()
#     for api in CACHE_SOURCE_APIS:
#         parts = api.split('.')
#         if len(parts) >= 2:
#             class_name = '.'.join(parts[:-1])
#             method_part = parts[-1].split('(')[0]
#             cache_sources_set.add(f"{class_name}.{method_part}")
    
# # sinks
#     cleanup_sinks_set = set()
#     for api in CLEANUP_SINK_APIS:
#         parts = api.split('.')
#         if len(parts) >= 2:
#             class_name = '.'.join(parts[:-1])
#             method_part = parts[-1].split('(')[0]
#             cleanup_sinks_set.add(f"{class_name}.{method_part}")
    
# # FlowDroid XML
#     if os.path.exists(flowdroid_xml_path):
#         try:
#             tree = ET.parse(flowdroid_xml_path)
#             root = tree.getroot()
            
#             for result in root.findall('Result'):
#                 sinks_elem = result.find('Sinks')
#                 if sinks_elem is None:
#                     continue
                
#                 for sink_elem in sinks_elem.findall('Sink'):
#                     sink_statement = sink_elem.find('Statement')
#                     if sink_statement is None:
#                         continue
                    
#                     sink_method = sink_statement.get('Method', '')
#                     sink_class = sink_statement.get('Class', '')
#                     sink_api = f"{sink_class}.{sink_method}"
                    
# # sinksink
#                     is_cleanup_sink = False
#                     matched_cleanup_sink = None
#                     for cleanup_sink in cleanup_sinks_set:
#                         if sink_class in cleanup_sink and sink_method in cleanup_sink:
#                             is_cleanup_sink = True
#                             matched_cleanup_sink = cleanup_sink
#                             break
                    
#                     if not is_cleanup_sink:
#                         continue
                    
# # sourcessource
#                     sources_elem = result.find('Sources')
#                     if sources_elem is None:
#                         continue
                    
#                     for source_elem in sources_elem.findall('Source'):
#                         source_statement = source_elem.find('Statement')
#                         if source_statement is None:
#                             continue
                        
#                         source_method = source_statement.get('Method', '')
#                         source_class = source_statement.get('Class', '')
#                         source_api = f"{source_class}.{source_method}"
                        
# # sourcesource
#                         is_cache_source = False
#                         matched_cache_source = None
#                         for cache_source in cache_sources_set:
#                             if source_class in cache_source and source_method in cache_source:
#                                 is_cache_source = True
#                                 matched_cache_source = cache_source
#                                 break
                        
#                         if is_cache_source:
# #  → 
#                             cache_cleanup_flows.append({
#                                 'source': matched_cache_source,
#                                 'source_location': f"{source_class}.{source_method}",
#                                 'sink': matched_cleanup_sink,
#                                 'sink_location': sink_statement.get('Unit', ''),
#                                 'reason': f'Cache data from {matched_cache_source} flows to cleanup API {matched_cleanup_sink}. This indicates cache cleanup mechanism.',
#                             })
        
#         except Exception as e:
#             print(f"FlowDroid XML: {e}")
    
# # 
#     if len(cache_cleanup_flows) > 0:
#         status = 'Complies'
#         compliance_reason = f'Cache data flows to cleanup APIs ({len(cache_cleanup_flows)} flows found). This indicates cache cleanup mechanism.'
#     else:
#         status = 'Does not comply'
#         compliance_reason = 'No cache data flows to cleanup APIs detected. No cache cleanup mechanism found.'
    
#     result = {
#         'status': status,
#         'cache_cleanup_flows_count': len(cache_cleanup_flows),
#         'cache_cleanup_flows': cache_cleanup_flows,
#         'compliance_reason': compliance_reason,
#     }
    
#     return result

# def find_cache_objects_with_both_storage_and_cleanup(call_graph_path, package_name):
#     """
#     
    
#     
#     1. LruCache.put
#     2. LruCache.evictAll
#     3. /
    
#     
    
#     Args:
#         call_graph_path: str - CSV
#         package_name: str - App
    
#     Returns:
#         dict - 
#     """
#     call_graph = pd.read_csv(call_graph_path)
    
# # App
#     app_code = call_graph[call_graph['srcSignature'].str.contains(package_name, na=False)].copy()
    
# # 
#     cache_storage_ops = []
#     for api in CACHE_STORAGE_APIS:
#         api_prefix = api.split('(')[0]
#         matches = app_code[app_code['tgtSignature'].str.startswith(api_prefix, na=False)]
#         if not matches.empty:
#             cache_storage_ops.append(matches)
    
# # 
#     cleanup_ops = []
#     for api in CLEANUP_METHOD_APIS:
#         api_prefix = api.split('(')[0]
#         matches = app_code[app_code['tgtSignature'].str.startswith(api_prefix, na=False)]
#         if not matches.empty:
#             cleanup_ops.append(matches)
    
# # 
#     for pattern in CLEANUP_METHOD_PATTERNS:
#         matches = app_code[app_code['tgtSignature'].str.contains(pattern, na=False, regex=True)]
#         if not matches.empty:
#             cleanup_ops.append(matches)
    
#     cache_storage_df = pd.concat(cache_storage_ops).drop_duplicates() if cache_storage_ops else pd.DataFrame()
#     cleanup_df = pd.concat(cleanup_ops).drop_duplicates() if cleanup_ops else pd.DataFrame()
    
# # 
# # 
#     cache_storage_methods = set(cache_storage_df['srcSignature'].unique()) if not cache_storage_df.empty else set()
#     cleanup_methods = set(cleanup_df['srcSignature'].unique()) if not cleanup_df.empty else set()
    
# # 
#     methods_with_both = cache_storage_methods & cleanup_methods
    
#     return {
#         'cache_storage_count': len(cache_storage_df),
#         'cleanup_count': len(cleanup_df),
#         'methods_with_both': len(methods_with_both),
#         'methods_with_both_list': list(methods_with_both),
#         'cache_storage_operations': cache_storage_df.to_dict('records') if not cache_storage_df.empty else [],
#         'cleanup_operations': cleanup_df.to_dict('records') if not cleanup_df.empty else [],
#     }

# def analyze_data_retention_minimization(call_graph_path, package_name):
#     """
#     
    
#     
#     1. 
#     2. cleanup, clear, removeExpired
#     3. TTL
#     4. 
#     5.  → 
    
#     Args:
#         call_graph_path: str - CSV
#         package_name: str - App
    
#     Returns:
#         dict - 
#     """
# # 
#     cache_ops = find_cache_operations(call_graph_path, package_name)
#     log_ops = find_log_operations(call_graph_path, package_name)
#     temp_file_ops = find_temporary_file_operations(call_graph_path, package_name)
    
# # 
#     cleanup_methods = find_cleanup_methods(call_graph_path, package_name)
#     expiration_mechanisms = find_expiration_mechanisms(call_graph_path, package_name)
    
# # 
#     cache_cleanup_analysis = find_cache_objects_with_both_storage_and_cleanup(call_graph_path, package_name)
    
# # 
#     total_data_ops = len(cache_ops) + len(log_ops) + len(temp_file_ops)
    
# # 
#     total_cleanup_mechanisms = len(cleanup_methods) + len(expiration_mechanisms) + cache_cleanup_analysis['methods_with_both']
    
# # 
#     if total_data_ops == 0:
# # 
#         status = 'Complies'
#         reason = 'No data requiring cleanup found (no cache, log, or temporary file operations detected).'
#     elif total_cleanup_mechanisms > 0:
# # 
#         status = 'Complies'
#         reason = f'Found {total_data_ops} data operations requiring cleanup, and {total_cleanup_mechanisms} cleanup/expiration mechanisms detected (cleanup methods: {len(cleanup_methods)}, expiration: {len(expiration_mechanisms)}, cache objects with both storage and cleanup: {cache_cleanup_analysis["methods_with_both"]}).'
#     else:
# # 
#         status = 'Does not comply'
#         reason = f'Found {total_data_ops} data operations requiring cleanup (cache: {len(cache_ops)}, log: {len(log_ops)}, temp files: {len(temp_file_ops)}), but no cleanup/expiration mechanisms detected.'
    
#     result = {
#         'status': status,
#         'reason': reason,
#         'cache_operations_count': len(cache_ops),
#         'log_operations_count': len(log_ops),
#         'temporary_file_operations_count': len(temp_file_ops),
#         'cleanup_methods_count': len(cleanup_methods),
#         'expiration_mechanisms_count': len(expiration_mechanisms),
#         'cache_objects_with_both_storage_and_cleanup': cache_cleanup_analysis['methods_with_both'],
#         'cache_operations': cache_ops.to_dict('records') if not cache_ops.empty else [],
#         'log_operations': log_ops.to_dict('records') if not log_ops.empty else [],
#         'temporary_file_operations': temp_file_ops.to_dict('records') if not temp_file_ops.empty else [],
#         'cleanup_methods': cleanup_methods.to_dict('records') if not cleanup_methods.empty else [],
#         'expiration_mechanisms': expiration_mechanisms.to_dict('records') if not expiration_mechanisms.empty else [],
#     }
    
#     return result

# ============================================================
#  DM8 
# ============================================================

# / API
#  API 
CACHE_CLEANUP_APIS = [
 # Android 
    'android.webkit.WebView.clearCache',
    'android.webkit.WebView.clearHistory',
    'android.webkit.WebView.clearFormData',
    'android.webkit.CookieManager.removeAllCookies',
    'android.webkit.CookieManager.removeSessionCookies',
    'android.webkit.CookieManager.removeExpiredCookie',
    'android.webkit.WebStorage.deleteAllData',
    'android.webkit.WebStorage.deleteOrigin',
    
 # Context 
    'android.content.Context.deleteDatabase',
    'android.content.Context.deleteFile',
    'android.content.Context.deleteSharedPreferences',
    
 # LruCache 
    'android.util.LruCache.evictAll',
    'android.util.LruCache.trimToSize',
    'androidx.collection.LruCache.evictAll',
    'androidx.collection.LruCache.trimToSize',
    
 # DiskLruCache 
    'okhttp3.internal.cache.DiskLruCache.evictAll',
    'okhttp3.internal.cache.DiskLruCache.delete',
    'com.jakewharton.disklrucache.DiskLruCache.delete',
    
 # Glide 
    'com.bumptech.glide.Glide.clearMemory',
    'com.bumptech.glide.Glide.clearDiskCache',
    
 # Picasso 
    'com.squareup.picasso.Picasso.invalidate',
    
 # OkHttp 
    'okhttp3.Cache.delete',
    'okhttp3.Cache.evictAll',
    
 # Volley 
    'com.android.volley.toolbox.DiskBasedCache.clear',
    'com.android.volley.toolbox.DiskBasedCache.invalidate',
    
 # Room 
    'androidx.room.RoomDatabase.clearAllTables',
    
 # SharedPreferences 
    'android.content.SharedPreferences.Editor.clear',
    
 # Guava Cache 
    'com.google.common.cache.Cache.invalidateAll',
    'com.google.common.cache.Cache.cleanUp',
    
 # Caffeine Cache 
    'com.github.benmanes.caffeine.cache.Cache.invalidateAll',
    'com.github.benmanes.caffeine.cache.Cache.cleanUp',
]

# /
# App
CACHE_RELATED_METHOD_KEYWORDS = [
    'clearcache', 'deletecache', 'removecache', 'purgecache',
    'cleartemp', 'deletetemp', 'removetemp',
    'clearhistory', 'deletehistory',
    'cleardata', 'deletedata',
    'clearexpired', 'deleteexpired', 'removeexpired',
    'clearold', 'deleteold', 'removeold',
    'clearstale', 'deletestale',
    'evictall', 'evictcache',
    'trimtomemory', 'trimtosize',
    'invalidatecache', 'invalidateall',
    'cleanupcache', 'cleanuptemp',
    'purgememory', 'purgedata',
    'wipecache', 'wipedata', 'wipetemp',
]

#  API
EXCLUDED_GENERIC_APIS = [
 # 
    'java.util.ArrayList.clear',
    'java.util.ArrayList.remove',
    'java.util.ArrayList.removeAll',
    'java.util.HashMap.clear',
    'java.util.HashMap.remove',
    'java.util.HashSet.clear',
    'java.util.HashSet.remove',
    'java.util.LinkedList.clear',
    'java.util.LinkedList.remove',
    'java.util.LinkedList.removeLast',
    'java.util.LinkedList.removeFirst',
    'java.util.Vector.clear',
    'java.util.Vector.remove',
    'android.util.SparseArray.clear',
    'android.util.SparseArray.remove',
    
 # 
    'java.io.File.delete',
    
 # 
    'java.io.OutputStream.flush',
    'java.io.BufferedOutputStream.flush',
    'java.io.DataOutputStream.flush',
    'java.io.PrintWriter.flush',
    'java.io.BufferedWriter.flush',
    'java.io.OutputStreamWriter.flush',
    'java.io.Writer.flush',
    
 # Handler/
    'android.os.Handler.removeMessages',
    'android.os.Handler.removeCallbacks',
    'android.os.Handler.removeCallbacksAndMessages',
    
 # Bundle 
    'android.os.Bundle.remove',
    'android.os.Bundle.clear',
    
 # UI 
    'android.view.View.invalidate',
    'android.view.ViewGroup.removeView',
    'android.view.ViewGroup.removeAllViews',
    'android.widget.TextView.invalidateDrawable',
    'android.text.SpannableStringBuilder.clear',
    'android.text.SpannableStringBuilder.removeSpan',
    
 # 
    'removeListener',
    'removeObserver',
    'removeCallback',
    'removeUpdates',
    'removeStickyEvent',
    
 # 
    'java.security.Security.removeProvider',
    
 # 
    'deletePadding',
]

def extract_class_and_method(signature):
    """
    
    : "java.util.ArrayList.clear()void" -> ("java.util.ArrayList", "clear")
    """
    if not signature or pd.isna(signature):
        return "", ""
    
    sig = str(signature)
    
 #  ( 
    paren_idx = sig.find('(')
    if paren_idx == -1:
        return "", ""
    
 #  (  . 
    prefix = sig[:paren_idx]
    last_dot_idx = prefix.rfind('.')
    if last_dot_idx == -1:
        return "", prefix
    
    class_name = prefix[:last_dot_idx]
    method_name = prefix[last_dot_idx + 1:]
    
    return class_name, method_name

def is_cache_cleanup_api(signature):
    """
     API / API
    
    
    1.  API
    2.  API
    3. 
    """
    if not signature or pd.isna(signature):
        return False
    
    sig_str = str(signature)
    class_name, method_name = extract_class_and_method(sig_str)
    
    if not method_name:
        return False
    
    class_method = f"{class_name}.{method_name}"

    for excluded in EXCLUDED_GENERIC_APIS:
        if excluded.lower() in sig_str.lower():
            return False

    for api in CACHE_CLEANUP_APIS:
        if api.lower() in sig_str.lower():
            return True

    method_name_lower = method_name.lower()
    for keyword in CACHE_RELATED_METHOD_KEYWORDS:
        if keyword in method_name_lower:
            return True
    
    return False

def check_retention_APIs(call_graph_path, package_name=None):
    """
    DM8-style check: look for cache/cleanup-related APIs in app-originating call-graph edges.

    Steps:
    1. If ``package_name`` is None, return non-compliance with empty details.
    2. Keep rows whose ``srcSignature`` starts with ``package_name`` or ``dummyMainClass.``.
    3. Keep rows where ``srcSignature`` or ``tgtSignature`` matches cache cleanup heuristics.
    4. Aggregate cleanup APIs and classify compliance if any are found.

    Args:
        call_graph_path: Path to ``call_graph.csv``.
        package_name: Application package name, or None to skip.

    Returns:
        dict with ``status``, ``reason``, ``cleanup_apis``, and related fields.
    """
    if package_name is None:
        return {
            'status': 'Does not comply',
            'reason': 'package_name is None, skip DM8 check.',
            'call_graph_size': 0,
            'cleanup_apis_count': 0,
            'cleanup_apis': [],
            'src_signatures_cleanup': [],
            'tgt_signatures_cleanup': [],
            'unique_src_signatures': [],
            'cleanup_details': [],
        }

    call_graph = pd.read_csv(call_graph_path, low_memory=False)
    call_graph_size = len(call_graph)

    app_or_dummy = (
        call_graph['srcSignature'].str.startswith(package_name, na=False) |
        call_graph['srcSignature'].str.startswith('dummyMainClass.', na=False)
    )
    call_graph = call_graph[app_or_dummy]

    src_is_cleanup = call_graph['srcSignature'].apply(
        lambda sig: is_cache_cleanup_api(sig) if pd.notna(sig) else False
    )
    tgt_is_cleanup = call_graph['tgtSignature'].apply(
        lambda sig: is_cache_cleanup_api(sig) if pd.notna(sig) else False
    )
    call_graph = call_graph[src_is_cleanup | tgt_is_cleanup]

    found_cleanup_apis = []
    tgt_signatures_cleanup_set = set()
    src_signatures_cleanup_set = set()
    for _, row in call_graph.iterrows():
        src_sig = row['srcSignature']
        tgt_sig = row['tgtSignature']
        if is_cache_cleanup_api(tgt_sig):
            tgt_signatures_cleanup_set.add(tgt_sig)
            _, method_name = extract_class_and_method(tgt_sig)
            found_cleanup_apis.append({
                'method_name': method_name,
                'api': tgt_sig,
                'caller': src_sig,
            })
        if is_cache_cleanup_api(src_sig):
            src_signatures_cleanup_set.add(src_sig)
            _, method_name = extract_class_and_method(src_sig)
            found_cleanup_apis.append({
                'method_name': method_name,
                'api': src_sig,
                'caller': tgt_sig,
            })
    tgt_signatures_cleanup = list(tgt_signatures_cleanup_set)
    src_signatures_cleanup = list(src_signatures_cleanup_set)
    unique_apis = list(tgt_signatures_cleanup_set | src_signatures_cleanup_set)
    unique_src_signatures = list(set([item['caller'] for item in found_cleanup_apis]))

    if len(unique_apis) > 0:
        status = 'Complies'
        reason = f'Found {len(unique_apis)} cleanup-related APIs in the app.'
    else:
        status = 'Does not comply'
        reason = 'No cleanup-related APIs found. The app may not have data retention minimization mechanisms.'

    return {
        'status': status,
        'reason': reason,
        'call_graph_size': call_graph_size,
        'cleanup_apis_count': len(unique_apis),
        'cleanup_apis': unique_apis,
        'src_signatures_cleanup': src_signatures_cleanup,
        'tgt_signatures_cleanup': tgt_signatures_cleanup,
        'unique_src_signatures': unique_src_signatures,
        'cleanup_details': found_cleanup_apis,
    }

if __name__ == '__main__':
    data_results_dir = str(Path(__file__).resolve().parent / 'results')
    total_apks_does_not_comply = 0
    for sub_dir in tqdm.tqdm(Utils.get_sub_directories(data_results_dir)):
        if not os.path.exists(os.path.join(sub_dir, 'call_graph.csv')):
            continue
        if os.path.getsize(os.path.join(sub_dir, 'call_graph.csv')) == 0:
            continue
        package_name = Utils.get_package_name(sub_dir)
        result = check_retention_APIs(os.path.join(sub_dir, 'call_graph.csv'), package_name)
        if result['status'] == 'Complies':
            print(f"Complies: {sub_dir}")
            print('cleanup_apis: ', result['cleanup_apis'])
        else:
            total_apks_does_not_comply += 1
    print(f"Total apks does not comply: {total_apks_does_not_comply}")
