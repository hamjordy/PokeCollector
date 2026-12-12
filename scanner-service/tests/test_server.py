import base64
import unittest

from src.server import MAX_IMAGE_BYTES, RATE_LIMIT_REQUESTS, allow_request, validate_image


class ImageValidationTests(unittest.TestCase):
    def test_rate_limit_allows_twenty_requests_then_blocks(self):
        client = "unit-test-rate-limit"
        for index in range(RATE_LIMIT_REQUESTS):
            self.assertTrue(allow_request(client, now=100.0 + index * 0.01))
        self.assertFalse(allow_request(client, now=101.0))
        self.assertTrue(allow_request(client, now=161.0))

    def test_accepts_jpeg_signature(self):
        image = b"\xff\xd8\xff" + b"test"
        self.assertEqual(validate_image("image/jpeg", base64.b64encode(image).decode()), image)

    def test_accepts_png_signature(self):
        image = b"\x89PNG\r\n\x1a\n" + b"test"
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
