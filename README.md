# Production-Oriented Microservices Platform

Project 10 · Capstone: independently deployed Spring Boot services, gateway, durable orders, bounded resilience, correlation, metrics, health checks, container packaging and Kubernetes deployment examples.

**Using IntelliJ IDEA Community Edition?** [Jump to the local setup and run guide](#run-locally-in-intellij-idea-community-edition).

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

## Run locally in IntelliJ IDEA Community Edition

### 1. Open the project and choose a branch

1. Install **IntelliJ IDEA Community Edition**, Git, and a JDK (Java 17 is the tested baseline; use it for the most reproducible experience). In IntelliJ, select **File → Project Structure → Project**, choose a JDK, and set the language level to 17 (or SDK default if it is 17).
2. On the Welcome screen, choose **Get from VCS / Clone Repository** (or **File → New → Project from Version Control**). Paste `https://github.com/unknown-creator001/production-ready-microservices-platform.git`, select a local directory, and click **Clone**. If already cloned, open the checked-out folder instead.
3. Start on **main** to run the working example. Use the Git branch widget to select `main`, then pull the latest changes. When ready to solve it yourself, select `starter` (or use the Terminal: `git switch starter`), create your own branch with `git switch -c my-learning`, and keep your changes there. If you already have uncommitted work, commit or stash it before switching. TODO methods and failing behavior/tests on starter are intentional.
4. If IntelliJ has not imported the Maven project, choose **File → Open**, select the repository's root `pom.xml`, and open as a project. Alternatively, right-click `pom.xml` and select **Add as Maven Project** if shown. Wait for indexing and dependency downloads. In the **Maven** tool window, click **Reload All Maven Projects** if dependencies are red. Set Maven importer/runner JDK to Java 17 in **Settings/Preferences → Build, Execution, Deployment → Build Tools → Maven** if necessary. Use bundled Maven from the tool window or install Maven 3.9+ for the `mvn` terminal commands (`mvn -version`).

### 2. Run from IntelliJ

Use a standard **Application** run configuration, not a Spring Boot-specific configuration. Community Edition supports running the Java entry point and debugging it without an Ultimate license. Open the entry point listed below and click the green triangle next to `public static void main(String[] args)` → **Run**. For a reusable configuration, choose **Run → Edit Configurations → + → Application**, select the listed Main class, the Java 17 SDK, and the module containing that class. Set **Working directory** to the repository root (the folder containing this README). If fields are hidden, use **Modify options**. The **Program arguments** field is for application/CLI arguments, not VM options.

There are two Java modules and an Nginx gateway. Choose **one** of the following run modes (do not run both at once because ports conflict).

**A. Debug both Java services in IDEA Community:**

```bash
docker compose up -d --wait postgres
```

Import the root Maven project. Create two standard Application run configurations:

| Name | Main class | Module | HTTP port |
|---|---|---|---|
| Catalog | `learning.catalog.Application` | `catalog-service` | 8081 |
| Orders | `learning.platformorders.Application` | `order-service` | 8082 |

Leave program arguments and environment variables blank. Run Catalog first, then Orders. Default configuration uses PostgreSQL `platform_orders` at 5432 and the catalog at 8081. In this mode there is no Nginx gateway: send calls directly to each service.

**B. Run the complete stack including the gateway:** Stop both IntelliJ Java sessions, then in Terminal use:

```bash
docker compose up -d --wait postgres
docker compose up -d --build catalog orders gateway
docker compose ps
```

Wait until the services start (run `docker compose logs -f catalog orders gateway` to watch; Ctrl+C stops log following only). Gateway URL: http://localhost:8080. This mode runs the Java apps in containers, not directly under IntelliJ Debug. For the optional Prometheus service, follow [README](README.md) and [OPERATIONS.md](OPERATIONS.md).

### 3. Try the platform

Use IntelliJ's **Terminal** for the following curl examples (macOS/Linux/Git Bash syntax) or reproduce the method, URL, headers and JSON body in Postman. On Windows PowerShell use `curl.exe` rather than the legacy `curl` alias; you may prefer Postman for JSON quoting. A browser works for simple GET endpoints only. No paid IntelliJ HTTP Client plugin is required.

For mode A:
```bash
curl -i http://localhost:8081/api/catalog/NOTE-01
curl -i -X POST http://localhost:8082/api/orders -H 'Idempotency-Key: intellij-demo-1' -H 'Content-Type: application/json' -d '{"sku":"NOTE-01","quantity":2}'
curl http://localhost:8082/actuator/health/readiness
```

For mode B use port 8080 for both API calls (actuator endpoints still use their specific port). Expect 201 for a new order, 200 for the same key and equivalent request. Use a new key for new experiments. Consult [API.md](API.md) for failures and idempotent replays, [OPERATIONS.md](OPERATIONS.md) for local monitoring and optional Kubernetes. Only in mode B run `bash scripts/platform-smoke.sh` after all containers are healthy (macOS/Linux/Git Bash).

### 4. Test and debug

- In the Project window, expand `src/test/java` (or the listed service modules' test folders). Right-click the test class or test method and choose **Run**. Alternatively open the Maven tool window and run the root **Lifecycle → test**, or run `mvn test` / `mvn verify` in IntelliJ's Terminal from the root.
- Click the gutter beside a line of business logic to place a breakpoint. Run the Application configuration using **Debug** (bug icon). Trigger the same console action or HTTP request; inspect variables, step over/into methods and resume. Use Run/Stop to terminate. Tests on main should pass with any stated infrastructure running; tests on starter intentionally fail until the TODOs are implemented.

### 5. Troubleshooting and cleanup

- **Red imports / unresolved dependencies:** check the JDK, reload Maven and let dependency downloads finish; run `mvn clean test` from the repository root if Maven is installed.
- **Unexpected TODO / UnsupportedOperationException:** verify the branch. To play with the complete app, run `main`; do not delete or overwrite your learning branch.
- **Port 8080 already in use:** stop the previous project's Run configuration (red square) and any old Compose stack. Run one repository at a time. For a single service you can also set Program arguments to `--server.port=8085` and change your request URLs; keep the documented ports for multi-service labs.
- **Connection refused:** wait for startup to complete and check IntelliJ's Run console for exceptions (the application must be running when you send HTTP requests).
- **Docker or database connection error:** launch Docker Desktop (or compatible Docker Engine with Compose v2), check `docker compose ps` and `docker compose logs` from the correct repo, and confirm ports are free. Stop the other projects' containers before starting this stack.
- Stop the Java process(es) with IntelliJ's Stop button, then run `docker compose down` in Terminal. Only use `docker compose down -v` when you explicitly want to delete this lab's local volumes/data; it is destructive. Use synthetic data only.


See also [JetBrains: Run applications](https://www.jetbrains.com/help/idea/running-applications.html) and [Run configuration arguments and environment variables](https://www.jetbrains.com/help/idea/program-arguments-and-environment-variables.html).
