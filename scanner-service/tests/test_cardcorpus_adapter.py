import unittest
from unittest.mock import Mock

from src.cardcorpus_adapter import CardCorpusAdapter, CARD_CORPUS_VERSION


class CardCorpusAdapterTests(unittest.TestCase):
    def setUp(self):
        self.upstream = Mock()
        self.upstream.scan.return_value = {
            "cards": [{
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
            }]
        }
        self.adapter = CardCorpusAdapter(
            "/unused-in-test",
            scanner_factory=lambda: self.upstream,
        )

    def test_maps_upstream_evidence_without_calibrating_similarity(self):
        # A tiny valid PNG is enough for the image decoder mock? Use a real
        # Pillow-generated image so this test exercises the in-memory path.
        from PIL import Image
        import io

        buffer = io.BytesIO()
        Image.new("RGB", (80, 80), "white").save(buffer, format="PNG")
        result = self.adapter.scan(buffer.getvalue())

        self.assertEqual(result["engine_version"], CARD_CORPUS_VERSION)
        self.assertEqual(result["cards"][0]["quality"], "unsure")
        self.assertTrue(result["cards"][0]["requires_confirmation"])
        candidate = result["cards"][0]["candidates"][0]
        self.assertEqual(candidate["similarity"], 0.91)
        self.assertNotIn("confidence", candidate)
        self.upstream.scan.assert_called_once()

    def test_loads_scanner_only_once(self):
        calls = []
        adapter = CardCorpusAdapter(
            "/unused-in-test",
            scanner_factory=lambda: calls.append("load") or self.upstream,
        )
        adapter._get_scanner()
        adapter._get_scanner()
        self.assertEqual(calls, ["load"])


if __name__ == "__main__":
    unittest.main()
