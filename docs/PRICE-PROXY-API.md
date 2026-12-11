# Secure market-price proxy contract

Status: design contract only. No backend has been deployed and no provider API key is configured.

## Security boundary

- Android talks only to the PokéCollector backend over HTTPS.
- The provider's secret API key is stored in the backend's secret manager.
- Never put provider keys in the APK, Android resources, Gradle properties committed to Git, BuildConfig, local preferences, or logs.
- The backend authenticates app users with short-lived user tokens. It must not accept a provider key from the client.
- Apply per-user and per-IP rate limits, request-size limits, timeouts, and bounded concurrency.
- Do not send collection names, notes, photos, or unrelated personal data to the price provider.

## Endpoint

### POST /v1/prices/lookup

Headers:
- Authorization: Bearer <short-lived-user-token>
- Content-Type: application/json
- Accept: application/json

Request:
```json
{
  "currency": "EUR",
  "printings": [
    {
      "localPrintingId": "local-id",
      "providerCardId": "provider-id",
      "setId": "set-id",
      "collectorNumber": "012/100",
      "language": "ENGLISH",
      "finish": "HOLO",
      "edition": "UNLIMITED"
    }
  ]
}
```

The client sends only known identity fields and the provider ID already mapped to that exact printing. Do not send card images or collection quantities.

Response:
```json
{
  "provider": "provider-key",
  "fetchedAtEpochMillis": 1800000000000,
  "quotes": [
    {
      "localPrintingId": "local-id",
      "providerCardId": "provider-id",
      "setId": "set-id",
      "collectorNumber": "012/100",
      "language": "ENGLISH",
      "finish": "HOLO",
      "edition": "UNLIMITED",
      "amount": 12.5,
      "currency": "EUR",
      "source": "provider source",
      "observedAtEpochMillis": 1799999900000,
      "basis": "ASKING",
      "condition": "NEAR_MINT",
      "sampleCount": 4
    }
  ]
}
```

The server must return only quote fields actually supplied by the provider. It must not manufacture language, finish, edition, condition, sample count, or sold-price basis from assumptions. Missing identity dimensions result in no exact quote, not a guessed match.

## Error responses

- 401: missing/expired app-user token.
- 403: account is not permitted to use price refresh.
- 413: request exceeds configured batch size.
- 429: rate limit; include Retry-After.
- 502/503: provider unavailable or upstream failure.
- 200 with an empty quotes array: no exact supported price is available.

The Android app must retain existing locally stored observations when a refresh fails.

## Data handling

- Cache only where provider terms permit; key cache entries by provider card ID, locale, currency, condition and printing variant.
- Honour provider attribution, freshness and caching requirements.
- Keep listing/asking, completed-sale and estimate bases distinct.
- Persist provider source, timestamp, currency, condition and exact printing metadata.
- Never combine graded and raw-card prices.
- Do not use another language or finish as fallback.
- Do not expose a bulk price feed or dataset export.
- Log request IDs and aggregate error metrics, never secrets or unnecessary user data.

## Rollout gates

1. Choose backend host and authentication model.
2. Review provider's current contract, attribution and cache rules.
3. Deploy staging proxy with secret manager and rate limits.
4. Test no-key, expired-token, rate-limit, timeout, empty-result and malformed-response paths.
5. Test exact language/finish/edition matching against a multilingual fixture set.
6. Only then enable a user-visible refresh button behind a feature flag.
