# 10. Policies loaded from a YAML file at startup

- **Status:** Accepted (supersedes [7](0007-hard-coded-policies-for-v1.md))
- **Date:** 2026-11-28

## Context

Policies were hard-coded in `App.main` ([ADR 7](0007-hard-coded-policies-for-v1.md)), so changing a limit meant a code change and a redeploy. Sift will need more than one policy, and the next steps (Docker, then Kubernetes) configure apps from the outside: environment variables and mounted files.

## Decision

- **Format: YAML**, a flat list where each entry is self-contained:
  ```yaml
  policies:
    # Sift chat: burst of 100, then a steady 10 requests/sec.
    - application: sift
      resource: chat
      capacity: 100
      refillRate: 10.0
  ```
- **Location:** the `SENTINEL_POLICIES` environment variable, defaulting to `config/policies.yml`. This is the same "env var with a default" pattern Sift uses for non-secret settings like `PORT`.
- **Loaded once, at startup**, in three steps with one job each:
  1. `PolicyLoader` handles I/O: file → `PolicyConfig` (`List<PolicyEntry>`), via Jackson's `YAMLMapper`.
  2. `PolicyConfig.toPolicies()` handles conversion: `PolicyConfig` → `Map<PolicyKey, Policy>`, and **rejects duplicate** `application`/`resource` pairs.
  3. The existing `InMemoryPolicyRegistry` takes that map **unchanged**.
- **Any bad config stops startup.** `PolicyEntry`'s compact constructor rejects blank names, `capacity < 1`, and a `refillRate` that isn't positive and finite. Jackson runs that constructor while reading the file.
- **`PolicyLoader.defaultYamlMapper()`** configures Jackson, and both `App.main` and the tests use it:
  - `ACCEPT_FLOAT_AS_INT` disabled: `capacity: 1.9` is rejected instead of becoming `1`.
  - `STRICT_DUPLICATE_DETECTION` enabled: a field repeated within one entry is rejected instead of the last one silently winning.

## Alternatives considered

- **JSON:** no new dependency (Jackson already reads it), but no comments. A policy file should explain its numbers.
- **YAML nested by application** (`sift:` → `chat:` → …): less repetition, but names become YAML map keys, and parsers differ on repeated keys (some silently keep one). A flat list makes duplicates visible to our own check.
- **Command-line argument for the path:** works, but environment variables are the standard way to configure containers.
- **Fail if `SENTINEL_POLICIES` is unset:** strictest, but breaks the zero-setup `./gradlew run`.
- **A `FilePolicyRegistry`** (what ADR 7 predicted): not needed. Loading is a startup concern and lookup is a runtime concern, so the registry stays as it was and only `App.main` changed.
- **Leaving validation to `TokenBucket`:** buckets are created lazily, on a principal's first request. A `capacity: 0` would start fine, then every request would get a `400` from the handler, telling clients *they* sent bad requests when the mistake was Sentinel's config.
- **Hot reload:** YAGNI. Policies change rarely, and a restart is fine.
- **Strict scalar types** (Jackson coercion config, ~8 lines): would reject `application: 42`, `application: true`, and `capacity: "100"`. YAML infers types from unquoted values by design, and Jackson coerces them to the record's types (it does the same for JSON). Strictness would force config authors to quote numeric-looking names, which works against choosing YAML for human-friendly config. Coerced values load exactly as written, so no limit is silently changed. Kept lenient.

## Consequences

- Changing a limit means editing the file and restarting. No rebuild.
- One new runtime dependency: `jackson-dataformat-yaml` (same Jackson family and version).
- Fits Kubernetes: mount the file from a ConfigMap and point `SENTINEL_POLICIES` at it.
- Policy values are validated twice: in `PolicyEntry` (the config's contract) and in `TokenBucket` (the algorithm's invariants), the same split as in [ADR 9](0009-check-api-contract.md).
- Known rough edges, acceptable for now:
  - Startup errors are raw stack traces. The cause is in there (e.g. `NoSuchFileException: nope.yml`), but it isn't friendly.
  - A file with no `policies:` key fails with a `NullPointerException` rather than a clear message.
  - An empty list starts a Sentinel with no policies, so every request gets a `404`.
  - `SENTINEL_POLICIES=""` (set but empty) isn't treated as unset.
