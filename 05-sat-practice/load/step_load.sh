#!/usr/bin/env bash
# Step load: 10 -> 50 -> 100 concurrent students on exam start + submit. Starts the app itself, stops it at the end.
# Pass criteria per step: 0% errors and p95 under P95_LIMIT_MS (default 500). Needs `jmeter` on PATH.
set -uo pipefail
cd "$(dirname "$0")"
PORT=${PORT:-8090}; P95_LIMIT_MS=${P95_LIMIT_MS:-500}
( cd .. && mvn -q -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/cp.txt >/dev/null )
java -cp ../target/classes:$(cat ../target/cp.txt) sat.SatApp "$PORT" >/dev/null 2>&1 & app=$!
trap 'kill $app 2>/dev/null' EXIT
for i in $(seq 1 50); do curl -s -o /dev/null -X POST "http://127.0.0.1:$PORT/api/exam/start" -d '{}' && break; sleep 0.2; done
mkdir -p results; rm -rf results/* report
fail=0
for users in ${USERS:-10 50 100}; do
  jmeter -n -t exam_load.jmx -l "results/step_${users}.jtl" -j "results/step_${users}.log" \
         -Jport="$PORT" -Jusers="$users" -Jrampup=5 -Jloops=10 >/dev/null 2>&1
  echo "--- ${users} users, 5 s ramp-up, 10 exams each"
  python3 summarize.py "results/step_${users}.jtl"
  python3 - "$users" "$P95_LIMIT_MS" "results/step_${users}.jtl" <<'PY' || fail=1
import csv, statistics, sys
users, limit, f = sys.argv[1], float(sys.argv[2]), sys.argv[3]
rows = list(csv.DictReader(open(f)))
el = [int(r["elapsed"]) for r in rows]; errors = sum(r["success"] != "true" for r in rows)
p95 = statistics.quantiles(el, n=100, method="inclusive")[94]
ok = errors == 0 and p95 <= limit
print(f"CHECK {users} users: errors {errors}/{len(rows)}, p95 {p95:.1f} ms (limit {limit:.0f}) -> {'PASS' if ok else 'FAIL'}")
sys.exit(0 if ok else 1)
PY
done
last=$(echo ${USERS:-10 50 100} | awk '{print $NF}')
jmeter -g "results/step_${last}.jtl" -o report >/dev/null 2>&1 && echo "HTML dashboard: load/report/index.html"
exit $fail
