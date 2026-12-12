import unittest
from unittest.mock import Mock

from src.cardcorpus_adapter import CardCorpusAdapter, CARD_CORPUS_VERSION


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

    def test_loads_scanner_only_once(self):
        calls = []
        adapter = CardCorpusAdapter(
            "/unused-in-test",
            scanner_factory=lambda: calls.append("load") or self.upstream,
        )
        adapter._get_scanner()
        adapter._get_scanner()
        self.assertEqual(calls, ["load"])

    def test_rejects_empty_weights_path(self):
        with self.assertRaisesRegex(ValueError, "weights path"):
            CardCorpusAdapter("")


if __name__ == "__main__":
    unittest.main()
