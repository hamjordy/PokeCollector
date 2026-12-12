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
from urllib.parse import urlsplit
from threading import BoundedSemaphore

from src.cardcorpus_adapter import CardCorpusAdapter

_adapter: CardCorpusAdapter | None = None
_adapter_lock = threading.Lock()

MAX_IMAGE_BYTES = 8 * 1024 * 1024
MAX_REQUEST_BYTES = ((MAX_IMAGE_BYTES + 2) // 3) * 4 + 64 * 1024
RATE_LIMIT_REQUESTS = 20
RATE_LIMIT_WINDOW_SECONDS = 60
MAX_IMAGE_WIDTH = 12000
MAX_IMAGE_HEIGHT = 12000
MIN_IMAGE_EDGE = 64
MAX_CONCURRENT_REQUESTS = 4
REQUEST_SOCKET_TIMEOUT_SECONDS = 15
RATE_LIMIT_CLEANUP_INTERVAL_SECONDS = 60
_rate_lock = threading.Lock()
_rate_events: dict[str, deque[float]] = defaultdict(deque)
_last_rate_cleanup = 0.0


def allow_request(client: str, now: float | None = None) -> bool:
    """Small per-process rate limit; production should also limit at the proxy."""
    global _last_rate_cleanup
    current = time.monotonic() if now is None else now
    with _rate_lock:
        # Drop inactive client buckets periodically so spoofed/rotating client
        # addresses cannot grow this in-memory limiter without bound.
        if current - _last_rate_cleanup >= RATE_LIMIT_CLEANUP_INTERVAL_SECONDS:
            expired = [
                address for address, timestamps in _rate_events.items()
                if not timestamps or current - timestamps[-1] >= RATE_LIMIT_WINDOW_SECONDS
            ]
            for address in expired:
                del _rate_events[address]
            _last_rate_cleanup = current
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
    validate_dimensions(mime_type, image)
    return image


def image_dimensions(mime_type: str, image: bytes) -> tuple[int, int]:
    """Read dimensions from image headers without fully decoding the image."""
    if mime_type == "image/png":
        if len(image) < 24 or image[12:16] != b"IHDR":
            raise ValueError("PNG header is incomplete.")
        width = int.from_bytes(image[16:20], "big")
        height = int.from_bytes(image[20:24], "big")
        return width, height

    # JPEG dimensions are stored in a Start Of Frame segment.
    offset = 2
    while offset + 4 <= len(image):
        if image[offset] != 0xFF:
            offset += 1
            continue
        while offset < len(image) and image[offset] == 0xFF:
            offset += 1
        if offset >= len(image):
            break
        marker = image[offset]
        offset += 1
        if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7 or marker == 0x01:
            continue
        if offset + 2 > len(image):
            break
        segment_length = int.from_bytes(image[offset:offset + 2], "big")
        if segment_length < 2 or offset + segment_length > len(image):
            break
        if marker in (0xC0, 0xC1, 0xC2, 0xC3, 0xC5, 0xC6, 0xC7, 0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF):
            if segment_length < 7:
                break
            height = int.from_bytes(image[offset + 3:offset + 5], "big")
            width = int.from_bytes(image[offset + 5:offset + 7], "big")
            return width, height
        offset += segment_length
    raise ValueError("JPEG dimensions could not be read.")


def validate_dimensions(mime_type: str, image: bytes) -> None:
    width, height = image_dimensions(mime_type, image)
    if width < MIN_IMAGE_EDGE or height < MIN_IMAGE_EDGE:
        raise ValueError("Image dimensions are too small.")
    if width > MAX_IMAGE_WIDTH or height > MAX_IMAGE_HEIGHT:
        raise ValueError("Image dimensions exceed the 12000 pixel limit.")


class Handler(BaseHTTPRequestHandler):
    server_version = "PokeCollectorScanner/0.1"

    def setup(self) -> None:
        super().setup()
        # Prevent clients from holding a worker indefinitely while sending a body.
        self.connection.settimeout(REQUEST_SOCKET_TIMEOUT_SECONDS)

    def _send(self, status: int, payload: dict) -> None:
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self) -> None:
        if urlsplit(self.path).path != "/health":
            self._send(404, {"error": "not_found"})
            return
        self._send(200, {"status": "ok", "inference_ready": False})

    def do_POST(self) -> None:
        if urlsplit(self.path).path != "/v1/scan":
            self._send(404, {"error": "not_found"})
            return
        expected = os.environ.get("SCANNER_API_TOKEN", "")
        supplied = self.headers.get("Authorization", "")
        if not expected or not hmac.compare_digest(supplied, f"Bearer {expected}"):
            self._send(401, {"error": "unauthorized"})
            return
        if not allow_request(self.client_address[0]):
            self._send(429, {"error": "rate_limited", "retry_after_seconds": RATE_LIMIT_WINDOW_SECONDS})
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
            if not isinstance(payload, dict):
                raise ValueError("Request body must be a JSON object.")
            image_bytes = validate_image(payload.get("mime_type", ""), payload.get("image_base64", ""))
        except (json.JSONDecodeError, AttributeError, TypeError, ValueError) as exc:
            self._send(400, {"error": "invalid_image", "message": str(exc)})
            return

        # Inference is opt-in and requires a pre-provisioned local model/index.
        # No model download is triggered by an untrusted HTTP request.
        global _adapter
        if os.environ.get("SCANNER_INFERENCE_ENABLED", "").lower() != "true":
            self._send(503, {
                "error": "inference_not_configured",
                "message": "Card recognition is not enabled on this service.",
                "retryable": False,
            })
            return
        weights_path = os.environ.get("CARD_CORPUS_WEIGHTS_PATH", "")
        if not weights_path:
            self._send(503, {"error": "inference_not_configured", "retryable": False})
            return
        try:
            if _adapter is None:
                with _adapter_lock:
                    if _adapter is None:
                        _adapter = CardCorpusAdapter(weights_path)
            result = _adapter.scan(image_bytes)
            self._send(200, result)
        except Exception:
            # Do not expose local paths, model internals, or uploaded image data.
            self._send(503, {
                "error": "inference_unavailable",
                "message": "Card recognition is temporarily unavailable.",
                "retryable": True,
            })

    def log_message(self, format: str, *args) -> None:
        # Avoid logging request bodies, tokens, or user image data.
        super().log_message(format, *args)


class BoundedThreadingHTTPServer(ThreadingHTTPServer):
    """Bound worker creation so concurrent uploads cannot exhaust the host."""

    daemon_threads = True
    request_queue_size = 16

    def __init__(self, server_address, request_handler_class):
        self._request_slots = BoundedSemaphore(MAX_CONCURRENT_REQUESTS)
        super().__init__(server_address, request_handler_class)

    def process_request(self, request, client_address) -> None:
        if not self._request_slots.acquire(blocking=False):
            try:
                request.sendall(
                    b"HTTP/1.1 503 Service Unavailable\r\n"
                    b"Connection: close\r\n"
                    b"Content-Length: 0\r\n\r\n"
                )
            except OSError:
                pass
            finally:
                self.shutdown_request(request)
            return
        try:
            super().process_request(request, client_address)
        except Exception:
            self._request_slots.release()
            raise

    def process_request_thread(self, request, client_address) -> None:
        try:
            super().process_request_thread(request, client_address)
        finally:
            self._request_slots.release()


def main() -> None:
    host = os.environ.get("SCANNER_HOST", "127.0.0.1")
    port = int(os.environ.get("SCANNER_PORT", "8081"))
    BoundedThreadingHTTPServer((host, port), Handler).serve_forever()


if __name__ == "__main__":
    main()
