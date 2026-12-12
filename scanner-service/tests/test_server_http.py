"""HTTP boundary tests for the scanner service; no model runtime is required."""
import base64
import json
import os
import threading
import unittest
from http.client import HTTPConnection
from http.server import ThreadingHTTPServer
from unittest.mock import patch

from src import server


class ScannerHttpBoundaryTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        cls.thread = threading.Thread(target=cls.httpd.serve_forever, daemon=True)
        cls.thread.start()
        cls.base_url = cls.httpd.server_address

    @classmethod
    def tearDownClass(cls):
        cls.httpd.shutdown()
        cls.httpd.server_close()
        cls.thread.join(timeout=2)

    def request(self, method, path, body=None, token=None):
        connection = HTTPConnection(*self.base_url, timeout=3)
        headers = {}
        encoded = None
        if body is not None:
            encoded = json.dumps(body)
            headers["Content-Type"] = "application/json"
        if token is not None:
            headers["Authorization"] = f"Bearer {token}"
        connection.request(method, path, body=encoded, headers=headers)
        response = connection.getresponse()
        payload = response.read()
        status = response.status
        connection.close()
        return status, json.loads(payload) if payload else {}

    def valid_payload(self):
        # Header-only PNG is sufficient for the disabled-inference boundary:
        # validation reads the signature and IHDR dimensions, not pixel data.
        png = (
            b"\x89PNG\r\n\x1a\n"
            + b"\x00\x00\x00\x0dIHDR"
            + (640).to_bytes(4, "big")
            + (480).to_bytes(4, "big")
        )
        return {
            "mime_type": "image/png",
            "image_base64": base64.b64encode(png).decode("ascii"),
        }

    def test_health_explicitly_reports_inference_not_ready(self):
        status, payload = self.request("GET", "/health")
        self.assertEqual(status, 200)
        self.assertEqual(payload, {"status": "ok", "inference_ready": False})

    def test_scan_requires_bearer_token(self):
        with patch.dict(os.environ, {"SCANNER_API_TOKEN": "test-secret"}, clear=False):
            status, payload = self.request("POST", "/v1/scan", self.valid_payload())
        self.assertEqual(status, 401)
        self.assertEqual(payload["error"], "unauthorized")

    def test_scan_returns_503_until_inference_is_explicitly_enabled(self):
        server._adapter = None
        env = {
            "SCANNER_API_TOKEN": "test-secret",
            "SCANNER_INFERENCE_ENABLED": "false",
            "CARD_CORPUS_WEIGHTS_PATH": "/must/not/be/read",
        }
        with patch.dict(os.environ, env, clear=False):
            status, payload = self.request(
                "POST", "/v1/scan", self.valid_payload(), token="test-secret"
            )
        self.assertEqual(status, 503)
        self.assertEqual(payload["error"], "inference_not_configured")
        self.assertFalse(payload["retryable"])
        self.assertIsNone(server._adapter)


    def test_scan_stays_disabled_when_flag_is_true_but_weights_path_is_missing(self):
        server._adapter = None
        env = {
            "SCANNER_API_TOKEN": "test-secret",
            "SCANNER_INFERENCE_ENABLED": "true",
            "CARD_CORPUS_WEIGHTS_PATH": "",
        }
        with patch.dict(os.environ, env, clear=False):
            status, payload = self.request(
                "POST", "/v1/scan", self.valid_payload(), token="test-secret"
            )
        self.assertEqual(status, 503)
        self.assertEqual(payload["error"], "inference_not_configured")
        self.assertFalse(payload["retryable"])
        self.assertIsNone(server._adapter)

    def test_scan_rejects_non_object_json_body(self):
        with patch.dict(os.environ, {"SCANNER_API_TOKEN": "test-secret"}, clear=False):
            connection = HTTPConnection(*self.base_url, timeout=3)
            connection.request(
                "POST",
                "/v1/scan",
                body='["not", "an", "object"]',
                headers={
                    "Content-Type": "application/json",
                    "Authorization": "Bearer test-secret",
                },
            )
            response = connection.getresponse()
            payload = json.loads(response.read())
            connection.close()
        self.assertEqual(response.status, 400)
        self.assertEqual(payload["error"], "invalid_image")


if __name__ == "__main__":
    unittest.main()
