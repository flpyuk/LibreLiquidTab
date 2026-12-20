"""Prepare a reviewed merge base without executing code from the archive."""
import argparse
import hashlib
import os
import re
import shutil
import stat
import subprocess
import tempfile
import zipfile
from pathlib import Path

from watch import UPSTREAM, api

EXCLUDED = (
    "app/src/main/assets/manager_tabs.ttf",
    "app/src/main/assets/mi_market_icons/",
    "app/src/main/assets/tiktok/",
    "app/src/main/assets/weibo/",
    "app/src/main/resources/mi_market_icons/",
    "app/src/main/resources/qq_icons/",
    "app/src/main/java/io/github/offlineglass/hook/adapters/weibo/WeiboEmbeddedIcons.kt",
)


def unpack(archive, dest):
    with zipfile.ZipFile(archive) as source:
        if sum(item.file_size for item in source.infolist()) > 256 * 1024**2:
            raise ValueError("Unexpected archive size")
        for item in source.infolist():
            parts = item.filename.split("/")
            if (parts[0] != "LiquidTab-source" or "\\" in item.filename
                    or stat.S_ISLNK(item.external_attr >> 16)
                    or any(p.startswith(".") and p != ".gitignore" for p in parts)):
                raise ValueError(item.filename)
            name = "/".join(parts[1:])
            if item.is_dir() or name.startswith(EXCLUDED):
                continue
            target = dest / name
            if not target.resolve().is_relative_to(dest.resolve()):
                raise ValueError(name)
            target.parent.mkdir(parents=True, exist_ok=True)
            with source.open(item) as src, target.open("xb") as out:
                shutil.copyfileobj(src, out)
    for required in ("LICENSE", "NOTICE.md", "app/build.gradle.kts", "gradlew"):
        if not (dest / required).is_file():
            raise ValueError(f"Missing {required}")
    (dest / "gradlew").chmod(0o755)


def git(*args):
    return subprocess.check_output(["git", *args], text=True).strip()


def prepare(tmp, branch, archive):
    release = api(f"repos/{UPSTREAM}/releases/latest")
    tag = release["tag_name"]
    if not re.fullmatch(r"v[0-9]+(?:\.[0-9]+)+", tag):
        raise ValueError(tag)
    asset, = [a for a in release["assets"] if a["name"].endswith("-source.zip")]
    if not archive:
        archive = tmp / "release.zip"
        subprocess.run(["gh", "release", "download", tag, "-R", UPSTREAM, "-p",
                        "*-source.zip", "-O", archive], check=True)
    digest = hashlib.sha256(archive.read_bytes()).hexdigest()
    if asset["digest"] != "sha256:" + digest:
        raise ValueError("GitHub release digest mismatch")
    dest = tmp / "src"
    dest.mkdir()
    unpack(archive, dest)
    parent = git("rev-parse", "--verify", branch + "^{commit}")
    # Separate index, no checkout of a different branch in the developer's worktree.
    os.environ["GIT_INDEX_FILE"] = str(tmp / "index")
    git("--work-tree=" + str(dest), "-c", "core.autocrlf=false", "add", "-f", "-A", "--", ".")
    tree = git("write-tree")
    print(tag, digest)
    if tree == git("rev-parse", parent + "^{tree}"):
        print("Already imported")
        return
    commit = git("commit-tree", tree, "-p", parent, "-m",
                 f"chore(upstream): import filtered LiquidTab {tag} source\n\n{release['html_url']}\nSHA256 {digest}")
    git("branch", "candidate/" + tag, commit)
    print("Review with git diff", branch, "candidate/" + tag)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", type=Path)
    parser.add_argument("--base", default="origin/upstream-source")
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as folder:
        prepare(Path(folder), args.base, args.archive)
