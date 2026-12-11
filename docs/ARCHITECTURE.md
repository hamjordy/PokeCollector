# Architecture proposal

## Product shape

PokéCollector is a collector-management application, not a TCG battle simulator.

### Android application

Proposed baseline:
- Kotlin
- Jetpack Compose
- Material 3 with a distinct, polished collector-focused visual system
- Room for local collection data
- Repository/domain layers so data providers can be replaced
- CameraX for capture
- WorkManager for deferred catalogue and price refreshes
- Secure storage for credentials and user tokens

The exact Android SDK and dependency versions will be pinned when the build scaffold is created and checked against the current stable toolchain.

### Core modules

- `app`: navigation, screens, application composition
- `core:model`: canonical card, set, printing, language, and collection models
- `core:database`: Room entities, migrations, DAOs
- `core:network`: provider clients and resilient networking
- `feature:collection`: collection, duplicates, favourites, filters
- `feature:search`: catalogue search and card detail
- `feature:scanner`: camera capture, recognition orchestration, confirmation
- `feature:wishlist`: wishlist and missing-card tracking
- `feature:sets`: set browser and completion
- `feature:portfolio`: price history and collection estimates
- `scanner:inference`: isolated scanner runtime/integration boundary

## Canonical card identity

A card name alone is not a unique identifier. Model at least:
- Pokémon/card identity
- set identity and release region
- collector number and total-set numbering where known
- language and locale
- rarity
- finish/foil treatment
- edition or print-run markers when distinguishable
- source identifiers and source provenance

Keep a canonical internal ID while preserving every provider's external IDs. Avoid merging two printings solely because artwork or card name matches.

## Market values

Store observations rather than overwriting a single price:
- amount and currency
- source/provider
- observation timestamp
- market basis (listing, sold/completed sale, or provider estimate)
- condition, grade, and printing scope when supplied

Show source and freshness in the UI. Do not mix graded and raw-card prices or different printings without an explicit explanation.

## Reliability and privacy

- Scanner confidence and evidence are retained for diagnostics.
- Uncertain matches require user confirmation.
- Collection remains usable when price or catalogue providers are unavailable.
- Do not upload camera images by default; any cloud recognition path must be explicit and documented.
- Never commit API keys or personal collection data.
