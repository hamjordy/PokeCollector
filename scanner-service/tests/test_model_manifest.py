import hashlib
import json
import tempfile
import unittest
from pathlib import Path

from src.model_manifest import ModelManifestError, verify_model_manifest


class ModelManifestTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.base = Path(self.temp.name)
        self.root = self.base / "assets"
        self.root.mkdir()
        self.manifest_path = self.base / "manifest.json"
        self.payload = b"reviewed model placeholder"
        (self.root / "weights.bin").write_bytes(self.payload)
        self.manifest = {
            "schema_version": 1,
            "repository": "cardcorpus/pokemon-card-scanner",
            "revision": "f5363cb51363078b3e58a568ddededacec24a820",
            "index_version": "test-index-1",
            "files": [{
                "path": "weights.bin",
                "sha256": hashlib.sha256(self.payload).hexdigest(),
            }],
        }
        self.write_manifest()

    def tearDown(self):
        self.temp.cleanup()

    def write_manifest(self):
        self.manifest_path.write_text(json.dumps(self.manifest), encoding="utf-8")

    def test_accepts_complete_matching_manifest(self):
        result = verify_model_manifest(self.manifest_path, self.root)
        self.assertEqual(result["verified_files"], 1)
        self.assertEqual(result["revision"], self.manifest["revision"])

    def test_rejects_duplicate_json_keys(self):
        self.manifest_path.write_text(
            '{"schema_version":1,"schema_version":1}', encoding="utf-8"
        )
        with self.assertRaisesRegex(ModelManifestError, "duplicate JSON key"):
            verify_model_manifest(self.manifest_path, self.root)

    def test_rejects_missing_file(self):
        self.manifest["files"][0]["path"] = "missing.bin"
        self.write_manifest()
        with self.assertRaisesRegex(ModelManifestError, "missing"):
            verify_model_manifest(self.manifest_path, self.root)

    def test_rejects_hash_mismatch(self):
        (self.root / "weights.bin").write_bytes(b"changed")
        with self.assertRaisesRegex(ModelManifestError, "SHA-256 mismatch"):
            verify_model_manifest(self.manifest_path, self.root)

    def test_rejects_path_traversal(self):
        self.manifest["files"][0]["path"] = "../outside.bin"
        self.write_manifest()
        with self.assertRaises(ModelManifestError):
            verify_model_manifest(self.manifest_path, self.root)

    def test_rejects_windows_and_absolute_paths(self):
        for unsafe_path in (r"..\outside.bin", r"folder\..\outside.bin", r"C:\outside.bin", "/outside.bin"):
            with self.subTest(path=unsafe_path):
                self.manifest["files"][0]["path"] = unsafe_path
                self.write_manifest()
                with self.assertRaises(ModelManifestError):
                    verify_model_manifest(self.manifest_path, self.root)

    def test_rejects_mutable_or_invalid_revision(self):
        self.manifest["revision"] = "main"
        self.write_manifest()
        with self.assertRaisesRegex(ModelManifestError, "40-character"):
            verify_model_manifest(self.manifest_path, self.root)

    def test_rejects_revision_that_does_not_match_pinned_commit(self):
        with self.assertRaisesRegex(ModelManifestError, "does not match the pinned"):
            verify_model_manifest(
                self.manifest_path, self.root,
                expected_revision="0" * 40,
            )

    def test_rejects_empty_file_list(self):
        self.manifest["files"] = []
        self.write_manifest()
        with self.assertRaisesRegex(ModelManifestError, "at least one"):
            verify_model_manifest(self.manifest_path, self.root)

    def test_rejects_duplicate_paths(self):
        self.manifest["files"].append(dict(self.manifest["files"][0]))
        self.write_manifest()
        with self.assertRaisesRegex(ModelManifestError, "unique"):
            verify_model_manifest(self.manifest_path, self.root)


if __name__ == "__main__":
    unittest.main()
