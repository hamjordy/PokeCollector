# Catalogue and market-data source strategy

## Catalogue

Evaluate TCGdex and other maintained providers as catalogue inputs. Do not assume one API completely covers every language, historical set, regional release, or printing. The legacy Pokémon TCG API is not the foundation for a new long-lived app.

For each provider, document:
- language and set coverage
- historical and current release coverage
- printing/variant granularity
- card and set identifiers
- image availability and image-use rights
- rate limits, uptime, versioning, and deprecation policy
- commercial-use terms and attribution requirements

Use provider adapters and retain external IDs. Reconcile records using multiple fields (set, collector number, language, region, and printing attributes), with a review queue for conflicts.

## Market data

Evaluate providers such as pokemontcgapi.com and alternatives. Verify current API terms and plans directly before implementation.

A price record must preserve:
- value and currency
- provider and source URL/reference where permitted
- timestamp
- listing versus completed-sale versus estimate basis
- condition/grade and exact printing when available

Never present an unqualified estimate as a guaranteed sale value. Make stale or unavailable data visible, and do not silently substitute a different language or printing's price.

## Rights and compliance

Card images, set logos, symbols, and descriptive metadata may have separate rights and terms. Confirm permission for the app's intended use, caching, redistribution, and commercial distribution before release. PokéCollector must not imply official affiliation.

## Price-provider review — 11 December 2026

### pokemontcgapi.com

Initial review of the provider's published pages:
- It is an independent, unofficial API, not affiliated with The Pokémon Company, Nintendo, Creatures or GAME FREAK.
- Its terms permit displaying price observations inside a commercial application under the applicable plan.
- Its terms prohibit redistributing the price observations as a dataset, feed, dump or mirror. PokéCollector must display the observations in-app and must not expose a bulk export or republish the feed.
- Each observation includes provenance fields such as source, basis and observation date. Preserve these in the app UI and database.
- The provider says its card-name locales are English, French, German, Japanese, Italian, Spanish, Portuguese and Chinese. This does not meet PokéCollector's 16-language target by itself.
- The published plans list a 30-day trial with 800 credits after email verification, Developer at €29/month (50,000 credits and 30,000 distinct cards/month), Growth at €79/month (200,000 credits and no distinct-card cap), and Professional at €149/month. Prices exclude VAT and may change.
- The provider's quickstart says secret API keys must stay server-side. Never embed a live secret key in the Android APK, source repository, BuildConfig, or client logs.
- Its trial is temporary and limited. It is suitable for a technical proof of concept, not a production pricing commitment.
- The provider disclaims warranties about accuracy, freshness and suitability. A quote is an observation, not an appraisal or guaranteed sale price.

### Integration decision

Status: **candidate only — not connected**.

Do not purchase a plan or add a production API key automatically. Before production integration:
1. Confirm the provider's current source attribution and minimum-delay rules for every price source we intend to display.
2. Confirm that the desired region, language, exact printing, finish, edition and condition can be matched without substituting a different printing.
3. Build a small authenticated server-side proxy so the secret key never ships in the Android app. The proxy should enforce per-user limits, cache responses, use ETags where available, and return only fields the app needs.
4. Keep a provider adapter boundary so another pricing source can be added or substituted without changing the collection domain model.
5. Show source, observation date, currency, basis (asking/listing vs completed sale), condition and printing match status beside every value.
6. If no exact language/printing match exists, show “geen betrouwbare prijs beschikbaar” rather than borrowing a price from another version.

### Current app state

The market-value screen currently calculates an estimated total from manually entered EUR asking-price observations. It is not connected to a live provider. This manual mode remains available as a fallback and must remain clearly labelled.
