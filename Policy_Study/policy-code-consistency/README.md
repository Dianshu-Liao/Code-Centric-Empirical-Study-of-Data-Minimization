# Policy-Code Consistency

This directory contains the inputs, analysis scripts, and canonical result for
the policy-code consistency study. The analysis unit is one historical APK
SHA-256 and one data-minimization scenario.

## Inputs

- `data/`: temporally aligned policy inputs, the compact candidate manifest, and the canonical final taxonomy.
- `statistic_results/`: aggregate static-analysis results for the seven policy-code scenarios.

## Code

The scripts implement provisional evidence construction, full-corpus LLM
classification and validation, disagreement adjudication, mismatch subpattern
coding, and final taxonomy generation. Generated intermediate outputs are not
included in this reviewer package.

## Canonical Result

- `data/final_taxonomy_results.csv`:
  all 8,392 final APK-scenario classifications.
- `data/final_taxonomy_summary.json`:
  classification and primary-pattern totals.
- `data/candidate_manifest.csv`: compact candidate-level release table.

The final result contains 6,411 omissions, 1,884 underspecifications, 92
contradictions, and 5 accurately disclosed practices across 5,874 APKs.

## Validation

```bash
python3 validate_candidates.py
```

APK files, decompiled source, source-review records, intermediate LLM runs,
review queues, subset runs, raw per-policy responses, and paper drafts are
intentionally excluded.