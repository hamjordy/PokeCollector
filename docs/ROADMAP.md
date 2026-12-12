# Roadmap and quality gates

## Phase 0 — Repository and product definition
- [x] Create dedicated repository.
- [x] Record product scope and selected scanner foundation.
- [x] Establish architecture, data-source, and scanner evaluation documents.
- [ ] Confirm visibility and contribution/security settings.

## Phase 1 — Technical validation
- [ ] Validate CardCorpus model and pipeline licence for intended distribution.
- [ ] Benchmark CardCorpus on representative Android-device photos.
- [ ] Decide on-device inference versus a user-consented service architecture.
- [ ] Validate catalogue coverage and provider terms.
- [ ] Validate pricing coverage, provenance, and refresh limits.
- [ ] Select minimum Android SDK and stable build toolchain.

**Gate:** no production scanner or pricing integration until licensing, device performance, and data quality are documented.

## Phase 2 — Android foundation
- [ ] Create Kotlin/Compose project and reproducible Gradle build.
- [ ] Add navigation, theme, design tokens, and accessibility baseline.
- [ ] Add Room schema and migration tests.
- [ ] Add CI build, lint, and unit-test workflow.

**Gate:** clean build and automated checks pass on the default branch.

## Phase 3 — Catalogue and collection
- [ ] Canonical card/set/printing schema.
- [ ] Provider adapters with source provenance.
- [ ] Search, card details, and manual add.
- [ ] Collection, wishlist, duplicates, favourites.
- [ ] Set completion and missing-card calculations.

**Gate:** exact printing/language is preserved through add, edit, export, and restore tests.

## Phase 4 — Scanner
- [ ] Camera capture and card boundary correction.
- [ ] CardCorpus integration proof of concept.
- [ ] OCR, language verification, and candidate ranking.
- [ ] Confidence thresholds and manual confirmation.
- [ ] Manual search fallback.
- [ ] Real-device test matrix across languages, lighting, sleeves, and variants.

**Gate:** publish measured precision/recall by test group; uncertain matches must not be auto-added.

## Phase 5 — Market value
- [ ] Price observations with timestamps and provider attribution.
- [ ] Per-printing/condition matching where source data supports it.
- [ ] Card and collection value summaries.
- [ ] Stale/missing-price states and currency handling.

**Gate:** no misleading single-value display when condition, printing, or source basis is unknown.

## Phase 6 — Release hardening
- [ ] Accessibility, performance, crash, and offline testing.
- [ ] Backup/export and restore verification.
- [ ] Privacy policy, terms, attribution, and store assets.
- [ ] Closed testing and defect triage.
- [ ] Release only when all critical gates are green.

## Later
- iOS client after Android product and data contracts are stable.


## Catalogue implementation progress — 12 December 2026

- [x] TCGdex adapter for the supported language/locale allowlist.
- [x] Language-separated set and card persistence in Room.
- [x] Synchronize set lists and card lists, with per-language request failures surfaced.
- [x] Fetch and cache extended card details, including provider variant flags.
- [x] Audit cached card counts against provider set counts; distinguish complete, incomplete, not-yet-synced and unknown-count sets.
- [ ] Verify real-world coverage for every locale and historical release against independent checklists.
- [ ] Convert provider variant flags into distinct, selectable printing records before collection add.
- [ ] Add explicit regional promo/stamp/edition reconciliation where provider data is incomplete.

**Important:** a green Android build confirms compilation and automated tests only. It does not certify TCGdex's worldwide catalogue completeness. Do not publish a 100% catalogue claim based on provider counts alone.
