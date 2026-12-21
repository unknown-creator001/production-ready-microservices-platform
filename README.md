# Production-Oriented Microservices Platform

Project 10 · Capstone: independently deployed Spring Boot services, gateway, durable orders, bounded resilience, correlation, metrics, health checks, container packaging and Kubernetes deployment examples.

## Starter branch

Implement the TODOs in the supplied service or processing classes. Tests compile but intentionally fail until implemented.

## Learning workflow

The **main** branch contains the tested reference. The **starter** branch contains commented TODOs in key business methods. Read LEARNING.md and API.md before implementing. Make your own branch from starter, work milestone by milestone, and consult main only after attempting the task. Starter tests are expected to fail until implemented.

Requirements: Java 17+, Maven 3.9 recommended, Git, Docker with Compose v2. These projects use Spring Boot 4.0.10 and real local infrastructure. Docker downloads images; Maven downloads dependencies on first run.

    git clone https://github.com/unknown-creator001/production-ready-microservices-platform.git
    cd production-ready-microservices-platform
    git switch starter
    git switch -c my-learning

    docker compose up -d --wait postgres
    mvn verify
    docker compose up -d --build catalog orders gateway
    bash scripts/platform-smoke.sh

API gateway at http://localhost:8080; catalog actuator at 8081, orders actuator at 8082.
Optional: docker compose --profile observability up -d prometheus (Prometheus UI at http://localhost:9090).
See API.md, OPERATIONS.md and LEARNING.md. Kubernetes examples are in k8s/; read deployment prerequisites first.

Run mvn verify to compile, integrate-test and package. Run main to inspect the reference. GitHub Actions verifies main and compiles starter. Stop containers when finished (down -v deletes local test data).

## Boundaries

Despite the repository name, this is a production-oriented teaching baseline, NOT an audited production platform. Local catalog is read-only, no inventory or real payment integration, no TLS/auth/authorization, multi-region resilience, secret backend, backup policy, cluster or traffic-load certification. Actuator endpoints are intentionally reachable only through local host ports; the gateway routes API paths, not management endpoints.

This is an educational, localhost-only project. Use synthetic data and never expose it publicly with demo credentials. Do not mistake the reference for a deployed production service.
