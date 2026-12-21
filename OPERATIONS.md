# Runbook: learning platform

## Diagram

                 localhost:8080 gateway
                   /             \
     catalog-service:8081     order-service:8082
       read-only catalog      |    |
                              |    +-> bounded GET to catalog
                              +------> PostgreSQL
     Prometheus (optional) -> actuator metrics of both apps

## Incident: order requests return 503

1. Confirm symptom at gateway with a new idempotency key and a known SKU; preserve request ID.
2. Check actuator readiness for the orders app. If DB is unavailable, readiness should fail; liveness should not restart a healthy process because of an external dependency.
3. Check compose ps and logs for catalog connectivity; correlate the same ID across services.
4. Inspect catalog_client_calls_total by outcome, catalog_circuit_state, HTTP latency/count and JVM metrics. In optional Prometheus use rate(catalog_client_calls_total[5m]) aggregated by outcome. Metrics are scoped to each replica.
5. Restore catalog. Wait at least five seconds for circuit half-open, use a new request and confirm success. Replays of accepted orders require no catalog request.
6. Record what changed; never blindly increase retry counts. Do not use stale or fabricated prices as fallback.

## Probe semantics

Liveness: process is alive. Readiness: whether it should receive traffic (order checks DB, not downstream catalog). Downstream degraded paths return 503 without marking the entire platform unhealthy. Graceful shutdown lets in-flight work finish.

## Kubernetes examples

k8s/apps.yaml contains Deployments, ClusterIP Services, non-root security contexts, resource requests/limits, readiness/liveness probes and rolling updates. Use a local cluster such as kind, build/load images, provision PostgreSQL separately, then create an orders-db Secret with keys url, username, password. Set url to JDBC path reachable from the cluster. Never commit actual credentials. Apply only in a disposable learning namespace:

    kubectl create namespace learning-platform
    kind load docker-image learning/catalog-service:local learning/order-service:local
    # Create orders-db in learning-platform using your own local test DB connection.
    kubectl apply -n learning-platform -f k8s/apps.yaml
    kubectl get pods -n learning-platform
    kubectl port-forward -n learning-platform svc/order-service 8082:8082

Cluster DNS routes catalog-service; images are locally loaded. Namespace, DB, Secret and a local cluster are prerequisites. Compose is the tested runtime; cluster manifests are examples, not proof of deployment. Real platform needs TLS, identity/authorization, secrets manager, network policy, SBOM/image scanning, backup/restore, load and chaos tests, SLOs, distributed traces and alerts.
