# Project 10 — Production-oriented microservices capstone

## Milestone 1 — Independent services and deployability

Read the Maven reactor, Dockerfile, compose.yaml and nginx routes. Build both executable jars with mvn verify and run Compose. Identify API gateway, separately deployed catalog and orders, database ownership and synchronous dependency. Verify gateway never retries mutations.

## Milestone 2 — Resilience and latency budget

Implement CatalogClient.getWithRetry and get in starter. Use bounded HTTP timeout, a two-attempt GET retry only for dependency failures, jitter, semaphore bulkhead and Resilience4j circuit breaker. An expected business 404 is not a system failure. Explain CLOSED/OPEN/HALF_OPEN, why retries amplify load and why no fake fallback price is acceptable. Run CatalogClientTest.

## Milestone 3 — Durable order and safe replay

Implement OrderService.place and OrderStore.save. Check existing idempotency key before calling catalog, reject different payload; after fresh catalog read, use short DB transaction and unique constraint. An already-completed replay should remain available during catalog outage. No transaction is held across the HTTP call. Run OrderStoreTest.

## Milestone 4 — Observability and incident response

Read RequestIdFilter: validate ID, put it in MDC, propagate across HTTP, remove in finally. Unlike tracing, correlation does not produce spans. Read metrics and actuator probes. Use API.md and OPERATIONS.md to run outage drill. Explain metrics vs logs vs traces. Analyze retry amplification, open circuit and why readiness shouldn't cascade for a dependency.

## Milestone 5 — Packaging and infrastructure

Build images using a non-root runtime. Inspect Compose and gateway. Read Kubernetes manifests: deployments vs services, resource requests/limits, probes, rolling updates and secret references. Test a disposable cluster if available using separate DB. Explain why adding replicas cannot fix a slow downstream or saturated DB pool.

## Completion gate

- [ ] All tests and container smoke pass on main, then on your branch.
- [ ] Explain circuit breaker, timeout, retry, bulkhead and idempotency separately.
- [ ] Demonstrate 503 on new requests and successful replay during catalog outage.
- [ ] Locate request ID and metrics; write your own runbook for DB outage.
- [ ] Extend one feature and test it independently.

Extensions: add OpenTelemetry spans/exporter, authenticated API gateway, Flyway-backed catalog, rate limit and backpressure, load testing with target SLO, Kubernetes HPA and Prometheus alerts. Treat each as an explicit engineering decision, not a checkbox labeled production-ready.
