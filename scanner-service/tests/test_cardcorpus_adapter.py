import os
import sys
import types
import tempfile
import unittest
from unittest.mock import patch
from unittest.mock import Mock

from src.cardcorpus_adapter import CardCorpusAdapter, CARD_CORPUS_VERSION, RESPONSE_SCHEMA_VERSION


class CardCorpusAdapterTests(unittest.TestCase):
    def setUp(self):
        self.upstream = Mock()
        self.upstream.scan.return_value = {"cards": []}
        self.adapter = CardCorpusAdapter(
            "/unused-in-test",
            scanner_factory=lambda: self.upstream,
        )

    def test_maps_upstream_evidence_without_calibrating_similarity(self):
        card = {
            "box": 2,
            "conf": 0.97,
            "quality": "unsure",
            "language_check": {"language": "en", "confidence": 0.8},
            "number_read": {"number": "25/102"},
            "candidates": [{
                "print": "base-set/4",
                "variant": "holo",
                "name": "Charizard",
                "set_name": "Base Set",
                "number": "4/102",
                "language": "en",
                "sim": 0.91,
            }],
        }
        mapped = self.adapter._card(card, 0)
        self.assertEqual(mapped["quality"], "unsure")
        self.assertTrue(mapped["requires_confirmation"])
        self.assertEqual(mapped["detector_confidence"], 0.97)
        candidate = mapped["candidates"][0]
        self.assertEqual(candidate["similarity"], 0.91)
        self.assertNotIn("confidence", candidate)

    def test_auto_device_prefers_cuda_when_available(self):
        self.assertEqual(CardCorpusAdapter._select_device("auto", True), "cuda")

    def test_auto_device_falls_back_to_cpu(self):
        self.assertEqual(CardCorpusAdapter._select_device("auto", False), "cpu")

    def test_explicit_cuda_fails_when_unavailable(self):
        with self.assertRaisesRegex(RuntimeError, "CUDA was requested"):
            CardCorpusAdapter._select_device("cuda", False)

    def test_rejects_unknown_device(self):
        with self.assertRaisesRegex(RuntimeError, "CARD_CORPUS_DEVICE"):
            CardCorpusAdapter._select_device("tpu", False)

    def test_loads_scanner_only_once(self):
        calls = []
        adapter = CardCorpusAdapter(
            "/unused-in-test",
            scanner_factory=lambda: calls.append("load") or self.upstream,
        )
        adapter._get_scanner()
        adapter._get_scanner()
        self.assertEqual(calls, ["load"])


    def test_upstream_model_load_requires_manifest_path(self):
        upstream = types.ModuleType("cardcorpus_scanner")
        upstream.__version__ = CARD_CORPUS_VERSION
        upstream.Scanner = Mock()
        torch = types.ModuleType("torch")
        torch.cuda = types.SimpleNamespace(is_available=lambda: True)
        with tempfile.TemporaryDirectory() as weights_dir:
            adapter = CardCorpusAdapter(weights_dir)
            with patch.dict(sys.modules, {"cardcorpus_scanner": upstream, "torch": torch}):
                with patch.dict(os.environ, {"CARD_CORPUS_MANIFEST_PATH": ""}):
                    with self.assertRaisesRegex(RuntimeError, "CARD_CORPUS_MANIFEST_PATH is required"):
                        adapter._load_upstream()
        upstream.Scanner.load.assert_not_called()

    def test_rejects_empty_weights_path(self):
        with self.assertRaisesRegex(ValueError, "weights path"):
            CardCorpusAdapter("")


    def test_response_has_explicit_schema_version(self):
        self.assertEqual(RESPONSE_SCHEMA_VERSION, "1.0")
        self.assertEqual(CARD_CORPUS_VERSION, "1.2.1")

    def test_rejects_similarity_outside_unit_interval(self):
        card = {"candidates": [{"sim": 1.2}]}
        with self.assertRaisesRegex(RuntimeError, "similarity"):
            self.adapter._card(card, 0)

    def test_rejects_non_finite_detector_confidence(self):
        card = {"conf": float("nan"), "candidates": []}
        with self.assertRaisesRegex(RuntimeError, "detector confidence"):
            self.adapter._card(card, 0)

    def test_limits_candidate_payload_to_five_ranked_items(self):
        card = {"candidates": [{"sim": 0.9 - index / 100} for index in range(8)]}
        mapped = self.adapter._card(card, 0)
        self.assertEqual(len(mapped["candidates"]), 5)

    def test_rejects_malformed_card_instead_of_silently_dropping_it(self):
        with self.assertRaisesRegex(RuntimeError, "malformed card entry"):
            self.adapter._cards([{"candidates": []}, "not-an-object"])

    def test_maps_all_valid_detected_cards(self):
        mapped = self.adapter._cards([{"candidates": []}, {"candidates": []}])
        self.assertEqual(len(mapped), 2)
        self.assertTrue(all(card["requires_confirmation"] for card in mapped))

    def test_rejects_malformed_candidate_entries(self):
        card = {"candidates": ["not-an-object"]}
        with self.assertRaisesRegex(RuntimeError, "unexpected shape"):
            self.adapter._card(card, 0)

if __name__ == "__main__":
    unittest.main()
