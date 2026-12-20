"""Compare the unfiltered upstream release asset against a specific Git tree."""
import argparse
import csv
import hashlib
import io
import json
import subprocess
import sys
import zipfile
from pathlib import Path

from import_release import EXCLUDED


def digest(data):
    return hashlib.sha256(data).hexdigest()


def audit(path, ref):
    commit = subprocess.check_output(["git", "rev-parse", "--verify", ref + "^{commit}"],
                                     text=True).strip()
    snapshot = subprocess.check_output(["git", "archive", "--format=zip", commit])
    with zipfile.ZipFile(io.BytesIO(snapshot)) as tree:
        files = {f.filename: digest(tree.read(f)) for f in tree.infolist() if not f.is_dir()}
        upstream = json.loads(tree.read("upstream.json"))
    data = path.read_bytes()
    if digest(data) != upstream["sha256"]:
        raise ValueError("Source ZIP does not match upstream.json")
    original = {}
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        for entry in archive.infolist():
            if entry.is_dir():
                continue
            root, _, name = entry.filename.partition("/")
            if root != "LiquidTab-source" or not name or name in original:
                raise ValueError(entry.filename)
            original[name] = digest(archive.read(entry))
    writer = csv.writer(sys.stdout, lineterminator="\n")
    writer.writerow(["path", "status", upstream["tag"] + " SHA-256", commit + " SHA-256"])
    missing = []
    for name in sorted(original.keys() | files.keys()):
        if name not in original:
            status = "added"
        elif name not in files:
            if name.startswith(EXCLUDED):
                status = "excluded"
            else:
                status = "missing"
                missing.append(name)
        elif original[name] == files[name]:
            status = "identical"
        else:
            status = "modified"
        writer.writerow([name, status, original.get(name, ""), files.get(name, "")])
    if missing:
        raise SystemExit(f"Unexpected missing files: {missing}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("--ref", default="HEAD")
    args = parser.parse_args()
    audit(args.archive, args.ref)
