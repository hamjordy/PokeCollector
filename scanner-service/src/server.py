"""Private CardCorpus scanner API boundary.

The inference adapter is intentionally unavailable until upstream model/index
licensing and runtime setup have been verified. This server never stores images.
"""
from __future__ import annotations

import base64
import binascii
import json
import os
import hmac
import threading
import time
from collections import defaultdict, deque
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MAX_IMAGE_BYTES = 8 * 1024 * 1024
MAX_REQUEST_BYTES = ((MAX_IMAGE_BYTES + 2) // 3) * 4 + 64 * 1024
RATE_LIMIT_REQUESTS = 20
RATE_LIMIT_WINDOW_SECONDS = 60
_rate_lock = threading.Lock()
_rate_events: dict[str, deque[float]] = defaultdict(deque)


def allow_request(client: str, now: float | None = None) -> bool:
    """Small per-process rate limit; production should also limit at the proxy."""
    current = time.monotonic() if now is None else now
    with _rate_lock:
        events = _rate_events[client]
        while events and current - events[0] >= RATE_LIMIT_WINDOW_SECONDS:
            events.popleft()
        if len(events) >= RATE_LIMIT_REQUESTS:
            return False
        events.append(current)
        return True

ALLOWED_MIME = {"image/jpeg": (b"\xff\xd8\xff",), "image/png": (b"\x89PNG\r\n\x1a\n",)}


def validate_image(mime_type: str, encoded: str) -> bytes:
    if mime_type not in ALLOWED_MIME:
        raise ValueError("Only JPEG and PNG images are accepted.")
    try:
        image = base64.b64decode(encoded, validate=True)
    except (binascii.Error, ValueError) as exc:
        raise ValueError("Image must be valid base64.") from exc
    if not image:
        raise ValueError("Image is empty.")
    if len(image) > MAX_IMAGE_BYTES:
        raise ValueError("Image exceeds the 8 MiB limit.")
    if not any(image.startswith(signature) for signature in ALLOWED_MIME[mime_type]):
        raise ValueError("Image content does not match its MIME type.")
    return image


class Handler(BaseHTTPRequestHandler):
    server_version = "PokeCollectorScanner/0.1"

    def _send(self, status: int, payload: dict) -> None:
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self) -> None:
        if self.path != "/health":
            self._send(404, {"error": "not_found"})
            return
        self._send(200, {"status": "ok", "inference_ready": False})

    def do_POST(self) -> None:
        if self.path != "/v1/scan":
            self._send(404, {"error": "not_found"})
            return
        expected = os.environ.get("SCANNER_API_TOKEN", "")
        supplied = self.headers.get("Authorization", "")
        if not expected or not hmac.compare_digest(supplied, f"Bearer {expected}"):
            self._send(401, {"error": "unauthorized"})
            return
        raw_length = self.headers.get("Content-Length", "")
        try:
            length = int(raw_length)
        except ValueError:
            self._send(411, {"error": "content_length_required"})
            return
        if length <= 0 or length > MAX_REQUEST_BYTES:
            self._send(413, {"error": "request_too_large"})
            return
        if self.headers.get("Content-Type", "").split(";")[0].strip().lower() != "application/json":
            self._send(415, {"error": "application_json_required"})
            return
        try:
            body = self.rfile.read(length)
            if len(body) != length:
                self._send(400, {"error": "incomplete_request"})
                return
            payload = json.loads(body)
            validate_image(payload.get("mime_type", ""), payload.get("image_base64", ""))
        except (json.JSONDecodeError, AttributeError, TypeError, ValueError) as exc:
            self._send(400, {"error": "invalid_image", "message": str(exc)})
            return

        # Do not pretend recognition works until the pinned CardCorpus runtime
        # and model/index licences have passed validation and the adapter exists.
        self._send(503, {
            "error": "inference_not_configured",
            "message": "CardCorpus inference is not installed on this service yet.",
            "retryable": False,
        })

    def log_message(self, format: str, *args) -> None:
        # Avoid logging request bodies, tokens, or user image data.
        super().log_message(format, *args)


def main() -> None:
    host = os.environ.get("SCANNER_HOST", "127.0.0.1")
    port = int(os.environ.get("SCANNER_PORT", "8081"))
    ThreadingHTTPServer((host, port), Handler).serve_forever()


if __name__ == "__main__":
    main()
