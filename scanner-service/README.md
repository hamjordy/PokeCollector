# PokéCollector private scanner service

This is the first server-side integration boundary for the selected CardCorpus
scanner. It now contains a lazy CardCorpus adapter, but recognition remains **disabled by default** until a compatible local model/index is provisioned and licence gates are cleared.

## Current behaviour

- `GET /health` reports service health and `inference_ready: false`.
- `POST /v1/scan` requires a bearer token and JSON containing `mime_type`
  and `image_base64`.
- Only JPEG/PNG signatures are accepted; decoded images are limited to 8 MiB.
- Uploaded bytes are validated in memory and are not written to disk.
- A valid scan returns HTTP 503 `inference_not_configured` unless `SCANNER_INFERENCE_ENABLED=true`, `CARD_CORPUS_WEIGHTS_PATH` points to a pre-provisioned local model/index, and `CARD_CORPUS_MANIFEST_PATH` points to a manifest that verifies every listed file. No request can trigger a model download.

## Run locally

```powershell
$env:SCANNER_API_TOKEN = "replace-with-a-long-random-secret"
$env:SCANNER_HOST = "127.0.0.1"
$env:SCANNER_PORT = "8081"
python -m src.server
```

The service must remain private and use HTTPS behind a trusted reverse proxy
before any Android client is allowed to send photographs.

## Upstream CardCorpus interface (reviewed 12 December 2026)

The upstream GitHub project currently declares package version `1.2.1` and Python `>=3.10`. Its public API is:

```python
from cardcorpus_scanner import Scanner

scanner = Scanner.load()
result = scanner.scan(image)  # path or PIL image
```

The result contains `cards[]`, each with `box`, `conf`, `candidates[]`, `number_read`, `quality`, `language_check`, and related evidence. Each candidate includes a CardCorpus print address, name, set, number, language, variant and raw similarity. Similarity is not a calibrated probability. The integration must preserve upstream quality flags and candidate ordering rather than inventing confidence values.

The upstream dependency stack is substantial: PyTorch, torchvision, timm (pinned upstream to 1.0.30), OpenCV, ONNX Runtime, safetensors, Pillow, NumPy and Hugging Face Hub. The first model/index download is reported differently across upstream pages (about 335 MB in the repository README; larger figures have appeared in model documentation), so deployment sizing must be measured from a clean install rather than hard-coded.

See [CARD_CORPUS_INTEGRATION.md](CARD_CORPUS_INTEGRATION.md) for the adapter contract and [CARD_CORPUS_LICENSE_REVIEW.md](CARD_CORPUS_LICENSE_REVIEW.md) for the model, dataset and dependency licence gates.

## Before enabling inference

Pin and review the upstream CardCorpus code, model weights, index and dataset
licences separately. Reproduce upstream test examples, add model/index version
metadata, implement bounded inference timeouts and rate limits, and test memory,
CPU fallback and concurrent requests. Do not map raw similarity to a calibrated
probability. Keep client confirmation mandatory until exact-print accuracy is
measured on a representative test set.


## Windows PC: first local smoke test

The repository includes `windows/run-local.ps1` for a safe first start on a
Windows 10/11 PC:

1. Install Python 3.12 (64-bit). If Windows Package Manager is available, run
   `winget install -e --id Python.Python.3.12` in PowerShell; otherwise use
   the installer from [python.org](https://www.python.org/downloads/windows/)
   and enable the option to add Python to PATH. Close and reopen PowerShell,
   then verify with `py -3.12 --version`.
2. Download the repository ZIP from GitHub and extract it, or clone the repository.
3. Open PowerShell in the extracted repository folder and run:

   ```powershell
   Set-ExecutionPolicy -Scope Process Bypass
   .\scanner-service\windows\install-and-run.ps1
   ```

   The script creates an isolated `.venv`, runs the scanner unit tests, checks
   that port 8081 is free, and starts the service only if the tests pass.
4. Open `http://127.0.0.1:8081/health` on that same PC. The response should
   report `status: ok` and `inference_ready: false`.
5. Stop the service with Ctrl+C.

This is only a local health check: the script binds to loopback, creates a
temporary in-memory API token, and explicitly keeps inference disabled. It
does not install model weights, upload photos, expose a LAN/public port, or
connect the Android app. Do not change the host to `0.0.0.0` or forward router
ports. A later step must set up authenticated HTTPS access (for example through
a private network tunnel) before Android can connect safely.
