"""Populate the public 26.3 test fixture only; no release assets are written."""
import hashlib
import json
from pathlib import Path
from prepare_release import fetch

directory = Path("legacy")
manifest = json.loads((directory / "manifest.json").read_text(encoding="utf-8"))
assert manifest["tag"] == "dev-mc26.3-13-58ed5a241b19"
assert manifest["minecraftVersion"] == "26.3"
assert manifest["fabricApiVersion"] == "0.163.0+26.3"
index, api = next((i, f) for i, f in enumerate(manifest["files"]) if f["role"] == "fabricApi")
expected = "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.163.0+26.3/fabric-api-0.163.0+26.3.jar"
assert api["url"] == expected
data = fetch(expected)
assert len(data) == api["size"] and hashlib.sha256(data).hexdigest() == api["sha256"]
cache = directory / "validation-cache"
cache.mkdir(exist_ok=True)
(cache / f"payload-{index}.bin").write_bytes(data)
