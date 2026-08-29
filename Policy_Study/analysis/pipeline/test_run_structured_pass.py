import unittest
import json
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import run_structured_pass as subject


def row(number, text, role="paragraph"):
    return {
        "sample_id": "policy_test",
        "sentence_id": f"s{number:06d}",
        "sentence_text": text,
        "sentence_order": str(number),
        "paragraph_id": f"p{number:06d}",
        "paragraph_role": role,
        "paragraph_sentence_order": "1",
        "previous_sentence": "",
        "next_sentence": "",
        "poligraph_selected": "0",
        "poligraph_relations": "",
        "poligraph_actors": "",
        "poligraph_data_types": "",
        "poligraph_purpose_labels": "",
    }


def semantics(
    label,
    scope="operator_or_partner_practice",
    operation="collect_or_receive",
    operation_evidence="collect",
    dimension="none",
    limit="",
):
    if label == "none" and scope == "operator_or_partner_practice":
        scope = "no_data_practice"
    if label == "none":
        operation = "none"
        operation_evidence = ""
    return {
        "practice_scope": scope,
        "data_operation": operation,
        "operation_evidence": operation_evidence,
        "limit_dimension": dimension,
        "limiting_evidence": limit,
    }


class StructuredPassTests(unittest.TestCase):
    def test_evidence_grounding_tolerates_source_internal_space_typo(self):
        source = "Вы сможете о тслеживать свои покупки топлива"
        evidence = "отслеживать свои покупки топлива"
        self.assertTrue(subject.evidence_is_grounded(evidence, source))
        self.assertFalse(
            subject.evidence_is_grounded("отслеживать покупки", source)
        )

    def setUp(self):
        self.rows = [
            row(1, "Information We Collect", "heading"),
            row(2, "We collect the following:"),
            row(3, "Email address"),
            row(4, "You may request deletion."),
            row(5, "We delete logs after seven days."),
        ]

    def test_resume_recovers_complete_matching_audit(self):
        rows = self.rows[:1]
        payload = subject.build_chunk_payload(
            "policy_test",
            rows,
            subject.build_chunks(rows, max_targets=40, context=4)[0],
            subject.structural_metadata(rows),
        )
        response = {
            "decisions": [
                {
                    "id": "s000001",
                    "label": "none",
                    **semantics("none"),
                    "basis": "policy_meta_or_heading",
                    "evidence_source_id": "",
                    "evidence": "",
                }
            ]
        }
        audit = {
            "sample_id": "policy_test",
            "model": "test-model",
            "system_prompt": subject.SYSTEM_PROMPT,
            "configuration": {
                "api_mode": "responses",
                "max_targets": 40,
                "context_sentences": 4,
            },
            "chunks": [
                {
                    "chunk_id": 1,
                    "attempts": [
                        {
                            "attempt": 1,
                            "status": "success",
                            "input": payload,
                            "response": response,
                            "accepted_ids": ["s000001"],
                            "validation_errors": [],
                            "usage": {},
                        }
                    ],
                }
            ],
        }
        audit["chunks"][0]["attempts"].append(
            {
                "status": "deterministic_fallback",
                "accepted_ids": [],
                "unresolved_ids": [],
                "validation_errors": [],
            }
        )
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "policy_test.json"
            path.write_text(json.dumps(audit), encoding="utf-8")
            recovered = subject.recover_completed_policy(
                path, rows, "http://test/v1", "test-model", "responses", 40, 4
            )
            self.assertIsNotNone(recovered)
            self.assertEqual(len(recovered[0]), 1)
            self.assertEqual(len(recovered[2]), 1)
            self.assertIsNone(
                subject.recover_completed_policy(
                    path, rows, "http://other/v1", "test-model", "responses", 40, 4
                )
            )

    def test_chunks_cover_every_target_once(self):
        chunks = subject.build_chunks(self.rows, max_targets=2, context=1)
        covered = [
            item["sentence_id"]
            for chunk in chunks
            for item in self.rows[chunk.start:chunk.end]
        ]
        self.assertEqual(covered, [item["sentence_id"] for item in self.rows])

    def test_payload_exposes_heading_anchor_and_neighbors(self):
        metadata = subject.structural_metadata(self.rows)
        chunks = subject.build_chunks(self.rows, max_targets=5, context=1)
        payload = subject.build_chunk_payload("policy_test", self.rows, chunks[0], metadata)
        email = next(item for item in payload["sentences"] if item["id"] == "s000003")
        self.assertEqual(email["section_heading_id"], "s000001")
        self.assertEqual(email["list_anchor_id"], "s000002")
        self.assertEqual(
            email["composed_with_anchor"],
            "We collect the following: Email address",
        )
        self.assertIn(
            {"id": "s000002", "text": "We collect the following:"},
            payload["anchors"],
        )

    def test_list_anchor_does_not_cross_a_heading(self):
        rows = [
            row(1, "We collect only the following:"),
            row(2, "Email address"),
            row(3, "Your Rights", "heading"),
            row(4, "Deletion"),
        ]
        metadata = subject.structural_metadata(rows)
        self.assertEqual(metadata["s000002"]["list_anchor_id"], "s000001")
        self.assertEqual(metadata["s000004"]["list_anchor_id"], "")
        self.assertEqual(metadata["s000004"]["composed_with_anchor"], "")

    def test_decision_context_uses_composed_list_proposition(self):
        metadata = subject.structural_metadata(self.rows)
        chunk = subject.build_chunks(self.rows, max_targets=5, context=0)[0]
        payload = subject.build_chunk_payload(
            "policy_test", self.rows, chunk, metadata
        )
        context = subject.decision_context(payload)
        self.assertEqual(
            context["s000003"],
            "We collect the following: Email address",
        )

    def test_validation_accepts_legal_three_class_output(self):
        metadata = subject.structural_metadata(self.rows)
        chunk = subject.build_chunks(self.rows, max_targets=5, context=0)[0]
        payload = subject.build_chunk_payload("policy_test", self.rows, chunk, metadata)
        response = {
            "decisions": [
                {
                    "id": "s000001",
                    "label": "none",
                    **semantics("none"),
                    "basis": "policy_meta_or_heading",
                    "evidence_source_id": "",
                    "evidence": "",
                },
                {
                    "id": "s000002",
                    "label": "processing",
                    **semantics("processing"),
                    "basis": "explicit_operation",
                    "evidence_source_id": "s000002",
                    "evidence": "collect the following",
                },
                {
                    "id": "s000003",
                    "label": "processing",
                    **semantics("processing"),
                    "basis": "inherited_list_or_table_operation",
                    "evidence_source_id": "s000002",
                    "evidence": "We collect the following:",
                },
                {
                    "id": "s000004",
                    "label": "none",
                    **semantics("none", "data_subject_right_or_request"),
                    "basis": "right_or_request_only",
                    "evidence_source_id": "",
                    "evidence": "",
                },
                {
                    "id": "s000005",
                    "label": "processing_and_minimization",
                    **semantics(
                        "processing_and_minimization",
                        operation="delete_or_erase",
                        operation_evidence="delete logs",
                        dimension="retention_period",
                        limit="after seven days",
                    ),
                    "basis": "retention_limit",
                    "evidence_source_id": "s000005",
                    "evidence": "after seven days",
                },
            ]
        }
        decisions = subject.validate_decisions(payload, response)
        self.assertEqual(len(decisions), 5)

    def test_validation_rejects_missing_target(self):
        metadata = subject.structural_metadata(self.rows)
        chunk = subject.build_chunks(self.rows, max_targets=5, context=0)[0]
        payload = subject.build_chunk_payload("policy_test", self.rows, chunk, metadata)
        with self.assertRaisesRegex(ValueError, "target ID mismatch"):
            subject.validate_decisions(payload, {"decisions": []})

    def test_validation_discards_evidence_on_none(self):
        metadata = subject.structural_metadata(self.rows[:1])
        chunk = subject.build_chunks(self.rows[:1], max_targets=1, context=0)[0]
        payload = subject.build_chunk_payload(
            "policy_test", self.rows[:1], chunk, metadata
        )
        response = {
            "decisions": [
                {
                    "id": "s000001",
                    "label": "none",
                    **semantics("none"),
                    "basis": "policy_meta_or_heading",
                    "evidence_source_id": "s000001",
                    "evidence": "Information We Collect",
                }
            ]
        }
        decisions = subject.validate_decisions(payload, response)
        self.assertEqual(decisions[0]["evidence_source_id"], "")
        self.assertEqual(decisions[0]["evidence"], "")

    def test_evidence_matching_supports_punctuation_and_explicit_elision(self):
        self.assertTrue(
            subject.evidence_is_grounded(
                "brand advertising", "You may see “brand” advertising here."
            )
        )
        self.assertTrue(
            subject.evidence_is_grounded(
                "dispose ... by clearing",
                "dispose of your device before sale by clearing",
            )
        )
        self.assertFalse(
            subject.evidence_is_grounded(
                "dispose by clearing",
                "dispose of your device before sale by clearing",
            )
        )

    def test_evidence_repair_allows_only_omitted_function_words(self):
        source = "what information is available to us via Facebook"
        self.assertTrue(
            subject.evidence_omits_only_function_words(
                "information available to us via Facebook", source
            )
        )
        self.assertFalse(
            subject.evidence_omits_only_function_words(
                "information available via Facebook", source
            )
        )
        self.assertFalse(
            subject.evidence_is_grounded(
                "sell ... by clearing",
                "dispose of your device before sale by clearing",
            )
        )

    def test_partial_validation_retains_valid_decisions(self):
        metadata = subject.structural_metadata(self.rows[:2])
        chunk = subject.build_chunks(self.rows[:2], max_targets=2, context=0)[0]
        payload = subject.build_chunk_payload(
            "policy_test", self.rows[:2], chunk, metadata
        )
        response = {
            "decisions": [
                {
                    "id": "s000001",
                    "label": "none",
                    **semantics("none"),
                    "basis": "policy_meta_or_heading",
                    "evidence_source_id": "",
                    "evidence": "",
                },
                {
                    "id": "s000002",
                    "label": "processing",
                    **semantics("processing"),
                    "basis": "explicit_operation",
                    "evidence_source_id": "",
                    "evidence": "",
                },
            ]
        }
        valid, errors = subject.collect_valid_decisions(payload, response)
        self.assertEqual(set(valid), {"s000001"})
        self.assertTrue(errors)
        retry_payload = subject.payload_for_targets(
            payload, ["s000002"], ["s000002: evidence is not verbatim"]
        )
        self.assertEqual(retry_payload["target_ids"], ["s000002"])
        self.assertEqual(
            retry_payload["repair_errors"],
            ["s000002: evidence is not verbatim"],
        )
        self.assertFalse(retry_payload["sentences"][0]["target"])
        self.assertTrue(retry_payload["sentences"][1]["target"])

    def test_validation_repairs_uniquely_grounded_source_id(self):
        metadata = subject.structural_metadata(self.rows[:2])
        chunk = subject.build_chunks(self.rows[:2], max_targets=2, context=0)[0]
        payload = subject.build_chunk_payload(
            "policy_test", self.rows[:2], chunk, metadata
        )
        item = {
            "id": "s000002",
            "label": "processing",
            **semantics("processing"),
            "basis": "explicit_operation",
            "evidence_source_id": "s000001",
            "evidence": "collect the following",
        }
        validated = subject.validate_decision(
            item, subject.decision_context(payload)
        )
        self.assertEqual(validated["evidence_source_id"], "s000002")

    def test_validation_rejects_ambiguous_source_repair(self):
        context = {
            "s000001": "different text",
            "s000002": "same evidence",
            "s000003": "same evidence",
        }
        item = {
            "id": "s000001",
            "label": "processing",
            **semantics("processing", operation_evidence="different text"),
            "basis": "explicit_operation",
            "evidence_source_id": "s000001",
            "evidence": "same evidence",
        }
        with self.assertRaisesRegex(ValueError, "evidence is not verbatim"):
            subject.validate_decision(item, context)

    def test_validation_rejects_bare_right_as_dm(self):
        item = {
            "id": "s000001",
            "label": "processing_and_minimization",
            "basis": "conditional_deletion_or_anonymization",
            **semantics(
                "processing_and_minimization",
                scope="data_subject_right_or_request",
                operation="delete_or_erase",
                operation_evidence="request deletion",
                dimension="deletion_or_anonymization",
                limit="request deletion",
            ),
            "evidence_source_id": "s000001",
            "evidence": "request deletion",
        }
        with self.assertRaisesRegex(ValueError, "operator or partner practice"):
            subject.validate_decision(
                item, {"s000001": "You may request deletion of your data."}
            )

    def test_validation_accepts_grounded_operator_limit(self):
        item = {
            "id": "s000001",
            "label": "processing_and_minimization",
            "basis": "negative_processing_practice",
            **semantics(
                "processing_and_minimization",
                dimension="data_scope",
                limit="do not collect precise location",
            ),
            "evidence_source_id": "s000001",
            "evidence": "do not collect precise location",
        }
        validated = subject.validate_decision(
            item, {"s000001": "We do not collect precise location."}
        )
        self.assertEqual(validated["limit_dimension"], "data_scope")

    def test_prompt_requires_all_five_hard_negative_checks(self):
        prompt = subject.SYSTEM_PROMPT
        self.assertIn("Ordinary purpose", prompt)
        self.assertIn("Named recipient", prompt)
        self.assertIn("Consent/legal basis", prompt)
        self.assertIn("Deletion right", prompt)
        self.assertIn("Opt-out/control", prompt)

    def test_deterministic_fallback_preserves_label_and_grounds_evidence(self):
        item = {
            "id": "s000001",
            "label": "processing_and_minimization",
            "basis": "necessary_or_limited_data",
            **semantics(
                "processing_and_minimization",
                operation_evidence="paraphrased collection",
                dimension="data_scope",
                limit="paraphrased limit",
            ),
            "evidence_source_id": "s000002",
            "evidence": "paraphrased evidence",
        }
        proposition = "We collect only the information needed to provide the service."
        repaired = subject.deterministic_fallback(item, {"s000001": proposition})
        self.assertEqual(repaired["label"], "processing_and_minimization")
        self.assertEqual(repaired["operation_evidence"], proposition)
        self.assertEqual(repaired["limiting_evidence"], proposition)
        self.assertEqual(repaired["evidence"], proposition)

    def test_deterministic_fallback_downgrades_positive_without_operation(self):
        item = {
            "id": "s000001",
            "label": "processing",
            "basis": "explicit_operation",
            **semantics("none", scope="operator_or_partner_practice"),
            "evidence_source_id": "s000001",
            "evidence": "signed data processing agreements",
        }
        repaired = subject.deterministic_fallback(
            item,
            {"s000001": "We signed data processing agreements with providers."},
        )
        self.assertEqual(repaired["label"], "none")
        self.assertEqual(repaired["practice_scope"], "no_data_practice")
        self.assertEqual(repaired["evidence"], "")


if __name__ == "__main__":
    unittest.main()