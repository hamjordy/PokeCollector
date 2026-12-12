import base64
import json
import os
import threading
import unittest
from urllib.error import HTTPError
from urllib.request import Request, urlopen

from src.server import BoundedThreadingHTTPServer, Handler


class ScannerHttpApiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.previous_token = os.environ.get("SCANNER_API_TOKEN")
        cls.previous_inference = os.environ.get("SCANNER_INFERENCE_ENABLED")
        os.environ["SCANNER_API_TOKEN"] = "unit-test-token"
        os.environ["SCANNER_INFERENCE_ENABLED"] = "false"
        cls.server = BoundedThreadingHTTPServer(("127.0.0.1", 0), Handler)
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()
        cls.base_url = f"http://127.0.0.1:{cls.server.server_address[1]}"

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()
        cls.thread.join(timeout=2)
        if cls.previous_token is None:
            os.environ.pop("SCANNER_API_TOKEN", None)
        else:
            os.environ["SCANNER_API_TOKEN"] = cls.previous_token
        if cls.previous_inference is None:
            os.environ.pop("SCANNER_INFERENCE_ENABLED", None)
        else:
            os.environ["SCANNER_INFERENCE_ENABLED"] = cls.previous_inference

    def test_health_is_local_service_only_and_inference_is_disabled(self):
        with urlopen(f"{self.base_url}/health", timeout=2) as response:
            payload = json.loads(response.read())
        self.assertEqual(payload, {"status": "ok", "inference_ready": False})

    def test_health_ignores_query_parameters(self):
        with urlopen(f"{self.base_url}/health?utm_source=chatgpt.com", timeout=2) as response:
            payload = json.loads(response.read())
        self.assertEqual(payload, {"status": "ok", "inference_ready": False})

    def test_scan_rejects_missing_bearer_token(self):
        request = Request(
            f"{self.base_url}/v1/scan",
            data=b"{}",
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with self.assertRaises(HTTPError) as raised:
            urlopen(request, timeout=2)
        self.assertEqual(raised.exception.code, 401)

    def test_scan_validates_request_then_reports_inference_disabled(self):
        png_header = (
            b"\x89PNG\r\n\x1a\n"
            + b"\x00\x00\x00\x0dIHDR"
            + (640).to_bytes(4, "big")
            + (480).to_bytes(4, "big")
        )
        body = json.dumps({
            "mime_type": "image/png",
            "image_base64": base64.b64encode(png_header).decode("ascii"),
        }).encode("utf-8")
        request = Request(
            f"{self.base_url}/v1/scan",
            data=body,
            headers={
                "Authorization": "Bearer unit-test-token",
                "Content-Type": "application/json",
            },
            method="POST",
        )
        with self.assertRaises(HTTPError) as raised:
            urlopen(request, timeout=2)
        self.assertEqual(raised.exception.code, 503)
        payload = json.loads(raised.exception.read())
        self.assertEqual(payload["error"], "inference_not_configured")


if __name__ == "__main__":
    unittest.main()
