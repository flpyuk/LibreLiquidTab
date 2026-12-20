#!/usr/bin/env bash
# Flutter engine artifacts for Linux x86_64.
set -euo pipefail
dest=${1:?Pass the destination directory}
engine=95122026668d749d712dbdb069255e7385e5029f
mkdir -p "$dest"
cd "$dest"
curl --fail --location --retry 3 "https://storage.googleapis.com/flutter_infra_release/flutter/$engine/linux-x64/artifacts.zip" -o artifacts.zip
echo "bd60f5b3f8d6d3e63594e3a2f1346ac45b43ea58005e9d5b1f53bd117f466f16  artifacts.zip" | sha256sum --check
unzip -oq artifacts.zip impellerc 'shader_lib/*'
