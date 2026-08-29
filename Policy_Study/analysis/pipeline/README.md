# Policy Analysis Pipeline

This directory contains the retained source for the policy-analysis path. It does not contain privacy-policy text, PoliGraph graphs, evidence spans, or raw model exchanges.

## Environment

The PoliGraph stage used UCI PoliGraph commit `e93771156e223f902c3e5f42ea8d877d8fb239ef` from <https://github.com/UCI-Networking-Group/PoliGraph>. The retained environment used Python 3.10.11, spaCy 3.5.3, PyYAML 6.0, and BeautifulSoup 4.12.2. Install PoliGraph and its models according to that revision's instructions.

The retained PoliGraph checkout had an unrelated CUDA guard in its `init_document.py` command. The released `poligraph_sample_worker.py` does not invoke that command; it initializes `PolicyDocument` directly, so the patch is not required by this pipeline.

The inference scripts additionally require the OpenAI Python client. Set `OPENAI_API_KEY` before running them. Never place credentials in this repository.

## Private inputs

Full regeneration starts from an independently acquired CSV supplied to `prepare_policy_analysis_workspace.py --input`. It must contain these columns:

- `sha256`, `pkg_name`, `upload_date`
- `privacy_policy_url`, `selected_capture_timestamp`
- `raw_content`, `text_content`

The last four values can disclose policy content or collection targets. All generated working data therefore defaults to `policy-study/analysis/work/`, which is ignored by Git.

## Execution

From the repository root:

```bash
python3 Policy_Study/analysis/pipeline/prepare_policy_analysis_workspace.py \
  --input /path/to/privacy_policy_with_text.csv

python3 Policy_Study/analysis/pipeline/run_policy_analysis_workspace.py \
  --python /path/to/poligraph/environment/bin/python \
  --workers 2

python3 Policy_Study/analysis/pipeline/build_sentence_annotation_dataset.py \
  --sample-root Policy_Study/analysis/work/policy_analysis_workspace_8245

python3 Policy_Study/analysis/pipeline/run_structured_pass.py \
  --source-csv Policy_Study/analysis/work/sentence_annotation_dataset.csv \
  --model gpt-5.4-mini-20260317 \
  --all --resume
```

`run_single_pass.py` records the baseline whole-policy classifier used during validation. `run_structured_pass.py` records the final structured classifier. Both write request-derived material under the ignored work directory by default.

These commands document the retained computational path, but an independent rerun can differ because the historical policy snapshots and hosted model weights are not redistributable. The released compact labels and validation decisions support offline verification without either dependency.