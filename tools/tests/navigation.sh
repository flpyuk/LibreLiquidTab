#!/usr/bin/env bash
# Standalone adapter tests. Only the Kotlin/JVM CLI is needed.
set -euo pipefail
cd "$(dirname "$0")/../.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
base=app/src/main/java/io/github/offlineglass/hook/adapters
kotlinc "$base"/{amap/AmapPane,bilibili/BilibiliTabContract,fanqie/FanqieSelection,netease/NeteaseConstants,netease/NeteaseTabModel,xhs/XhsSearchPill}.kt \
    tools/tests/{AmapPane,BilibiliTabContract,FanqieSelection,NeteaseTabModel,XhsSearchPill}Test.kt -d "$classes"
for test in amap.AmapPane bilibili.BilibiliTabContract fanqie.FanqieSelection netease.NeteaseTabModel xhs.XhsSearchPill; do
    kotlin -classpath "$classes" "io.github.offlineglass.hook.adapters.${test}TestKt"
    echo "PASS $test"
done
