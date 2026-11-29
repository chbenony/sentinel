# 🛡️ Sentinel ✨

[![CI](https://github.com/chbenony/sentinel/actions/workflows/ci.yml/badge.svg)](https://github.com/chbenony/sentinel/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/chbenony/sentinel)](https://github.com/chbenony/sentinel/releases)
![Java 25](https://img.shields.io/badge/Java-25-orange?logo=openjdk)

☕ **Java 25** · 🐘 Gradle · 🧪 JUnit 6 · 📦 Jackson 3

**Sentinel** is a protocol-agnostic rate-limiting service. Clients ask *"may this principal spend `cost` on this resource right now?"* and Sentinel answers with a token-bucket decision.

It is built for [Sift](https://github.com/chbenony/sift) (an AI gateway with its own UI that Écoute also uses), but it knows nothing about AI, MCP, or any client's domain: just `principal`, `application`, `resource`, and `cost`.

## 🚦 Status

**v0.1.0** — a single node with in-memory state.

- ✅ Thread-safe token bucket with lazy refill, covered by concurrency tests
- ✅ `POST /v1/limits/check` on the JDK `HttpServer` with virtual threads
- ✅ Fails closed on unknown policies
- ✅ Policies loaded from a YAML file, validated at startup
- ✅ `GET /healthz` and a Docker image
- ⏳ Shared state across instances (Redis) — until then, run one instance
- ⏳ Metrics and client authentication

## 🚀 Quick start

Requires JDK 25 (Gradle's toolchain support can download it for you).

```sh
./gradlew run
```

In another terminal:

```sh
curl -i -X POST localhost:8080/v1/limits/check \
  -d '{"principal":"alice","application":"sift","resource":"chat","cost":1}'
```

```json
{"allowed":true,"remaining":99,"retryAfterMillis":0}
```

The sample policy in [`config/policies.yml`](config/policies.yml) gives `sift`/`chat` a burst of 100, refilling 10 tokens per second.

## ⚙️ Configuration

Policies live in a YAML file, read once at startup:

```yaml
policies:
  # Sift chat: burst of 100, then a steady 10 requests/sec.
  - application: sift
    resource: chat
    capacity: 100      # max tokens = largest burst (integer >= 1)
    refillRate: 10.0   # tokens per second (> 0, decimals allowed)
```

Sentinel reads its settings from environment variables:

| Variable | Default | Purpose |
|---|---|---|
| `SENTINEL_POLICIES` | `config/policies.yml` | Path to the policy file |
| `PORT` | `8080` | Port to listen on |

```sh
SENTINEL_POLICIES=/etc/sentinel/policies.yml PORT=9090 ./gradlew run
```

- 🚫 Each `application`/`resource` pair may appear only once.
- 💥 A missing file, a duplicate, or an invalid value **stops Sentinel at startup**, so bad config can't reach clients.
- 🔄 Changes take effect on restart.

Why YAML and an env var: see [ADR 10](docs/decisions/0010-policies-from-yaml-config.md).

## 🐳 Docker

```sh
docker build -t sentinel .
docker run --rm -p 8080:8080 sentinel
```

The image includes `config/policies.yml`. To use your own, mount it and point `SENTINEL_POLICIES` at it:

```sh
docker run --rm -p 8080:8080 \
  -v "$PWD/my-policies.yml:/etc/sentinel/policies.yml:ro" \
  -e SENTINEL_POLICIES=/etc/sentinel/policies.yml \
  sentinel
```

Why it's built this way (multi-stage, non-root, exec-form entrypoint): see [ADR 11](docs/decisions/0011-healthz-and-container-packaging.md).

## 🔌 API

### `GET /healthz`

`200` + `{"status":"ok"}` when Sentinel is up. Any other method gets `405`. Use it for liveness and readiness probes.

### `POST /v1/limits/check`

| Request field | Type | Notes |
|---|---|---|
| `principal` | string | Who is spending (user, API key, …). Each principal gets its own bucket. |
| `application` | string | Together with `resource`, selects the policy. |
| `resource` | string | |
| `cost` | integer | Tokens to spend; must be ≥ 1 and ≤ the policy's capacity. |

| Response field | Type | Notes |
|---|---|---|
| `allowed` | boolean | Whether the request may proceed. Tokens are spent only if `true`. |
| `remaining` | integer | Tokens left in the bucket (floored). |
| `retryAfterMillis` | integer | When denied, how long until `cost` tokens are available (rounded up). `0` when allowed. |

| Status | Meaning |
|---|---|
| `200` | A decision was made — **both allowed and denied**. Check `allowed`. |
| `400` | Malformed JSON, missing/blank fields, or an invalid cost |
| `404` | No policy for this `application`/`resource` |
| `405` | Method other than `POST` |

Why a denial is a `200` and not a `429`: see [ADR 9](docs/decisions/0009-check-api-contract.md).

## 🛠️ Development

```sh
./gradlew test    # unit, concurrency, and HTTP tests
./gradlew build
```

## 📚 Docs

- [Architecture diagram](docs/architecture.md)
- [Architecture decision records](docs/decisions/README.md) — what was chosen, what was rejected, and why
