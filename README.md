# together-api

The HTTP API for Together, a couples app. Two partners keep one shared record of intimate moments. Each moment, and every change to it, is an **event**: a small record encrypted on the phone. The API stores and relays the encrypted events, but can't read them.

## Quickstart

You need Java 21. The server is Kotlin with Ktor.

```bash
./gradlew test        # runs the scenario tests
./gradlew run         # needs TOGETHER_AUTH_ISSUER and TOGETHER_AUTH_JWK_SET_URI; PORT defaults to 8080
```

Sign-in is handled by an external identity provider that issues JWTs. The API accepts a token only when the provider signed it, it names the provider as issuer and the API as audience, and it carries a `sub` (the caller's id).

| Variable | Meaning |
|---|---|
| `TOGETHER_AUTH_ISSUER` | the provider's issuer URL (the token's `iss`) |
| `TOGETHER_AUTH_JWK_SET_URI` | where the provider publishes its signing keys |
| `TOGETHER_AUTH_AUDIENCE` | the audience tokens must name; default `together-api` |
| `TOGETHER_AUTH_KEY_SET_CONNECT_TIMEOUT` | how long to wait to connect to the key set; default `5s` |
| `TOGETHER_AUTH_CLOCK_LEEWAY` | how far a token's times may be off; default `60s` |
| `TOGETHER_AUTH_KEY_SET_READ_TIMEOUT` | how long to wait for the key set to answer; default `5s` (past it, a token whose key id hasn't been fetched yet gets `503`) |

Health probes: `/livez` and `/readyz`.

## API contract and shared models

`specs/openapi.yaml` is the API contract: every endpoint, request and response body, and error code. The `shared` module turns it into Kotlin request and response models for the server and both phone apps, so the three can't drift apart. The apps start using them with the app work, and the server with its first endpoint.

```bash
./gradlew :shared:openApiGenerate   # writes the models to shared/build/generated/openapi
./gradlew :shared:jvmTest           # checks each model reads and writes the JSON the spec shows
```

The models are generated on every build and never committed. `shared` is a Kotlin Multiplatform module with JVM and iOS targets. Linux compiles the iOS code but can't link it or run its tests, so CI does that in a separate macOS job. Read an error body with `Json { ignoreUnknownKeys = true }`: the contract lets an error carry members beyond its code, such as `instance`. Every other body is read strictly. `SpecTest` checks that the spec names exactly the endpoints and exactly the error codes the requirements define.

## Design

The design lives in `.specs/couples-v1/`:

- `decisions.md`: what was decided and why, including industry practice
- `requirements.md`: the API requirements (EARS)
- `test-model.md` and `test-scenarios.md`: the test scenarios the specs run
- `dependencies.md`: each external fact the design relies on, with its source
- `plan.md`: the order of the work

`test-scenarios.md` is generated from `requirements.md` and `test-model.md` by the covering-arrays generator in the tosspaper skills' `test` skill. Never edit it by hand. The scenario tests (such as `AuthScenariosTest`) read their model's rows from that file and run one test per scenario, named by the scenario's id. Own cases (API-009, API-065) are written by hand from `test-model.md`. Tests are Kotest specs under `src/test/kotlin`.
