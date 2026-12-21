#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'docker compose start catalog >/dev/null 2>&1 || true; rm -rf "$tmp"' EXIT
for port in 8081 8082; do
  ready=false
  for i in $(seq 1 60); do
    if curl -fsS "http://127.0.0.1:$port/actuator/health/readiness" >/dev/null; then ready=true; break; fi
    sleep 1
  done
  [ "$ready" = true ]
done
key="platform-$(date +%s)-$$"
body='{"sku":"NOTE-01","quantity":2}'
status=$(curl -sS -o "$tmp/first" -D "$tmp/headers" -w '%{http_code}' -X POST http://127.0.0.1:8080/api/orders -H "Idempotency-Key: $key" -H 'X-Request-ID: smoke-correlation' -H 'Content-Type: application/json' -d "$body")
[ "$status" = 201 ]
grep -qi 'X-Request-ID: smoke-correlation' "$tmp/headers"
id=$(python3 -c 'import json,sys; r=json.load(open(sys.argv[1])); assert r["totalMinor"]==2500; print(r["id"])' "$tmp/first")
curl -fsS "http://127.0.0.1:8080/api/orders/$id" >/dev/null
# Controlled dependency incident: existing order remains readable and replayable.
docker compose stop catalog
status=$(curl -sS -o "$tmp/failure" -w '%{http_code}' -X POST http://127.0.0.1:8080/api/orders -H "Idempotency-Key: $key-new" -H 'Content-Type: application/json' -d "$body")
[ "$status" = 503 ]
status=$(curl -sS -o "$tmp/replay" -w '%{http_code}' -X POST http://127.0.0.1:8080/api/orders -H "Idempotency-Key: $key" -H 'Content-Type: application/json' -d "$body")
[ "$status" = 200 ]
python3 -c 'import json,sys; assert json.load(open(sys.argv[1]))["id"]==sys.argv[2]' "$tmp/replay" "$id"
curl -fsS http://127.0.0.1:8082/actuator/health/readiness >/dev/null
curl -fsS http://127.0.0.1:8082/actuator/prometheus > "$tmp/metrics"
grep -q 'catalog_client_calls' "$tmp/metrics"
echo "PASS: container gateway, trusted order, correlation, downstream outage, terminal replay, readiness and metrics"
