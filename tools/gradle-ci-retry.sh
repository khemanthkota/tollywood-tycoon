#!/usr/bin/env bash
# Retry only the observed transient Kotlin Compose plugin resolution failure.
# Compiler, test, lint and other Gradle failures retain their original exit code.
set -uo pipefail

log=$(mktemp) || exit 1
trap 'rm -f "$log"' EXIT

bash gradlew "$@" 2>&1 | tee "$log"
statuses=("${PIPESTATUS[@]}")
if (( statuses[1] != 0 )); then
    exit "${statuses[1]}"
fi
if (( statuses[0] == 0 )); then
    exit 0
fi

if grep -Fq "Plugin [id: 'org.jetbrains.kotlin.plugin.compose'" "$log" &&
   grep -Fq "was not found in any of the following sources:" "$log" &&
   grep -Fq "could not resolve plugin artifact 'org.jetbrains.kotlin.plugin.compose:" "$log"; then
    echo "::warning::Kotlin Compose plugin resolution failed; retrying Gradle once after refreshing dependencies."
    sleep 15
    bash gradlew "$@" --refresh-dependencies
    exit $?
fi

exit "${statuses[0]}"
