"""Fail-closed verification for a pre-provisioned CardCorpus model/index snapshot.

This module never downloads files and does not approve or enable inference.
"""
from __future__ import annotations

import hashlib
import json
import re
from pathlib import Path
from typing import Any

_SHA256 = re.compile(r"^[0-9a-f]{64}$")
_REVISION = re.compile(r"^[0-9a-f]{40}$")


class ModelManifestError(RuntimeError):
    """The local model/index snapshot is missing or cannot be trusted."""


def _reject_duplicate_keys(pairs: list[tuple[str, Any]]) -> dict[str, Any]:
    """Reject ambiguous JSON objects instead of silently taking the last value."""
    result: dict[str, Any] = {}
    for key, value in pairs:
        if key in result:
            raise ModelManifestError("Manifest contains a duplicate JSON key.")
        result[key] = value
    return result


def verify_model_manifest(
    manifest_path: str | Path,
    assets_root: str | Path,
    expected_revision: str | None = None,
) -> dict[str, Any]:
    """Verify pinned snapshot metadata and every file digest under assets_root."""
    manifest_file = Path(manifest_path)
    root = Path(assets_root).resolve()

    if not root.is_dir():
        raise ModelManifestError("Model/index assets directory does not exist.")
    if manifest_file.is_symlink():
        raise ModelManifestError("Manifest must not be a symbolic link.")

    try:
        manifest = json.loads(
            manifest_file.read_text(encoding="utf-8"),
            object_pairs_hook=_reject_duplicate_keys,
        )
    except ModelManifestError:
        raise
    except (OSError, UnicodeError, json.JSONDecodeError) as exc:
        raise ModelManifestError("Manifest cannot be read as valid JSON.") from exc

    if not isinstance(manifest, dict) or manifest.get("schema_version") != 1:
        raise ModelManifestError("Unsupported or missing manifest schema_version.")
    if manifest.get("repository") != "cardcorpus/pokemon-card-scanner":
        raise ModelManifestError("Unexpected upstream repository.")
    revision = manifest.get("revision")
    if not isinstance(revision, str) or not _REVISION.fullmatch(revision):
        raise ModelManifestError("Manifest revision must be an immutable 40-character commit.")
    if expected_revision is not None and revision != expected_revision:
        raise ModelManifestError("Manifest revision does not match the pinned upstream commit.")
    index_version = manifest.get("index_version")
    if not isinstance(index_version, str) or not index_version.strip():
        raise ModelManifestError("Manifest index_version is required.")
    files = manifest.get("files")
    if not isinstance(files, list) or not files:
        raise ModelManifestError("Manifest must contain at least one file.")

    verified: list[str] = []
    seen: set[str] = set()
    for entry in files:
        if not isinstance(entry, dict):
            raise ModelManifestError("Each manifest file entry must be an object.")
        relative = entry.get("path")
        expected = entry.get("sha256")
        if not isinstance(relative, str) or not relative or relative in seen or "\\" in relative or relative.startswith("/") or (len(relative) >= 2 and relative[1] == ":"):
            raise ModelManifestError("Manifest file paths must be unique non-empty strings.")
        seen.add(relative)
        if not isinstance(expected, str) or not _SHA256.fullmatch(expected):
            raise ModelManifestError(f"Invalid SHA-256 for manifest file: {relative}")

        candidate = root / relative
        # Reject symlinks in every component, even if they resolve inside root.
        current = root
        for part in Path(relative).parts:
            if part in ("..", "."):
                raise ModelManifestError("Manifest paths must be relative and stay inside assets_root.")
            current = current / part
            if current.is_symlink():
                raise ModelManifestError(f"Symbolic links are not allowed: {relative}")
        resolved = candidate.resolve()
        if not resolved.is_relative_to(root):
            raise ModelManifestError("Manifest path escapes assets_root.")
        if not resolved.is_file():
            raise ModelManifestError(f"Required model/index file is missing: {relative}")

        digest = hashlib.sha256(resolved.read_bytes()).hexdigest()
        if digest != expected:
            raise ModelManifestError(f"SHA-256 mismatch: {relative}")
        verified.append(relative)

    return {
        "schema_version": 1,
        "repository": manifest["repository"],
        "revision": revision,
        "index_version": index_version,
        "verified_files": len(verified),
        "files": verified,
    }
