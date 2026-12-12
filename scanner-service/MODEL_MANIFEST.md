# Model/index manifest format (verification only)

The verifier in `src/model_manifest.py` checks a pre-provisioned local snapshot.
It does not download assets, grant licence rights, or enable inference.

Create a JSON manifest only after the exact snapshot and intended use have passed
the separate legal review. Example structure (placeholder digest; not usable):

```json
{
  "schema_version": 1,
  "repository": "cardcorpus/pokemon-card-scanner",
  "revision": "f5363cb51363078b3e58a568ddededacec24a820",
  "index_version": "REPLACE_WITH_EXACT_INDEX_VERSION",
  "files": [
    {
      "path": "models/example.safetensors",
      "sha256": "0000000000000000000000000000000000000000000000000000000000000000"
    }
  ]
}
```

Paths are relative to the configured assets directory. Every listed file must
exist, be a regular non-symlink file under that directory, and match its
lowercase SHA-256 digest. The revision must be a full 40-character commit ID.
The manifest is an integrity check, not a licence approval or a complete
inventory unless every required model/index file is explicitly listed.

Run tests with:

```powershell
python -m unittest discover -s tests -v
```

Inference remains disabled until legal, dependency, privacy, security and
validation gates in `CARD_CORPUS_LICENSE_REVIEW.md` are independently closed.
