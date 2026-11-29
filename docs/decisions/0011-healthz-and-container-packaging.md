# 11. `/healthz` and container packaging

- **Status:** Accepted
- **Date:** 2026-11-28

## Context

Sift runs on Render, and Sentinel needs to run where Sift can reach it. The next steps (a local Kubernetes experiment, then a Render deploy) both run container images and need a way to ask "is this instance OK?".

## Decision

**Health check**

- `GET /healthz` → `200` + `{"status":"ok"}`. Any other method → `405` + `Allow: GET`.
- **One endpoint for both liveness and readiness.** Sentinel has no dependencies: policies load at startup, and a bad config means the process never starts. If it answers, it's ready.
- The body is a precomputed constant, not Jackson, because it never changes.

**Configuration**

- The listen port comes from `PORT`, defaulting to `8080`. That's the convention platforms like Render, Heroku, and Cloud Run use to tell an app which port to bind, and it matches Sift.

**Container image** (`Dockerfile`)

- **Multi-stage build:** `eclipse-temurin:25-jdk` runs `./gradlew installDist`, and `eclipse-temurin:25-jre` runs the result. The final image has no compiler, Gradle, or sources.
- Build files are copied before `src/`, so dependency downloads are a cached layer.
- **Tests don't run in the image build.** CI runs them on every push.
- `WORKDIR /app` + copying `config/policies.yml`, so the default policy path works unchanged. `SENTINEL_POLICIES` can point at a mounted file instead (e.g. a Kubernetes ConfigMap).
- Runs as a non-root `sentinel` user.
- Exec-form `ENTRYPOINT`; the launch script `exec`s Java, so Java is PID 1 and receives `SIGTERM` directly. (`docker stop` exits in under a second instead of waiting out the 10 s timeout.)

**Deployment shape (planned)**

- Sift stays the public, authenticated edge. Sentinel runs as a **private** service that only Sift can reach (on Render, a Private Service), and trusts the `principal` Sift sends.

## Alternatives considered

- **Separate `/livez` and `/readyz`:** no difference between them until Sentinel has a dependency like Redis. Split them then.
- **`/healthz` via a Jackson record:** consistent with `CheckResponse`, but it needs a mapper just to write a fixed string.
- **A fat jar (Shadow plugin):** a new plugin, when the `application` plugin's `installDist` already produces a runnable layout.
- **Building the jar on the host and copying it in:** the image would depend on the host's JDK and build state. Building inside the image is reproducible.
- **Running tests in `docker build`:** slower image builds for a check CI already does.
- **Docker `HEALTHCHECK`:** Kubernetes ignores it and uses its own probes, and the JRE image would need `curl` installed.
- **Sentinel as a public service with its own auth:** more work now, for a single client. Revisit when there's a second client.

## Consequences

- `docker build -t sentinel .` produces a runnable image (~390 MB, mostly the Ubuntu base and full JRE). A smaller base or a `jlink` runtime could shrink it later.
- Kubernetes liveness and readiness probes can both point at `/healthz`.
- Two handlers now share the "405 + `Allow`" and "write a fixed body" code. Extract a helper if a third handler appears.
- Sentinel's security depends on being reachable only by Sift until client authentication exists.
