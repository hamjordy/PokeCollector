import base64
import unittest

import src.server as scanner_server
from src.server import MAX_IMAGE_BYTES, RATE_LIMIT_REQUESTS, _rate_events, allow_request, image_dimensions, validate_image


class ImageValidationTests(unittest.TestCase):
    def test_rate_limit_allows_twenty_requests_then_blocks(self):
        client = "unit-test-rate-limit"
        for index in range(RATE_LIMIT_REQUESTS):
            self.assertTrue(allow_request(client, now=100.0 + index * 0.01))
        self.assertFalse(allow_request(client, now=101.0))
        self.assertTrue(allow_request(client, now=161.0))

    def test_rate_limit_discards_inactive_client_buckets(self):
        stale_client = "unit-test-stale-client"
        active_client = "unit-test-active-client"
        # HTTP tests may have populated the limiter using the real monotonic
        # clock. Reset shared state so injected timestamps use one test clock.
        with scanner_server._rate_lock:
            scanner_server._rate_events.clear()
            scanner_server._last_rate_cleanup = 0.0
        self.assertTrue(allow_request(stale_client, now=1000.0))
        self.assertTrue(allow_request(active_client, now=1061.0))
        self.assertNotIn(stale_client, _rate_events)

    def test_reads_png_dimensions(self):
        png = b"\x89PNG\r\n\x1a\n" + b"\x00\x00\x00\x0dIHDR" + (640).to_bytes(4, "big") + (480).to_bytes(4, "big")
        self.assertEqual(image_dimensions("image/png", png), (640, 480))

    def test_rejects_tiny_png_dimensions(self):
        png = b"\x89PNG\r\n\x1a\n" + b"\x00\x00\x00\x0dIHDR" + (20).to_bytes(4, "big") + (20).to_bytes(4, "big")
        with self.assertRaisesRegex(ValueError, "too small"):
            validate_image("image/png", base64.b64encode(png).decode())

    def test_rejects_excessive_png_dimensions(self):
        png = b"\x89PNG\r\n\x1a\n" + b"\x00\x00\x00\x0dIHDR" + (13000).to_bytes(4, "big") + (500).to_bytes(4, "big")
        with self.assertRaisesRegex(ValueError, "12000 pixel"):
            validate_image("image/png", base64.b64encode(png).decode())

    def test_accepts_jpeg_signature(self):
        image = b"\xff\xd8\xff\xc0\x00\x11\x08\x01\xe0\x02\x80\x03\x01\x11\x00\x02\x11\x00\x03\x11\x00\xff\xd9"
        self.assertEqual(validate_image("image/jpeg", base64.b64encode(image).decode()), image)

    def test_accepts_png_signature(self):
        image = b"\x89PNG\r\n\x1a\n" + b"\x00\x00\x00\x0dIHDR" + (640).to_bytes(4, "big") + (480).to_bytes(4, "big")
        self.assertEqual(validate_image("image/png", base64.b64encode(image).decode()), image)

    def test_rejects_mime_mismatch(self):
        with self.assertRaisesRegex(ValueError, "does not match"):
            validate_image("image/jpeg", base64.b64encode(b"not jpeg").decode())

    def test_rejects_unsupported_mime(self):
        with self.assertRaisesRegex(ValueError, "Only JPEG and PNG"):
            validate_image("image/webp", base64.b64encode(b"image").decode())

    def test_rejects_invalid_base64(self):
        with self.assertRaisesRegex(ValueError, "valid base64"):
            validate_image("image/jpeg", "not base64!")

    def test_rejects_empty_image(self):
        with self.assertRaisesRegex(ValueError, "empty"):
            validate_image("image/jpeg", "")

    def test_rejects_oversized_image(self):
        image = b"\xff\xd8\xff" + b"x" * MAX_IMAGE_BYTES
        with self.assertRaisesRegex(ValueError, "8 MiB"):
            validate_image("image/jpeg", base64.b64encode(image).decode())


if __name__ == "__main__":
    unittest.main()
