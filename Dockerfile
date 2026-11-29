# syntax=docker/dockerfile:1

# ---- Build stage: full JDK + Gradle, discarded after the build ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src

# Build files first, so the Gradle download and dependencies are cached
# as a layer and only re-fetched when these files change.
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
RUN ./gradlew --no-daemon dependencies --configuration runtimeClasspath > /dev/null

# Then the source. installDist builds build/install/sentinel/ with
# bin/sentinel (a launch script) and lib/ (our jar + Jackson).
# Tests run in CI, not here.
COPY src ./src
RUN ./gradlew --no-daemon installDist

# ---- Runtime stage: JRE only, no compiler or Gradle ----
FROM eclipse-temurin:25-jre

# Don't run as root.
RUN groupadd --system sentinel && useradd --system --gid sentinel sentinel

# WORKDIR makes the default policy path (config/policies.yml) resolve to
# /app/config/policies.yml. Override with SENTINEL_POLICIES, e.g. a
# Kubernetes ConfigMap mounted somewhere else.
WORKDIR /app
COPY --from=build /src/build/install/sentinel/ ./
COPY config/policies.yml ./config/policies.yml

USER sentinel
EXPOSE 8080

# Exec form: the launch script execs java, so java becomes PID 1 and gets
# SIGTERM directly when Docker or Kubernetes stops the container.
ENTRYPOINT ["bin/sentinel"]
