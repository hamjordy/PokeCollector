# PokéCollector price proxy

A dependency-free Node.js 20+ backend skeleton for the future market-price integration.

## Current safety status

- No pricing provider is connected.
- No API key is required or accepted by the Android client.
- Authenticated lookup requests return HTTP 503 until a provider adapter is deliberately configured.
- The proxy never fabricates or estimates prices.
- The JWT verifier expects short-lived HS256 tokens with `sub`, `aud=pokecollector-api`, and `exp`. Token issuance and key rotation must be provided by a trusted authentication service before public deployment.

## Run locally

```sh
cd backend
npm test
APP_JWT_SECRET="replace-with-a-long-random-secret" npm start
```

Health: `GET /health`

Lookup: `POST /v1/prices/lookup`

## Before production

1. Choose and configure a real authentication/token-issuing service. Do not ship a shared secret in the Android app.
2. Implement a provider adapter after reviewing its current contract, supported locales, cache policy and attribution requirements.
3. Put provider credentials in the hosting platform's secret manager.
4. Add distributed rate limiting, request IDs, monitoring, TLS termination, and a privacy/retention policy.
5. Deploy to staging and run the security and integration test matrix.
6. Only enable the Android refresh feature after exact-printing and failure-mode tests pass.

The in-memory rate limiter is a local safety guard, not a production distributed limiter.
