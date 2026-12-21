# Gateway API and failure drill

    curl -i http://localhost:8080/api/catalog/NOTE-01
    curl -i -X POST http://localhost:8080/api/orders \
      -H 'Idempotency-Key: practice-1' -H 'X-Request-ID: practice-trace' \
      -H 'Content-Type: application/json' -d '{"sku":"NOTE-01","quantity":2}'

Expect 201, totalMinor=2500 and the request ID response header. GET /api/orders/{uuid}. Repeat same key/request -> 200 same order. Reuse key with quantity 3 -> 409. Unknown SKU -> 404.

Stop catalog: docker compose stop catalog.
New order -> 503 with bounded retries. Existing order GET/replay still succeeds; order-service liveness/readiness remain healthy. Restore catalog: docker compose start catalog. After circuit cool-down, try a new order.

Observe:
    docker compose logs orders catalog
    curl http://localhost:8082/actuator/health/liveness
    curl http://localhost:8082/actuator/health/readiness
    curl http://localhost:8082/actuator/prometheus

Use synthetic data only. Gateway does not expose actuator endpoints.
