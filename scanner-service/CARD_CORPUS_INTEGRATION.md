# CardCorpus inference adapter plan

Reviewed against the upstream `cardcorpus/pokemon-card-scanner` repository on 12 December 2026.

## Upstream contract

The upstream package currently declares version `1.2.1`, Python `>=3.10`, and exposes:

```python
from cardcorpus_scanner import Scanner
scanner = Scanner.load()          # or Scanner.load(local_weights_path)
result = scanner.scan(image)      # image path or PIL image
```

The result is a dictionary containing `cards`. A detected card includes its detector confidence, five ranked candidates, number-read evidence, quality state, language checks and other verification fields. Candidate records include the CardCorpus print address, variant, language, number, display names and raw similarity.

## Adapter boundary

The HTTP handler must not import or load the model at module import time. A future adapter should:

1. Load `Scanner` once, lazily, on first enabled inference request.
2. Keep the loaded scanner in process memory; never reload weights per request.
3. Convert validated image bytes to a Pillow image in memory, apply EXIF orientation and pass the image object to `scan`.
4. Bound concurrent inference separately from the HTTP request rate limit.
5. Preserve each card's upstream `quality`, `conf`, `number_read`, `language_check` and candidate list.
6. Return raw `sim` values as similarity only. Never convert them to a probability or reuse the Kotlin 0..1 confidence field without a separately validated calibration.
7. Mark a result uncertain when the upstream quality is `unsure`, `likely_wrong`, `printing_unclear` without a decisive pick, or when language verification disagrees.
8. Return model/index/package version metadata and a clear error if model loading or inference fails.

## Versioned HTTP response contract

The adapter emits `response_schema_version: "1.0"`. It validates upstream detector confidence and candidate similarity as finite numeric values in the 0..1 range, rejects malformed candidate records, and limits the public candidate list to five entries. Similarity remains a ranking signal, never a calibrated probability. Android must reject unsupported schema versions and unknown/missing required candidate identifiers. Android treats `similarity` only as a ranking signal and requires explicit user confirmation for every candidate; no score may trigger an automatic collection write.

## Proposed HTTP response shape

```json
{
  "status": "ok",
  "engine": "cardcorpus",
  "engine_version": "1.2.1",
  "index_version": "2026-11-27",
  "processing_ms": 0,
  "cards": [
    {
      "box": 0,
      "detector_confidence": 0.0,
      "quality": "unsure",
      "language_check": null,
      "number_read": null,
      "candidates": [
        {
          "printing_id": "dataset-set/card-id",
          "variant_id": null,
          "display_name": "Card name",
          "set_name": "Set name",
          "collector_number": "1/100",
          "language_code": "en",
          "similarity": 0.0
        }
      ],
      "requires_confirmation": true
    }
  ],
  "warnings": []
}
```

The example values above are schema placeholders, not actual recognition results. The HTTP API should include a JSON schema and contract tests before the Android client is connected.

## Dependency and licence gates

The adapter pins the reviewed source release to package version `1.2.1` and immutable source commit `f5363cb51363078b3e58a568ddededacec24a820`. This does **not** pin the Hugging Face model/index snapshot: that repository revision and every model/index file hash are still required before runtime provisioning. See [CARD_CORPUS_LICENSE_REVIEW.md](CARD_CORPUS_LICENSE_REVIEW.md) for the component-by-component licence inventory and release blockers.

- Pin the upstream source to a reviewed immutable commit, not the moving `main` branch.
- Pin all transitive runtime dependencies and record model/index hashes.
- Upstream currently specifies `timm==1.0.30`, PyTorch/torchvision, OpenCV, ONNX Runtime, safetensors, Pillow, NumPy and Hugging Face Hub. Confirm exact compatible versions on the target deployment OS.
- Upstream source code is Apache-2.0; the card matcher weights are under the separate DINOv3 License; other model weights are Apache-2.0; the fingerprint index is CC BY 4.0. Review and retain all required notices before redistribution or commercial hosting.
- The upstream README reports a first download of about 335 MB, while other model documentation has reported a larger footprint. Measure actual download, disk, RAM/VRAM and cold-start requirements from a clean deployment.
- CardCorpus' dataset and Pokémon card imagery have separate rights/attribution considerations; do not assume the software licence grants rights to redistribute card artwork.

## Security and privacy gates

- Keep the service private behind HTTPS and strong bearer-token authentication.
- Require explicit user action and consent in Android before sending an image.
- Keep image bytes in memory, never log tokens or image data, and do not persist photographs by default.
- Enforce decoded dimensions, byte limits, request timeouts, rate limits and bounded inference concurrency.
- Delete any temporary files in all success and error paths if the upstream library requires file paths.
- Do not expose a public endpoint or enable Android uploads until deployment and privacy controls are tested.

## Accuracy and release gates

The upstream README reports lower exact-print accuracy on phone photos and varied real-world photos than on full-resolution binder images. These are upstream benchmark claims, not independently verified PokéCollector results. Before release, build a labelled test set across languages, vintage/modern cards, sleeves, glare, angles and similar reprints. Measure exact-print top-1, top-k recall, wrong-language rate, false auto-add rate and manual correction rate by subgroup.

Never silently add a card. Require user confirmation for every candidate until PokéCollector's own test set validates a conservative policy. Keep manual catalogue search available when inference is unavailable or uncertain.

## Current status

The current scanner HTTP service still returns `503 inference_not_configured` after validating a request. No CardCorpus weights are loaded, no Android photograph is uploaded, and no recognition result is available in the app. This document defines the adapter contract and gates; it does not claim that inference has been implemented or deployed.
