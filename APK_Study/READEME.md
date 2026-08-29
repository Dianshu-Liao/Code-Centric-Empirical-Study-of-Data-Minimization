# Many a Little Makes a Mickle: A Code-Centric Empirical Study of Data Minimization Principle in Android App Development



---

## Five stages and ten data minimization (DM) scenarios

| Stage | Scenario | Abbrev. | Idea (informal) |
|-------|-----------|---------|-----------------|
| **S1 Permission control** | Permission declaration minimization | **PDM** | Declare only permissions that the code actually needs. |
| | Permission request minimization | **PRM** | Request permissions at point of use, not preemptively. |
| **S2 Acquisition** | Data acquisition minimization | **DAM** | Retrieve only required fields/rows (avoid bulk `SELECT *` / null projections). |
| **S3 Transmission** | Data transmission minimization | **DTM** | Transmit only the minimum sensitive data to external endpoints (taint: sources → network sinks). |
| **S4 Storage** | Data logging minimization | **DLM** | Avoid logging sensitive data (taint: sources → log sinks). |
| | Data backup minimization | **DBM** | Restrict backup scope via rules / flags; avoid overly broad defaults. |
| | Key storage minimization | **KSM** | Prefer Android KeyStore / hardware-backed keys over exportable key material. |
| | Biometric handling minimization | **BHM** | Use platform APIs (e.g., `BiometricPrompt`); do not store raw biometric data in app code. |
| | Data identifiability minimization | **DIM** | Encrypt sensitive data at rest; avoid weak or misused crypto. |
| **S5 Retention** | Retention time minimization | **RTM** | TTL, cleanup APIs, and explicit expiry for cached/stored data. |

Implementation evidence in our pipeline combines **API usage**, **declarative configuration** (manifest, backup rules), and **static taint analysis** (FlowDroid). Indicators and heuristics are implemented in this repository’s scripts.

---

## Repository layout

### APK list and download

- **`apk_dir_names.txt`** — identifiers for the **9,875** APKs analyzed (aligned with the large-scale study in the paper).
- To download APKs from AndroZoo, replace `###APKSHA256###` and `###API_KEY###` with each APK’s SHA-256 and your API key:

```bash
curl -k -o ###APKSHA256###.apk -O --remote-header-name -G \
  -d apikey=###API_KEY### -d sha256=###APKSHA256### \
  https://androzoo.uni.lu/api/download
```

### API ↔ permission mappings

- **`data/API_TO_PERMISSION_MAPPING/`** — API-to-permission mappings for **API levels 16–31**. You can extend coverage by adding API–permission pairs for additional API levels as needed.

### Sources and sinks (taint analysis)

- **`SourcesAndSinks.txt`** — curated **data minimization–related** source APIs and sink APIs used with FlowDroid-style analysis.

### Aggregated results (9,875 APKs)

Under **`statistic_experiment/statistic_results/`**, CSV outputs correspond to the **10** DM indicator families:

| DM aspect | Result file(s) |
|-----------|------------------|
| Permission declaration minimization (PDM) | `overclaim_results.csv` |
| Permission request minimization (PRM) | `wrong_timing_results.csv` |
| Data acquisition minimization (DAM) | `data_acquisition_results.csv` |
| Data transmission minimization (DTM) | `data_transmission_source_to_sink_flows.csv` |
| Data logging minimization (DLM) | `analysis_logAPIs_results.csv` |
| Data backup minimization (DBM) | `analysis_backup_explicitly_configuration.csv`, `backup_high_freq_paths.csv`, `backup_path_granularity.csv`, `backup_path_granularity_by_section.csv`, `backup_require_flags_usage.csv`, `backup_rules_elements_by_section_merged_by_domain.csv`, `backup_rules_elements_by_section_merged.csv`, `backup_rules_elements_by_section.csv`, `backup_rules_elements.csv` |
| Key storage minimization (KSM) | `keystore_usage.csv` |
| Biometric handling minimization (BHM) | `biometric_auth_usage.csv` |
| Data identifiability minimization (DIM) | `encryption_related_apis_usage.csv` |
| Retention time minimization (RTM) | `data_retention_analysis_results.csv` |

Patterns and rules used to identify these practices are reflected throughout the source code in this repository.

---

## LLM-based code generation experiment

Results for four LLM-based setups (30 prompts × scenarios in the paper):

| Approach | Aggregated results |
|----------|--------------------|
| Claude Sonnet 4.5 | `AI-Privacy-Compliance/Claude_4_5_Sonnet/dataset_results.csv` |
| Gemini 2.5 Pro | `AI-Privacy-Compliance/Gemini_2_5_Pro/dataset_results.csv` |
| GPT-5.2 | `AI-Privacy-Compliance/GPT-5-2/dataset_results.csv` |
| Cursor | `AI-Privacy-Compliance/cursor` — generated projects live under **`AI-Privacy-Compliance/Cursor_Projects`** and **`AI-Privacy-Compliance/Cursor_Projects_DM`** (30 scenarios as subfolders, e.g. `Scenario1`, `Scenario2`, …). |

---

## How to run (reproduction pipeline)

Run from the **`DataMinimization`** project root unless noted.

1. `cd FlowDroid-2.14 && mvn compile`
2. `python batch_extract_apk_info.py` — outputs under **`results/`**
3. `python Data_Transmission.py`
4. `python Logging.py`
5. `python DM_create_source_and_sinks.py` — also writes **`FlowDroid-2.14/command_script.sh`** for the next step
6. `cd FlowDroid-2.14 && ./command_script.sh` (or your shell’s equivalent)
7. `python statistic_experiment/analyze_taint_results.py`
8. `python statistic_experiment/PDM_PRM.py`
9. `python statistic_experiment/DAM.py`
10. `python statistic_experiment/DTM.py`
11. `python statistic_experiment/DBM_DLM.py`
12. `python statistic_experiment/DBM_rules_elements.py`
13. `python statistic_experiment/DBM_path_and_flags.py`
14. `python statistic_experiment/KSM_BHM.py`
15. `python statistic_experiment/DIM.py`
16. `python statistic_experiment/DRM.py`