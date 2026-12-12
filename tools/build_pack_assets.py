"""Stage and validate the Packwiz files served by Cloudflare Workers."""

import hashlib
from pathlib import Path, PurePosixPath
import shutil
import tempfile
import tomllib


ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "pack-assets"
PACK_ROOTS = {
    "config", "defaultconfigs", "kubejs", "mods", "resourcepacks",
    "shaderpacks", "datapacks", "moonlight-global-datapacks",
}
PRIVATE_PARTS = {"saves", "logs", "crash-reports", "screenshots", "node_modules",
                 "fancymenu_data", "local", "cache", "caches", "backups"}
PRIVATE_SUFFIXES = {".jar", ".exe", ".log", ".db", ".sqlite", ".pem", ".key"}
ASSET_SIZE_LIMIT = 25 * 1024 * 1024
ASSET_COUNT_LIMIT = 20_000


def read_asset(name, *, indexed=False):
    path = PurePosixPath(name)
    if (not path.parts or path.is_absolute() or path.as_posix() != name
            or any(char in name for char in "\\:%?#")
            or any(part.startswith(".") or part.lower() in PRIVATE_PARTS
                   for part in path.parts)
            or (path.suffix.lower() in PRIVATE_SUFFIXES
    and name != "mods/ksfab_core-0.1.0.jar")):
        raise ValueError(f"Unsafe path in the pack: {name}")
    if indexed and (len(path.parts) < 2 or path.parts[0] not in PACK_ROOTS):
        raise ValueError(f"Unexpected indexed file: {name}")
    source = ROOT.joinpath(*path.parts)
    if source.resolve().relative_to(ROOT).as_posix() != name:
        raise ValueError(f"Linked or noncanonical pack file: {name}")
    if source.stat().st_size > ASSET_SIZE_LIMIT:
        raise ValueError(f"Asset exceeds Cloudflare's size limit: {name}")
    return source.read_bytes()


def checked_asset(name, algorithm, expected_hash, *, indexed=False):
    content = read_asset(name, indexed=indexed)
    if hashlib.new(algorithm, content).hexdigest() != expected_hash:
        raise ValueError(f"Hash mismatch for {name}. Refresh Packwiz before building.")
    return content


def main():
    pack = read_asset("pack.toml")
    index_info = tomllib.loads(pack.decode("utf-8"))["index"]
    if index_info["file"] != "index.toml":
        raise ValueError("Expected pack.toml to point to index.toml")
    index = checked_asset("index.toml", index_info["hash-format"], index_info["hash"])
    index_data = tomllib.loads(index.decode("utf-8"))
    entries = index_data["files"]
    if len(entries) + 2 > ASSET_COUNT_LIMIT:
        raise ValueError("Pack exceeds the Workers Free asset count limit")

    if OUTPUT.is_symlink() or OUTPUT.is_junction():
        raise ValueError(f"Expected a dedicated build directory at {OUTPUT}")
    with tempfile.TemporaryDirectory(prefix=".pack-assets-", dir=ROOT) as temp:
        staging = Path(temp) / OUTPUT.name
        staging.mkdir()
        (staging / "pack.toml").write_bytes(pack)
        (staging / "index.toml").write_bytes(index)

        names = set()
        for entry in entries:
            name = entry["file"]
            if name.casefold() in names:
                raise ValueError(f"Duplicate indexed path: {name}")
            names.add(name.casefold())
            content = checked_asset(name, entry.get("hash-format", index_data["hash-format"]),
                                    entry["hash"], indexed=True)
            dest = staging / name
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(content)

        if OUTPUT.exists():
            shutil.rmtree(OUTPUT)
        staging.rename(OUTPUT)

    print(f"Built {len(entries) + 2} validated assets in {OUTPUT.name}/")


if __name__ == "__main__":
    main()
