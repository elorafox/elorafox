#!/bin/bash
# A quick build to try changes: run it inside of a source folder that was already built once.
#
# It keeps what is already built, puts results in Gradle's cache, and leaves out the shrinking and Android's release
# check (lint). So the app is bigger and somewhat slower: use ./scripts/build.sh for releases and to judge the speed.
set -u
here=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
built=build/tmp/built-fenix
[ -d build/tmp/fenix ] || { echo "Run this inside of a source folder that was already built" >&2; exit 1; }

# Without this file, the build doesn't wipe the app first
[ -f "$built" ] && mv "$built" "$built.kept"
trap '[ -f "$built.kept" ] && mv -f "$built.kept" "$built"' EXIT

export IRONFOX_GRADLE_FLAGS="-Dorg.gradle.caching=true --build-cache -PdisableOptimization --init-script $here/quick-build.gradle"
./scripts/build.sh "${1:-arm64}" rebuild-fenix
