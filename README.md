# From Principle to Implementation: A Code-Centric Empirical Study of Data Minimization in Android App Development
Due to GitHub's limited capacity, we have uploaded our source code and data to Google Cloud Drive. You can access this link to our source code and data: https://drive.google.com/file/d/13Gidayqi1hyYMIfRGXVG07aoXQ0hMM3U/view?usp=sharing


This repository contains the code, data, prompts, and generated projects for our code-centric empirical study of data minimization (DM) in Android app development. The study has three steps:

1. **Formative study:** we identify ten recurring code-level DM scenarios in open-source Android apps and organize them under four dimensions.
2. **Real-world coding practices:** we analyze coding practices across these scenarios in 9,875 APKs and derive 27 actionable coding guidelines.
3. **LLM-based code generation:** we examine whether LLM-based code generation approaches reproduce DM-risky practices and whether adding the guidelines to the prompts reduces them.

## Repository Structure

| Directory | Contents |
|---|---|
| `Formative_Study/` | Lists of the open-source F-Droid applications sampled and inspected in the formative study |
| `APK_Study/` | Static-analysis implementation, supporting resources, and aggregated results for 9,875 Android APKs |
| `Data_Minimization_in_LLM_Code_Generation/` | Experimental prompts and generated outputs |

## Data Minimization Taxonomy

The study organizes ten code-level DM scenarios under the four dimensions of data minimization listed in GDPR Article 25(2).

| Dimension | Scenario | Abbreviation | Code-level objective |
|---|---|---|---|
| D1 Amount Collected | Permission Declaration Minimization | PDM | Declare only permissions required by implemented functionality |
| D1 Amount Collected | Permission Request Minimization | PRM | Request permissions when the corresponding functionality is invoked |
| D1 Amount Collected | Data Acquisition Minimization | DAM | Retrieve only the fields and records required by the application |
| D2 Extent of Processing | Data Transmission Minimization | DTM | Transmit only data required by the destination functionality |
| D2 Extent of Processing | Data Logging Minimization | DLM | Avoid logging sensitive data and unnecessary diagnostic information |
| D2 Extent of Processing | Data Backup Minimization | DBM | Restrict platform-managed backup to necessary application data |
| D3 Accessibility | Key Storage Minimization | KSM | Protect cryptographic keys using AndroidKeyStore |
| D3 Accessibility | Biometric Handling Minimization | BHM | Use platform-managed biometric authentication without handling raw biometric data |
| D3 Accessibility | Data Identifiability Minimization | DIM | Protect stored sensitive data using suitable cryptographic mechanisms |
| D4 Retention | Retention Time Minimization | RTM | Remove data after it is no longer required |

Further scenario definitions and code examples are provided in `APK_Study/README.md`. The 27 actionable coding guidelines derived from the empirical findings are included in the guideline-augmented prompts under `Data_Minimization_in_LLM_Code_Generation/prompts/`.

## Formative Study

The formative study samples 1,026 open-source Android applications from F-Droid and inspects 268 of them in rounds.

| File | Contents |
|---|---|
| `Formative_Study/sampled_apps_1026.csv` | The 1,026 sampled applications with package name, version code, F-Droid categories, application page, and source archive link |
| `Formative_Study/inspected_apps_268.csv` | The 268 inspected applications with the category from which each was selected |

## Data Minimization Practices in Real-World Android Applications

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

Across the ten scenarios, 7,548 of the 9,875 APKs (76.44%) exhibit at least one DM-related signal.

## Data Minimization in LLM-based Code Generation for Android

### Experimental Design

The experiment contains three Android development tasks for each of the ten DM scenarios, producing 30 tasks. Seven LLM-based code generation approaches run all 30 tasks once under two conditions:

- **Basic Prompt:** contains only the functional requirement; and
- **Basic Prompt + DM Guidelines:** adds the 27 actionable coding guidelines.

| Approach category | Approaches |
|---|---|
| Direct Prompting | Gemini-2.5-Pro, GPT-5.2, Claude-4.5-Sonnet |
| Coding Assistant | Cursor |
| App Generator | Google AI Studio, RapidNative, Emergent |

All paths below are under `Data_Minimization_in_LLM_Code_Generation/`.

| Content | Path |
|---|---|
| Direct-prompting tasks and prompts | `prompts/prompts_for_direct_prompting.csv` |
| Coding-assistant and app-generator prompts | `prompts/prompts_for_coding_assistant_and_app_generators.csv` |
| Generated projects and model responses | `generated_code/` |

The dataset contains 420 approach-task-condition records: 7 approaches × 30 tasks × 2 prompt conditions. Two authors independently assess each project, recording whether a risk is present in each of the ten DM categories. Their annotations achieve a Cohen's kappa of 0.807.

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
| **Total DM-risky instances** | **379** | **40** |

With the Basic Prompt, 198 of the 210 generated projects (94.29%) contain at least one risk instance. After the guidelines are added, the total number of risk instances decreases from 379 to 40, a reduction of 89.45%.
