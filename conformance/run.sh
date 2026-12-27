#!/usr/bin/env bash
# Checks this library against the shared cases of the AppDimens family (every platform answers the same ones),
# on the JVM and on Kotlin/JS. Needs JDK 17+, Python 3 and Node; no Android SDK.
#   ./conformance/run.sh                                 # fetches the pinned kit from github.com/bodenberg/appdimens
#   ./conformance/run.sh --show 10                       # options of the kit's run.py: --show N, --suite NAME
#   APPDIMENS_HUB=../appdimens ./conformance/run.sh      # uses a local copy of the hub
set -euo pipefail

# Commit of the hub whose conformance/ folder is used. Move it when the shared standard changes.
KIT_COMMIT=43a87b7820289c329a9de05d85bc22d42d935af9

HERE="$(cd "$(dirname "$0")" && pwd)"
OUT="$HERE/build/kit"
mkdir -p "$OUT"
if [[ -n "${APPDIMENS_HUB:-}" ]]; then
  HUB="$(cd "$APPDIMENS_HUB" && pwd)"
else
  HUB="$OUT/hub"
  [[ -d "$HUB/.git" ]] || git init -q "$HUB"
  if [[ "$(git -C "$HUB" rev-parse -q --verify HEAD || true)" != "$KIT_COMMIT" ]]; then
    git -C "$HUB" fetch -q --depth 1 https://github.com/bodenberg/appdimens "$KIT_COMMIT"
    git -C "$HUB" checkout -q --detach FETCH_HEAD
  fi
fi

RUN="$HUB/conformance/run.py"
python3 "$RUN" --write "$OUT/requests.jsonl"
# Answers of an earlier run must never be the ones that are checked.
rm -f "$OUT/jvm.jsonl" "$OUT/js.jsonl"

"$HERE/../gradlew" -p "$HERE" --console=plain jvmConformance compileDevelopmentExecutableKotlinJs \
  -Prequests="$OUT/requests.jsonl" -Panswers="$OUT/jvm.jsonl"
node "$HERE/build/compileSync/js/main/developmentExecutable/kotlin/appdimens-kmp-conformance.js" "$OUT/requests.jsonl" "$OUT/js.jsonl"

status=0
for target in jvm js; do
  echo "== $target"
  python3 "$RUN" "$@" --check "$OUT/$target.jsonl" || status=1
done
exit $status
