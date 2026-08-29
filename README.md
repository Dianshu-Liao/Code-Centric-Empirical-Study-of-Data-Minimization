# A Code-Centric Empirical Study of Data Minimization in Android Development
Due to GitHub's limited capacity, we have uploaded our source code and data to Google Cloud Drive. You can access this link to our source code and data: https://drive.google.com/file/d/13Gidayqi1hyYMIfRGXVG07aoXQ0hMM3U/view?usp=sharing


This repository contains the code, data, prompts, annotations, and experimental results for our empirical study of data minimization (DM) in Android application development. The study examines three connected dimensions:

1. **Practices:** how data minimization is implemented in real-world Android applications;
2. **Promises:** how privacy-policy statements represent code-level DM practices; and
3. **Prompts:** whether AI coding approaches reproduce DM risks and whether actionable guidelines reduce them.

## Repository Structure

| Directory | Contents |
|---|---|
| `APK_Study/` | Static-analysis implementation, supporting resources, and aggregated results for 9,875 Android APKs |
| `Policy_Study/` | Privacy-policy corpus statistics, DM-clause labels, validation annotations, and policy-code consistency results |
| `Data_Minimization_in_LLM_Code_Generation/` | Prompts, generated outputs, annotation criteria, independent labels, consensus labels, and result scripts |

## Data Minimization Taxonomy

The study organizes Android data handling into five stages and ten code-level DM scenarios.

| Stage | Scenario | Abbreviation | Code-level objective |
|---|---|---|---|
| Permission Control | Permission Declaration Minimization | PDM | Declare only permissions required by implemented functionality |
| Permission Control | Permission Request Minimization | PRM | Request permissions when the corresponding functionality is invoked |
| Data Acquisition | Data Acquisition Minimization | DAM | Retrieve only the fields and records required by the application |
| Data Transmission | Data Transmission Minimization | DTM | Transmit only data required by the destination functionality |
| Data Storage | Data Logging Minimization | DLM | Avoid logging sensitive data and unnecessary diagnostic information |
| Data Storage | Data Backup Minimization | DBM | Restrict platform-managed backup to necessary application data |
| Data Storage | Key Storage Minimization | KSM | Protect cryptographic keys using AndroidKeyStore |
| Data Storage | Biometric Handling Minimization | BHM | Use platform-managed biometric authentication without handling raw biometric data |
| Data Storage | Data Identifiability Minimization | DIM | Protect stored sensitive data using suitable cryptographic mechanisms |
| Data Retention | Retention Time Minimization | RTM | Remove data after it is no longer required |

Further scenario definitions and code examples are provided in `APK_Study/READEME.md`. The 27 actionable coding guidelines derived from the empirical findings are included in the guideline-augmented prompts under `Data_Minimization_in_LLM_Code_Generation/prompts/`.

## APK Study: Real-World Coding Practices

### Dataset

The APK study analyzes 9,875 popular Android applications. `APK_Study/apk_dir_names.txt` contains the SHA-256 identifiers used to associate analysis outputs with APKs.

### Analysis Components

| Component | Main files | Purpose |
|---|---|---|
| APK extraction | `batch_extract_apk_info.py`, `get_apk_info.py` | Extract package metadata, manifests, resources, and backup configuration |
| Call-graph analysis | `extract_callgraph.sh`, `ExtractCallGraph.java`, `call_chain_extraction.py` | Identify reachable framework and library API calls |
| Permission analysis | `Permission_Control.py` | Analyze declared permissions, exercised APIs, and request timing |
| Acquisition analysis | `Data_Acquisition.py` | Identify broad data-retrieval operations and their query scope |
| Transmission analysis | `Data_Transmission.py`, `filter_transmission_APIs.py` | Construct and filter sensitive-source-to-network-sink analyses |
| Logging analysis | `Logging.py` | Identify sensitive-source-to-log-sink flows |
| FlowDroid preparation | `DM_create_source_and_sinks.py`, `SourcesAndSinks.txt` | Generate source-and-sink configurations for taint analysis |
| Result aggregation | `statistic_experiment/*.py` | Normalize analysis evidence and produce scenario-level CSV results |

Supporting resources include:

- `APK_Study/data/API_TO_PERMISSION_MAPPING/`: Android API-to-permission mappings;
- `APK_Study/SourcesAndSinks.txt`: sensitive source and sink definitions;
- FlowDroid is used for Android taint analysis and can be installed separately.

### Aggregated Results

The principal result files are under `APK_Study/statistic_experiment/statistic_results/`.

| Scenario | Result file |
|---|---|
| PDM | `overclaim_results.csv` |
| PRM | `wrong_timing_results.csv` |
| DAM | `data_acquisition_results.csv` |
| DTM | `data_transmission_source_to_sink_flows.csv` |
| DLM | `analysis_logAPIs_results.csv` |
| DBM | `analysis_backup_explicitly_configuration.csv` |
| KSM | `keystore_usage.csv` |
| BHM | `biometric_auth_usage.csv` |
| DIM | `encryption_related_apis_usage.csv` |
| RTM | `data_retention_analysis_results.csv` |

Across the ten scenarios, 7,548 of the 9,875 APKs (76.44%) contain at least one observed DM-related risk indicator.

## Privacy-Policy Study

### Corpus and DM Clauses

The policy study contains metadata and analysis outputs for 8,245 recovered privacy policies. Of these, 7,769 policies were analyzed, comprising 1,533,097 text segments and 130,361 identified DM clauses.

All paths in this subsection are under `Policy_Study/analysis/`.

| Data | Path |
|---|---|
| Policy-level processing status | `data/policy_analysis_manifest.csv` |
| Segment-level DM labels | `data/dm_clause_labels.csv` |
| Corpus summary script | `summarize_policy_results.py` |

### Policy-Code Consistency

The consistency analysis uses 8,392 APK-scenario DM-risk practices across 5,874 APKs as code-level evidence and compares each practice with DM clauses from the corresponding privacy policy.

| Data | Path |
|---|---|
| APK-scenario candidates | `Policy_Study/policy-code-consistency/data/candidate_manifest.csv` |
| Scenario-level summary | `Policy_Study/policy-code-consistency/data/scenario_summary.csv` |
| Per-record final classifications | `Policy_Study/policy-code-consistency/data/final_taxonomy/final_taxonomy_results.csv` |
| Classification summary | `Policy_Study/policy-code-consistency/data/final_taxonomy/final_taxonomy_summary.json` |
| Data provenance | `Policy_Study/policy-code-consistency/data/final_taxonomy/release_provenance.json` |

| Consistency outcome | Count |
|---|---:|
| Omission | 6,411 |
| Underspecification | 1,884 |
| Contradiction | 92 |
| Accurately disclosed | 5 |
| **Total** | **8,392** |

The underspecification records comprise 1,217 missing-operation, 393 missing-condition, 271 missing-data, 2 undefined-necessity, and 1 vague-purpose cases. The contradiction records comprise 78 processing-boundary, 10 condition, 3 data-boundary, and 1 permission-boundary cases.

## LLM-Based Code-Generation Study

### Experimental Design

The experiment contains three Android development tasks for each of the ten DM scenarios, producing 30 tasks. Seven AI coding approaches are evaluated under two prompting conditions:

- **Basic Prompt:** specifies application functionality; and
- **Basic Prompt + DM Guidelines:** adds the 27 actionable coding guidelines.

| Approach type | Approaches |
|---|---|
| Direct prompting | Gemini-2.5-Pro, GPT-5.2, Claude-4.5-Sonnet |
| Coding assistant | Cursor |
| Application generator | Google AI Studio, RapidNative, Emergent |

All paths below are under `Data_Minimization_in_LLM_Code_Generation/`.

| Content | Path |
|---|---|
| Direct-prompting tasks and prompts | `prompts/prompts_for_direct_prompting.csv` |
| Coding-assistant and app-generator prompts | `prompts/prompts_for_coding_assistant_and_app_generators.csv` |
| Generated projects and model responses | `generated_code/` |
| Output-to-prompt and label index | `project_manifest.csv` |
| Annotation criteria | `annotations/annotation_criteria.md` |
| First independent annotations | `annotations/<approach>/<basic|dm>/annotator_1.csv` |
| Second independent annotations | `annotations/<approach>/<basic|dm>/annotator_2.csv` |
| Resolved labels | `annotations/<approach>/<basic|dm>/final_labels.csv` |
| Agreement calculation | `results/calculate_cohens_kappa.py` |
| Final result aggregation | `results/summarize_final_labels.py` |

The dataset contains 420 approach-task-condition records: 7 approaches × 30 tasks × 2 prompt conditions. Each output is assessed in all ten DM categories. The two independent annotation sets contain 4,200 paired binary category decisions and achieve Cohen's kappa of 0.807.

### Results

| Approach | Basic Prompt | Basic Prompt + DM Guidelines |
|---|---:|---:|
| Gemini-2.5-Pro | 48 | 7 |
| GPT-5.2 | 48 | 2 |
| Claude-4.5-Sonnet | 55 | 5 |
| Cursor | 57 | 3 |
| Google AI Studio | 60 | 7 |
| RapidNative | 60 | 13 |
| Emergent | 51 | 3 |
| **Total category-level risks** | **379** | **40** |

Under Basic Prompts, 198 of 210 generated projects (94.29%) contain at least one observed DM risk. Adding the guidelines reduces category-level risk instances from 379 to 40, corresponding to an 89.45% reduction.

## Using the Repository

### Inspecting Paper Results

The final CSV and JSON files can be inspected directly using standard data-analysis software.

### Recomputing Result Summaries

Run individual result scripts from the repository root:

```bash
python3 APK_Study/summarize_apk_results.py
python3 Policy_Study/analysis/summarize_policy_results.py
python3 Policy_Study/policy-code-consistency/validate_candidates.py
python3 Data_Minimization_in_LLM_Code_Generation/results/calculate_cohens_kappa.py
python3 Data_Minimization_in_LLM_Code_Generation/results/summarize_final_labels.py
```

### APK Analysis Requirements

Running the complete APK-analysis workflow requires:

- Python 3;
- Java and the Android SDK/build tools;
- FlowDroid and its Android platform files;
- APK files corresponding to the identifiers in `APK_Study/apk_dir_names.txt`; and
- the Python dependencies imported by the individual analysis scripts.

APK binaries are not stored in this repository. The SHA-256 identifiers in `APK_Study/apk_dir_names.txt` can be used to obtain the corresponding APKs through an authorized APK research dataset.
