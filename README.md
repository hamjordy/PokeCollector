# PokéCollector

A dedicated Pokémon Trading Card Game collection manager. PokéCollector is a collector-first Android app, with iOS planned for a later phase.

> This project is independent and is not affiliated with, endorsed by, or sponsored by The Pokémon Company, Nintendo, or Creatures Inc.

## Product goals

- Manage a personal collection, wishlist, duplicates, favourites, and missing cards.
- Track set completion, card counts, and estimated collection value.
- Identify cards with a reliable, multilingual camera-scanning workflow.
- Preserve exact print identity: language, set, collector number, rarity, finish, edition, and other known variants.
- Support historical releases beginning with the Japanese TCG launch in 1996, current releases, and a maintainable path for future sets.

## Scanner direction

**Selected foundation: CardCorpus.** It is a Python-based scanner project, not a drop-in Android SDK. Integration must be validated before choosing the final deployment path.

Planned recognition flow:
1. Detect the card and correct perspective.
2. Retrieve visual-similarity candidates.
3. Read collector number and relevant text with OCR.
4. detect/verify language and printing details.
5. Rank candidates and expose confidence.
6. Ask for confirmation when confidence is below the acceptance threshold; never silently add an uncertain match.
7. Offer manual search as a reliable fallback.

The scanner must be tested on real phone photos, different lighting, sleeves, languages, vintage cards, and visually similar variants. Card condition is recorded separately and must not be inferred from the scan.

## Initial delivery principles

- Android first; iOS architecture should remain possible without delaying Android.
- Offline-friendly collection storage and graceful sync design.
- Clear provenance and timestamps for market-price data.
- No claim that an estimate is a guaranteed sale price.
- Verify API terms, image rights, model licences, and attribution requirements before release.
- Automated checks and documented manual test gates before release.

## Project status

The repository has been initialized with the product brief and technical planning documents. Implementation begins after architecture and data-source validation.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Roadmap and quality gates](docs/ROADMAP.md)
- [Scanner evaluation](docs/SCANNER.md)
- [Catalogue and market data](docs/DATA-SOURCES.md)
