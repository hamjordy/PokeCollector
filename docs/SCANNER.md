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
