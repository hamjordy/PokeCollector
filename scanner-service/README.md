# PokéCollector private scanner service

This is the first server-side integration boundary for the selected CardCorpus
scanner. It is deliberately **not a working card-recognition service yet**.

## Current behaviour

- `GET /health` reports service health and `inference_ready: false`.
- `POST /v1/scan` requires a bearer token and JSON containing `mime_type`
  and `image_base64`.
- Only JPEG/PNG signatures are accepted; decoded images are limited to 8 MiB.
- Uploaded bytes are validated in memory and are not written to disk.
- A valid scan currently returns HTTP 503 `inference_not_configured`.

## Run locally

```powershell
$env:SCANNER_API_TOKEN = "replace-with-a-long-random-secret"
$env:SCANNER_HOST = "127.0.0.1"
$env:SCANNER_PORT = "8081"
python -m src.server
```

The service must remain private and use HTTPS behind a trusted reverse proxy
before any Android client is allowed to send photographs.

## Before enabling inference

Pin and review the upstream CardCorpus code, model weights, index and dataset
licences separately. Reproduce upstream test examples, add model/index version
metadata, implement bounded inference timeouts and rate limits, and test memory,
CPU fallback and concurrent requests. Do not map raw similarity to a calibrated
probability. Keep client confirmation mandatory until exact-print accuracy is
measured on a representative test set.
