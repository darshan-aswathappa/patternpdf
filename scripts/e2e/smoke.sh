#!/bin/bash
# End-to-end smoke test of Phases 2 and 3 against the running compose stack (through nginx on :3000).
# Usage: docker compose up -d --build && scripts/e2e/smoke.sh     (needs curl, jq, python3, docker)
# Generated test files go to a temp dir; nothing is written to the repo.
set -u
S=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d); BASE=${BASE:-http://localhost:3000}; CID=$(uuidgen | tr 'A-Z' 'a-z')
pass=0; fail=0
ok()   { echo "  PASS $1"; pass=$((pass+1)); }
bad()  { echo "  FAIL $1"; fail=$((fail+1)); }
check(){ if eval "$2"; then ok "$1"; else bad "$1"; fi; }
H=(-H "X-Client-Id: $CID")
jsonpost(){ curl -s "${H[@]}" -H 'Content-Type: application/json' -X POST "$BASE$1" -d "$2"; }
wait_job(){ for i in $(seq 1 120); do J=$(curl -s "${H[@]}" "$BASE/api/jobs/$1"); S=$(jq -r .status <<<"$J");
  case $S in COMPLETED|FAILED|CANCELLED) echo "$J"; return;; esac; sleep 0.5; done; echo "$J"; }

# unique content per run, otherwise the result cache (correctly) answers from an earlier run
RUN=${CID:0:8}
python3 "$S/mkpdf.py" "$W/a.pdf" 2 "Alpha $RUN"; python3 "$S/mkpdf.py" "$W/b.pdf" 3 "Beta $RUN"

echo "== tools"
TOOLS=$(curl -s "$BASE/api/tools")
check "14 tools listed" '[ "$(jq length <<<"$TOOLS")" = 14 ]'
check "split declares ZIP output" '[ "$(jq -r ".[] | select(.type==\"split\") | .outputKind" <<<"$TOOLS")" = ZIP ]'

echo "== upload"
UP=$(curl -s "${H[@]}" -F files=@"$W/a.pdf" -F files=@"$W/b.pdf" "$BASE/api/files")
A=$(jq -r '.[0].id' <<<"$UP"); B=$(jq -r '.[1].id' <<<"$UP")
check "two files uploaded" '[ "$(jq length <<<"$UP")" = 2 ]'

echo "== 4-step pipeline with live SSE"
PIPE='{"inputFileIds":["'$A'","'$B'"],"steps":[{"type":"merge"},{"type":"watermark","options":{"text":"CONFIDENTIAL"}},{"type":"compress","options":{"level":"HEAVY"}},{"type":"encrypt","options":{"userPassword":"e2e-pass"}}]}'
JOB=$(jsonpost /api/pipelines "$PIPE"); JID=$(jq -r .id <<<"$JOB")
curl -sN --max-time 60 "$BASE/api/jobs/$JID/events?clientId=$CID" > "$W/events.txt" &
DONE=$(wait_job "$JID"); wait
check "pipeline completed" '[ "$(jq -r .status <<<"$DONE")" = COMPLETED ]'
STEP=$(jq -r '"\(.currentStep)/\(.totalSteps) \(.stepType)"' <<<"$DONE")
check "job says step 4 of 4 (encrypt)" '[ "$STEP" = "4/4 encrypt" ]'
check "password never echoed" '! grep -q e2e-pass <<<"$JOB$DONE"'
check "SSE stream sent a snapshot" 'grep -q "^event:snapshot" "$W/events.txt"'
check "SSE stream closed with a terminal event or snapshot" 'grep -qE "^event:(completed|snapshot)" "$W/events.txt"'
OUT=$(jq -r '.outputFiles[0].id' <<<"$DONE")
curl -s "${H[@]}" -o "$W/out.pdf" "$BASE/api/files/$OUT/download"
check "output is an encrypted PDF" 'head -c 5 "$W/out.pdf" | grep -q %PDF && grep -aq /Encrypt "$W/out.pdf"'

echo "== live step events (slow pipeline, watched from the start)"
JOB2=$(jsonpost /api/pipelines '{"inputFileIds":["'$A'","'$B'"],"steps":[{"type":"merge"},{"type":"page-numbers","options":{"format":"N_OF_TOTAL"}},{"type":"watermark","options":{"text":"LIVE","position":"TILED"}}]}')
J2=$(jq -r .id <<<"$JOB2")
curl -sN --max-time 60 "$BASE/api/jobs/$J2/events?clientId=$CID" > "$W/events2.txt"
check "stream carried progress with step numbers or finished early" 'grep -q "^event:snapshot" "$W/events2.txt" && (grep -q "\"totalSteps\":3" "$W/events2.txt")'

echo "== invalid pipeline"
BADP=$(jsonpost /api/pipelines '{"inputFileIds":["'$A'"],"steps":[{"type":"extract-text"},{"type":"compress"}]}')
check "rejected with step 2" '[ "$(jq -r .step <<<"$BADP")" = 2 ] && jq -r .detail <<<"$BADP" | grep -q "must be the last step"'

echo "== cache"
S1=$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"compress","inputFileIds":["'$B'"],"options":{"level":"LIGHT"}}')")
R1=$(wait_job "$S1")
S2=$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"compress","inputFileIds":["'$B'"],"options":{"level":"LIGHT"}}')")
R2=$(wait_job "$S2")
check "first run computed" '[ "$(jq -r .cached <<<"$R1")" = false ]'
check "second run cached" '[ "$(jq -r .cached <<<"$R2")" = true ] && [ "$(jq -r .status <<<"$R2")" = COMPLETED ]'

echo "== history and re-run"
HIST=$(curl -s "${H[@]}" "$BASE/api/history")
check "history newest first" '[ "$(jq -r ".[0].id" <<<"$HIST")" = "$S2" ]'
RR=$(curl -s "${H[@]}" -X POST "$BASE/api/jobs/$S1/rerun"); RRD=$(wait_job "$(jq -r .id <<<"$RR")")
check "single job re-run completes and links back" '[ "$(jq -r .status <<<"$RRD")" = COMPLETED ] && [ "$(jq -r .rerunOf <<<"$RRD")" = "$S1" ]'
NOPW=$(curl -s -o /dev/null -w '%{http_code}' "${H[@]}" -X POST "$BASE/api/jobs/$JID/rerun")
check "pipeline re-run without password is a 400" '[ "$NOPW" = 400 ]'
RP=$(jsonpost "/api/jobs/$JID/rerun" '{"secrets":{"steps.3.userPassword":"e2e-pass"}}'); RPD=$(wait_job "$(jq -r .id <<<"$RP")")
check "pipeline re-run completes" '[ "$(jq -r .status <<<"$RPD")" = COMPLETED ]'
check "pipeline re-run served from cache" '[ "$(jq -r .cached <<<"$RPD")" = true ]'
CANCEL=$(curl -s -o /dev/null -w '%{http_code}' "${H[@]}" -X POST "$BASE/api/jobs/$JID/cancel")
check "cancelling a completed job is 409" '[ "$CANCEL" = 409 ]'

echo "== remove password round trip"
UPL=$(curl -s "${H[@]}" -F files=@"$W/out.pdf" "$BASE/api/files?allowEncrypted=true"); L=$(jq -r '.[0].id' <<<"$UPL")
REJ=$(curl -s -o /dev/null -w '%{http_code}' "${H[@]}" -F files=@"$W/out.pdf" "$BASE/api/files")
check "encrypted upload rejected by default (422)" '[ "$REJ" = 422 ]'
UL=$(wait_job "$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"remove-password","inputFileIds":["'$L'"],"options":{"password":"e2e-pass"}}')")")
check "remove password completes" '[ "$(jq -r .status <<<"$UL")" = COMPLETED ]'
TXT=$(wait_job "$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"extract-text","inputFileIds":["'$(jq -r '.outputFiles[0].id' <<<"$UL")'"]}')")")
TXTF=$(curl -s "${H[@]}" "$BASE/api/files/$(jq -r '.outputFiles[0].id' <<<"$TXT")/download")
check "unlocked text has both inputs and the watermark" 'grep -q "Alpha $RUN page 1" <<<"$TXTF" && grep -q "Beta $RUN page 3" <<<"$TXTF" && tr -d "\n " <<<"$TXTF" | grep -q CONFIDENTIAL'

echo "== phase 3 tools"
ORG=$(wait_job "$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"organize","inputFileIds":["'$B'"],"options":{"plan":"1:90"}}')")")
check "organize completes with one page" '[ "$(jq -r .status <<<"$ORG")" = COMPLETED ] && [ "$(jq -r ".outputFiles[0].pageCount" <<<"$ORG")" = 1 ]'
BADORG=$(wait_job "$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"organize","inputFileIds":["'$B'"],"options":{"plan":"99"}}')")")
check "organize with a missing page fails clearly" '[ "$(jq -r .status <<<"$BADORG")" = FAILED ] && jq -r .errorMessage <<<"$BADORG" | grep -q "Page 99"'
SCN=$(wait_job "$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"scan-metadata","inputFileIds":["'$B'"]}')")")
SCNF=$(curl -s "${H[@]}" "$BASE/api/files/$(jq -r '.outputFiles[0].id' <<<"$SCN")/download")
check "privacy scan writes a report" 'grep -q "Privacy report" <<<"$SCNF"'
STP=$(wait_job "$(jq -r .id <<<"$(jsonpost /api/jobs '{"type":"strip-metadata","inputFileIds":["'$B'"]}')")")
check "strip metadata completes" '[ "$(jq -r .status <<<"$STP")" = COMPLETED ]'

echo "== storage and metrics"
OBJS=$(docker exec "${MINIO_CONTAINER:-patternpdf-minio-1}" sh -c 'ls /bitnami/minio/data/patternpdf | wc -l' 2>/dev/null | tr -d ' ')
check "files are stored in the MinIO bucket ($OBJS objects)" '[ "${OBJS:-0}" -gt 5 ]'
MET=$(curl -s http://localhost:8080/actuator/metrics/patternpdf.jobs.finished)
check "metrics observer counted finished jobs" '[ "$(jq -r ".measurements[0].value" <<<"$MET" | cut -d. -f1)" -ge 5 ]'

echo; echo "passed: $pass  failed: $fail"; [ $fail = 0 ]
