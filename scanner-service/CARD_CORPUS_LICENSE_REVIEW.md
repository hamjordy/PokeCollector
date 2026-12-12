# CardCorpus third-party and model licence review

Review date: 12 December 2026  
PokéCollector status: **NOT CLEARED FOR PRODUCTION DISTRIBUTION OR PUBLIC HOSTING**

This is a technical inventory of upstream declarations, not legal advice or a conclusion that Pokémon-related assets may be used commercially.

## Reviewed upstream components

| Component | Upstream-declared terms | PokéCollector decision |
|---|---|---|
| CardCorpus Python source at f5363cb51363078b3e58a568ddededacec24a820 | Apache License 2.0; upstream package also ships LICENSE and NOTICE | Retain LICENSE and NOTICE if the code is installed, copied, modified or redistributed. |
| Matcher weights (models/matcher.safetensors) | Separate Meta DINOv3 License; not Apache-2.0 | **Blocked** until the exact licence text, use rights, attribution obligations and deployment/redistribution conditions are reviewed and approved. |
| Other model weights and pipeline.json | Apache License 2.0, according to the Hugging Face model card | Preserve applicable notices and verify the exact file-to-licence mapping against the pinned model snapshot before use. |
| Fingerprint index | Creative Commons Attribution 4.0 (CC BY 4.0), according to the model card | Attribution and any share/redistribution obligations must be implemented; verify the exact snapshot and underlying dataset terms. |
| Card artwork, card text and derived dataset material | Upstream NOTICE identifies Pokémon-related rights holders; the scanner software licence does not grant those rights | **Blocked** pending separate review of dataset provenance, image rights, database/index rights and intended commercial use. |
| edition-stamp.png | Upstream NOTICE says it is a mean of stamps cropped from card pictures | **Blocked** pending review of the underlying card-image rights and whether this derived template can be hosted/distributed. |

Sources reviewed:
- https://github.com/cardcorpus/pokemon-card-scanner/tree/f5363cb51363078b3e58a568ddededacec24a820
- https://github.com/cardcorpus/pokemon-card-scanner/blob/f5363cb51363078b3e58a568ddededacec24a820/pyproject.toml
- https://github.com/cardcorpus/pokemon-card-scanner/blob/f5363cb51363078b3e58a568ddededacec24a820/NOTICE
- https://huggingface.co/cardcorpus/pokemon-card-scanner
- https://www.cardcorpus.com/docs/scanner

## Runtime dependency inventory

The pinned source declares Python >=3.10 and these direct runtime constraints:

- numpy>=1.26
- pillow>=10
- torch>=2.4
- torchvision>=0.19
- timm==1.0.30
- safetensors>=0.4
- opencv-python-headless>=5.0
- huggingface_hub>=0.24
- onnxruntime>=1.18
- onnx>=1.16

Optional OCR extra:
- rapidocr>=3.4 on non-macOS
- pyobjc-framework-Vision>=10 on macOS

These are upstream minimum-version constraints, **not a reproducible deployment lock**. Do not generate a guessed lock from the minimums. A deployment lock must be resolved and tested on the chosen operating system, Python patch release and CPU architecture, then include hashes for every wheel and the exact CardCorpus source artifact. The model/index must be a separate immutable snapshot with per-file SHA-256 hashes and a recorded upstream revision. The application must never download or update weights on an HTTP request.

## Model/index size and performance

The model card describes the whole Hugging Face repository as approximately 572 MB. This is a repository-level estimate, not a measured installed footprint. Measure an actual clean download, extracted disk usage, peak resident memory, cold-start time, steady-state latency and concurrent-request behaviour on the intended host before sizing production infrastructure.

The published evaluation is upstream-reported, not independently reproduced by PokéCollector. The model card reports weaker exact-print results for phone photos and varied real-world photos than for full-resolution binder pages. The index snapshot described by the model card covers cards through 27 November 2026; later releases require an updated, revalidated index.

## Release blockers

- [ ] Legal review of the exact DINOv3 licence and intended commercial/service use.
- [ ] Legal review of CardCorpus dataset, fingerprint index, artwork, text and derived assets.
- [ ] Confirm attribution text and where it must appear in the app, service and documentation.
- [ ] Pin immutable model/index repository revision and SHA-256 every downloaded file.
- [ ] Produce a complete OS/architecture-specific dependency lock with wheel hashes.
- [ ] Rebuild the environment from a clean machine using only the lock and verified model snapshot.
- [ ] Measure disk, RAM, CPU, cold start, latency and concurrent request limits.
- [ ] Reproduce upstream examples and build PokéCollector's labelled exact-print test set.
- [ ] Keep manual confirmation mandatory; do not treat similarity as probability.
- [ ] Complete privacy, HTTPS, authentication, retention and operational security review.

## Current safety decision

The CardCorpus adapter remains opt-in and the HTTP endpoint returns 503 inference_not_configured by default. No model is downloaded by the service, no Android photo upload is wired, and no card recognition is available in the app. Do not enable SCANNER_INFERENCE_ENABLED or expose this service publicly until every applicable release blocker is closed.
