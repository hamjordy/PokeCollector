# Scanner evaluation — CardCorpus

## Selected foundation

CardCorpus is the selected scanner foundation for PokéCollector. It is a Python pipeline, not a ready-made Android library. Treat Android integration as a technical investigation, not a completed capability.

## Pipeline responsibilities

1. Capture and validate image quality.
2. Detect card boundaries and rectify perspective.
3. Generate visual-similarity candidates.
4. Read collector number and text using OCR.
5. Detect/verify language.
6. Compare set, number, language, and printing cues.
7. Rank candidates and produce confidence plus evidence.
8. Require confirmation for ambiguous or low-confidence results.
9. Allow manual catalogue search at every point.

## Variant limitations

Some print differences may not be reliably visible in a photograph. Examples include subtle first-edition/unlimited distinctions, holo treatments, and condition. The app must report unknown/ambiguous rather than inventing certainty. Condition grading is a separate user-entered workflow.

## Integration investigation

- Inspect the upstream repository, model card, dependencies, and licences.
- Check whether model weights can be converted to a mobile runtime without unacceptable accuracy loss.
- Compare Android on-device inference options with a private, consent-based service.
- Measure cold start, memory, latency, battery, and thermal behaviour on representative phones.
- Keep the recognition engine behind a stable interface so it can be replaced.

## Acceptance test matrix

- English, Japanese, Simplified Chinese, Traditional Chinese, Korean, Thai, Indonesian, French, German, Italian, Spanish, Latin American Spanish, Portuguese, Dutch, Russian, and Polish where catalogue/model support is verified.
- Vintage and modern cards.
- Single-card photos and supported multi-card/binder capture.
- Sleeved and unsleeved cards.
- Bright, dim, mixed, and reflective lighting.
- Perspective distortion, partial occlusion, and worn cards.
- Similar artwork, reprints, alternate languages, and similar collector numbers.

## Metrics

Track top-1 exact-print match, top-k candidate recall, wrong-language rate, false auto-add rate, manual-correction rate, and latency. Report results by language and capture condition; do not hide weak subgroups behind one overall score.

## Release rule

No silent auto-add on uncertain matches. A wrong exact-print identification is a data-integrity defect, not merely a cosmetic scanner issue.


## CardCorpus Android integration decision (12 December 2026)

The upstream reference implementation has been inspected. It is a Python 3.10+ package, not an Android SDK or hosted inference API. Its declared runtime includes PyTorch/torchvision, timm, safetensors, OpenCV, Hugging Face Hub, ONNX Runtime and ONNX. The first run downloads roughly 572 MB of model weights and index. The repository code is Apache-2.0, but the model card assigns the matcher weights the separate DINOv3 License; weights and dataset/index terms must be reviewed independently before redistribution or commercial deployment.

### Chosen integration path

Do not embed the Python environment or download model weights into the Android APK. Keep CameraX capture and the Kotlin `CardScanner` interface in Android. Put the reference scanner in a separately deployable Python inference service, initially self-hosted/private, behind an authenticated API. The Android app must only upload a scan after explicit user action and clear consent. The service returns structured candidate records; Android maps them into `CardCandidate`, runs `ScanConfidencePolicy`, and presents a confirmation screen. Manual catalogue search remains available when the service is offline, rejects a photo, or returns uncertain candidates.

This is an integration decision, not a claim that a service has been deployed. No scan is currently sent to CardCorpus or any remote endpoint, and the current camera screen only captures a local image.

### Required service contract

- Accept one JPEG/PNG image with a strict size limit and a request-selected catalogue/language scope.
- Validate MIME type, decoded dimensions, file size, authentication, rate limit and request timeout before inference.
- Run CardCorpus with the default catalogue scope first; do not blindly use `catalogs="all"` because the upstream documentation reports a material wrong-language increase for all-catalog matching.
- Return every detected card with top candidates, dataset print address, language, number, variant, similarity, quality/verification flags and detection box. Preserve upstream evidence; do not collapse similarity into a falsely calibrated probability.
- Include model/index version, processing time, and explicit warnings for unsupported/unknown prints.
- Do not persist uploaded photos by default. Keep temporary files isolated and delete them after inference, including error paths.
- Never auto-add a card based on a similarity score alone. Apply the conservative client policy and require confirmation for ambiguous results.

### Mobile acceptance gates

1. Reproduce upstream example results on the pinned model/index version.
2. Add contract tests for empty result, multiple cards, wrong-language warning, uncertain print, timeout, malformed response and server unavailable.
3. Test a real Android device over Wi-Fi and mobile data; measure upload time separately from inference time.
4. Verify no photo upload occurs before explicit scan action and no image is retained after completion.
5. Benchmark server cold start, peak RAM/VRAM, CPU fallback, concurrent requests and cost before public rollout.
6. Re-check model, index, image and dataset licences before shipping or hosting commercially.

### Current implementation status

- CameraX capture: implemented and Android CI verified.
- Kotlin scanner interface and conservative candidate policy: implemented with unit tests.
- CardCorpus Python runtime in an Android app: rejected as the initial approach due to its heavyweight Python/native dependency stack.
- Private inference service code: implemented as a deployable service scaffold, but not deployed and inference remains disabled until licensed model/index files are provisioned.
- Android HTTPS transport: implemented in `CardCorpusHttpScanner`; endpoint, short-lived token provider and per-scan consent are injected. The transport is not yet instantiated by the app.
- Response parsing and candidate review UI: implemented; candidates remain suggestions and require explicit confirmation.
- End-to-end Android connection: not yet wired or tested against a live service. No endpoint or token is configured in the app, and no card photo is uploaded.
- Card recognition in the app: not available yet.


## Candidate safety contract

Android represents CardCorpus candidate scores as raw `similarity`, not `confidence` or probability. Similarity is used only to order and filter the visible shortlist. Every candidate requires an explicit user confirmation; there is no automatic add/auto-confirm path. If no candidate meets the display floor, the user returns to manual catalogue search.
