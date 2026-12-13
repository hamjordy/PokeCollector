"""Lazy, in-memory adapter for the reviewed CardCorpus scanner API.

Inference remains opt-in. The HTTP service must not load weights at import time.
"""
from __future__ import annotations

import io
import math
import os
import threading
import time
from typing import Any, Callable

from src.model_manifest import verify_model_manifest

CARD_CORPUS_VERSION = "1.2.1"
RESPONSE_SCHEMA_VERSION = "1.0"
CARD_CORPUS_COMMIT = "f5363cb51363078b3e58a568ddededacec24a820"


class CardCorpusAdapter:
    def __init__(
        self,
        weights_path: str,
        scanner_factory: Callable[[], Any] | None = None,
    ) -> None:
        if not weights_path:
            raise ValueError("A local CardCorpus weights path is required.")
        self.weights_path = weights_path
        self._manifest_info: dict[str, Any] | None = None
        self.scanner_factory = scanner_factory or self._load_upstream
        self._scanner: Any | None = None
        self._load_lock = threading.Lock()
        self._inference_lock = threading.Lock()

    @staticmethod
    def _select_device(requested: str, cuda_available: bool) -> str:
        """Resolve the inference device without silently ignoring an explicit CUDA request."""
        device = requested.strip().lower()
        if device == "auto":
            return "cuda" if cuda_available else "cpu"
        if device == "cuda":
            if not cuda_available:
                raise RuntimeError(
                    "CUDA was requested but PyTorch cannot access a CUDA device."
                )
            return "cuda"
        if device == "cpu":
            return "cpu"
        raise RuntimeError("CARD_CORPUS_DEVICE must be auto, cuda, or cpu.")

    def _load_upstream(self) -> Any:
        from cardcorpus_scanner import Scanner, __version__
        import torch

        if __version__ != CARD_CORPUS_VERSION:
            raise RuntimeError(
                f"Expected cardcorpus-scanner {CARD_CORPUS_VERSION}, got {__version__}."
            )
        if not os.path.isdir(self.weights_path):
            raise RuntimeError("Configured CardCorpus weights directory does not exist.")
        manifest_path = os.environ.get("CARD_CORPUS_MANIFEST_PATH", "")
        if not manifest_path:
            raise RuntimeError("CARD_CORPUS_MANIFEST_PATH is required before model loading.")
        self._manifest_info = verify_model_manifest(
            manifest_path, self.weights_path, expected_revision=CARD_CORPUS_COMMIT
        )
        requested_device = os.environ.get("CARD_CORPUS_DEVICE", "auto")
        device = self._select_device(requested_device, torch.cuda.is_available())
        return Scanner.load(self.weights_path, device=device)

    def _get_scanner(self) -> Any:
        if self._scanner is None:
            with self._load_lock:
                if self._scanner is None:
                    self._scanner = self.scanner_factory()
        return self._scanner

    @staticmethod
    def _candidate(candidate: dict[str, Any]) -> dict[str, Any]:
        # Keep raw similarity separate from any probability/confidence concept.
        return {
            "printing_id": candidate.get("print"),
            "variant_id": candidate.get("variant"),
            "display_name": candidate.get("name"),
            "set_name": candidate.get("set_name"),
            "collector_number": candidate.get("number"),
            "language_code": candidate.get("language"),
            "similarity": candidate.get("sim"),
        }

    @classmethod
    def _card(cls, card: dict[str, Any], index: int) -> dict[str, Any]:
        raw_candidates = card.get("candidates") or []
        if not isinstance(raw_candidates, list):
            raise RuntimeError("CardCorpus candidate list has an unexpected shape.")
        candidates = []
        for item in raw_candidates[:5]:
            if not isinstance(item, dict):
                raise RuntimeError("CardCorpus candidate has an unexpected shape.")
            similarity = item.get("sim")
            if similarity is not None and (
                isinstance(similarity, bool)
                or not isinstance(similarity, (int, float))
                or not math.isfinite(similarity)
                or not 0 <= similarity <= 1
            ):
                raise RuntimeError("CardCorpus similarity is outside the expected range.")
            candidates.append(cls._candidate(item))
        if "conf" in card:
            confidence = card["conf"]
            if confidence is not None and (
                isinstance(confidence, bool)
                or not isinstance(confidence, (int, float))
                or not math.isfinite(confidence)
                or not 0 <= confidence <= 1
            ):
                raise RuntimeError("CardCorpus detector confidence is outside the expected range.")
        quality = card.get("quality")
        language_check = card.get("language_check")
        # No automatic collection writes. Similarity is not calibrated.
        return {
            "box": card.get("box", index),
            "detector_confidence": card.get("conf"),
            "quality": quality,
            "language_check": language_check,
            "number_read": card.get("number_read"),
            "candidates": candidates,
            "requires_confirmation": True,
        }

    @classmethod
    def _cards(cls, raw_cards: Any) -> list[dict[str, Any]]:
        """Map every detected card or reject the whole malformed upstream response."""
        if not isinstance(raw_cards, list):
            raise RuntimeError("CardCorpus returned an unexpected cards list.")
        cards: list[dict[str, Any]] = []
        for index, card in enumerate(raw_cards):
            if not isinstance(card, dict):
                raise RuntimeError("CardCorpus returned a malformed card entry.")
            cards.append(cls._card(card, index))
        return cards

    def scan(self, image_bytes: bytes) -> dict[str, Any]:
        from PIL import Image, ImageOps

        started = time.monotonic()
        with Image.open(io.BytesIO(image_bytes)) as source:
            image = ImageOps.exif_transpose(source).convert("RGB")
        # The upstream pipeline is CPU-heavy; serialize calls per process to
        # bound memory use and avoid unsafe concurrent model execution.
        with self._inference_lock:
            result = self._get_scanner().scan(image)
        if not isinstance(result, dict) or not isinstance(result.get("cards"), list):
            raise RuntimeError("CardCorpus returned an unexpected result shape.")
        return {
            "status": "ok",
            "response_schema_version": RESPONSE_SCHEMA_VERSION,
            "engine": "cardcorpus",
            "engine_version": CARD_CORPUS_VERSION,
            "engine_commit": CARD_CORPUS_COMMIT,
            "index_version": (self._manifest_info or {}).get("index_version"),
            "processing_ms": round((time.monotonic() - started) * 1000),
            "cards": self._cards(result["cards"]),
            "warnings": ["All matches require user confirmation; similarity is not a probability."],
        }
