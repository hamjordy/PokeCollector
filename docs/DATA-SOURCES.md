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
