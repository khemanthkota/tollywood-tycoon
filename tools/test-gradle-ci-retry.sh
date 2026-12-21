#!/usr/bin/env bash
set -euo pipefail

wrapper="$(cd "$(dirname "$0")" && pwd)/gradle-ci-retry.sh"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cd "$tmp"
# Avoid waiting during the simulated retry; no network or real Gradle required.
mkdir bin
printf '#!/usr/bin/env bash\nexit 0\n' > bin/sleep
chmod +x bin/sleep
export PATH="$tmp/bin:$PATH"

cat > gradlew <<'MOCK'
#!/usr/bin/env bash
printf '%s\n' "$*" >> calls
if [[ "$*" == *--refresh-dependencies* ]]; then
    exit "${RETRY_EXIT:-0}"
fi
case "$MODE" in
    success) exit 0 ;;
    compile) echo 'Compilation failed'; exit 7 ;;
    other-plugin) echo "Plugin [id: 'some.other.plugin'] was not found in any of the following sources:"; exit 8 ;;
    compose)
        echo "Plugin [id: 'org.jetbrains.kotlin.plugin.compose', version: '2.2.10', apply: false] was not found in any of the following sources:"
        echo "- Plugin Repositories (could not resolve plugin artifact 'org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.2.10')"
        exit 1 ;;
esac
MOCK

run_case() {
    local mode=$1 retry_exit=$2 expected=$3 count=$4 actual=0
    rm -f calls
    MODE="$mode" RETRY_EXIT="$retry_exit" bash "$wrapper" :app:testDebugUnitTest --stacktrace > output 2>&1 || actual=$?
    [[ "$actual" == "$expected" ]]
    [[ "$(wc -l < calls)" -eq "$count" ]]
    [[ "$(head -n 1 calls)" == ':app:testDebugUnitTest --stacktrace' ]]
    if [[ "$count" == 2 ]]; then
        [[ "$(tail -n 1 calls)" == ':app:testDebugUnitTest --stacktrace --refresh-dependencies' ]]
        grep -Fq 'retrying Gradle once' output
    fi
}

run_case success 0 0 1
run_case compile 0 7 1
run_case other-plugin 0 8 1
run_case compose 0 0 2
run_case compose 9 9 2
echo 'Gradle CI retry: all 5 cases passed.'
