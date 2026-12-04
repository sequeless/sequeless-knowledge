# sequeless-knowledge

sequeless-knowledge is a Java library. It answers a question over stored Sequeless objects. It reads a page of those objects through the Query side and sends them to a model that the host supplies.

## Use it

A Spring Boot host adds `knowledge-spring-boot-autoconfig`, which brings `knowledge-core` with it.

```xml
<dependency>
  <groupId>org.sequeless</groupId>
  <artifactId>knowledge-spring-boot-autoconfig</artifactId>
  <version><version></version>
</dependency>
```

Replace `<version>` with the version in the [Status](#status) section. Maven reads the artifacts from GitHub Packages, which needs a token with `read:packages`. See [Build and test](#build-and-test).

The host supplies a `SchemaSource` bean and an `InferencePort` bean. The host also adds `query-spring-boot-autoconfig`, which needs a `DataSource` bean. Its `QueryServiceAutoConfiguration` supplies the `QueryService` bean.

Without Spring Boot, the host depends on `knowledge-core` and calls `AnswerQuestionFactory.create` with a `QueryService`, a `SchemaSource` and an `InferencePort`.

An adapter author implements `InferencePort` for a model provider. The author extends the abstract `InferencePortContract` from `knowledge-testkit` to test the adapter. This repo contains no provider adapter ([ADR 0002](docs/adr/0002-inference-port-has-no-adapter-here.md)).

## Modules

| Module | Purpose |
|---|---|
| [`knowledge-core`](knowledge-core/) | the `AnswerQuestion` use case, the `InferencePort` SPI, and the prompt and citation rules |
| [`knowledge-testkit`](knowledge-testkit/) | the `InferencePort` contract and a recording fake |
| [`knowledge-spring-boot-autoconfig`](knowledge-spring-boot-autoconfig/) | registers `AnswerQuestion` when the host supplies its beans |

## Design

### Public contracts

Paths are under `<module>/src/main/java/org/sequeless/knowledge/`.

| Type | Location | Role |
|---|---|---|
| `AnswerQuestion` | `knowledge-core`, `api/AnswerQuestion.java:15` | Use case. One method: `answer(AnswerRequest)` at `:31`. |
| `AnswerRequest` | `knowledge-core`, `api/AnswerRequest.java:26` | Input. `maxObjects` must be from 1 to 500 (`:52`). |
| `Answer` | `knowledge-core`, `api/Answer.java:19` | Result: text, citations, answered. `noAnswer()` at `:49`. |
| `AnswerQuestionFactory` | `knowledge-core`, `api/AnswerQuestionFactory.java:15` | Builds the use case without Spring. `create` at `:26`. |
| `InferencePort` | `knowledge-core`, `spi/InferencePort.java:12` | Model port. One method: `complete(systemPrompt, userPrompt)` at `:22`. |
| `FakeInferencePort` | `knowledge-testkit`, `testkit/FakeInferencePort.java:14` | Recording fake. `replying()` at `:32`, `calls()` at `:52`. |
| `InferencePortContract` | `knowledge-testkit`, `testkit/InferencePortContract.java:30` | Abstract JUnit contract with 3 tests. |
| `KnowledgeAutoConfiguration` | `knowledge-spring-boot-autoconfig`, `autoconfigure/KnowledgeAutoConfiguration.java:22` | Registers `answerQuestion` (`:27`). No configuration properties. |

The query-field types `ClassRef`, `VersionPolicy` and `TraversalConfig` appear in `AnswerRequest`. A change to them is a change to the public API of this library.

### Boundaries

ArchUnit rules in the `BoundaryRulesTest` of each module apply these limits.

- Core has no Spring (`knowledge-core` test, line 27).
- API and SPI types never depend on `internal`. The factory reaches it only through `DefaultAnswerQuestion` (`knowledge-core` test, lines 51 and 68).
- Autoconfiguration never reaches the `internal` package (`knowledge-spring-boot-autoconfig` test, line 50).

### Maven dependencies

Solid arrows are compile scope. Dashed arrows are test scope.

```mermaid
flowchart LR
    core["knowledge-core"]
    testkit["knowledge-testkit"]
    auto["knowledge-spring-boot-autoconfig"]
    subgraph kernel["sequeless-kernel"]
        kid["kernel-identity"]
        kval["kernel-values"]
    end
    subgraph ontology["sequeless-ontology"]
        schema["schema-contract"]
    end
    subgraph query["sequeless-query"]
        qcore["query-core"]
        qfield["query-field"]
        qtest["query-testkit"]
        qfix["query-field-testfixtures"]
        qauto["query-spring-boot-autoconfig"]
    end
    subgraph spring["Spring Boot"]
        sboot["spring-boot-autoconfigure"]
        sctx["spring-context"]
    end
    core --> kid & kval & schema & qcore & qfield
    core -.-> qtest & qfix
    testkit --> core
    auto --> core & schema & qcore & sboot & sctx
    auto -.-> testkit & qfield & qauto & kid & kval
```

### Answer flow

The use case reads the Schema, makes one browse call, and makes at most one model call.

```mermaid
sequenceDiagram
    participant Host
    participant DefaultAnswerQuestion
    participant SchemaSource
    participant QueryService
    participant InferencePort
    Host->>DefaultAnswerQuestion: answer(AnswerRequest)
    DefaultAnswerQuestion->>SchemaSource: schema(tenantId)
    SchemaSource-->>DefaultAnswerQuestion: Schema
    DefaultAnswerQuestion->>QueryService: browse(FieldScopeRequest, page of maxObjects)
    QueryService-->>DefaultAnswerQuestion: BrowseResult
    alt no items retrieved
        DefaultAnswerQuestion-->>Host: Answer.noAnswer(), no model call
    else items retrieved
        DefaultAnswerQuestion->>InferencePort: complete(systemPrompt, userPrompt)
        InferencePort-->>DefaultAnswerQuestion: reply text
        DefaultAnswerQuestion-->>Host: Answer, with cited ids that were retrieved
    end
```

### Autoconfiguration

`KnowledgeAutoConfiguration` runs after `QueryServiceAutoConfiguration` from `query-spring-boot-autoconfig`. As a result, the `QueryService` bean is available before the `KnowledgeAutoConfiguration` conditions run.

```mermaid
flowchart TD
    qac["QueryServiceAutoConfiguration runs first"] --> cond{"QueryService, SchemaSource and InferencePort beans present?"}
    cond -- "no" --> skip["No bean registered"]
    cond -- "yes" --> has{"Host has AnswerQuestion bean?"}
    has -- "yes" --> skip
    has -- "no" --> reg["Register answerQuestion"]
```

## Status

The library is pre-1.0. The current release is 0.1.0. The maintainers update the library.

- Versions come from `.release-please-manifest.json`, which lists the version of each module. Release-please updates it.
- The release workflow publishes the released artifacts to GitHub Packages.
- Each module takes its Maven parent, `sequeless-build-parent`, at version 0.1.3.

**Now:** No pull request is open.

**Deferred by decision:**

- A provider adapter ([ADR 0002](docs/adr/0002-inference-port-has-no-adapter-here.md)). `complete` returns a `String`, so a structured reply needs a new method or port.
- A `QueryService` read use case. It is an additive change ([ADR 0001](docs/adr/0001-knowledge-is-read-only-over-the-query-side.md)).
- A write port. It needs a host that uses it and a new ADR ([ADR 0001](docs/adr/0001-knowledge-is-read-only-over-the-query-side.md)).

**Open:** The repo records no host yet. Issue #1 is the Renovate dependency dashboard.

## Build and test

Prerequisites:

- JDK 25. The devcontainer in `.devcontainer/` provides it.
- The Maven wrapper, `./mvnw`, which the repo commits. No local Maven install is needed.
- A GitHub token with `read:packages`, exported as `GITHUB_PACKAGES_TOKEN` before each Maven run. Maven reads the parent POM and the released artifacts from GitHub Packages. The `github` server in `~/.m2/settings.xml` reads the token from that variable. The `sequeless-build` README has the full server entry.

```bash
make verify
```

Run `make help` for the other targets.

## Documentation

- [`CONTRIBUTING.md`](CONTRIBUTING.md): the contributor process and the quality gates.
- [`GLOSSARY.md`](GLOSSARY.md): the domain terms of this repo.
- [`docs/adr/`](docs/adr/): the architecture decision records.

## Related repositories

- `sequeless-build`: supplies the Maven parent `sequeless-build-parent` and the reusable CI workflows.
- `sequeless-kernel`: supplies `kernel-identity` (scope, tenant, principal) and `kernel-values` (object ids, values).
- `sequeless-ontology`: supplies `schema-contract`, which holds the `SchemaSource` read port.
- `sequeless-query`: supplies `query-core`, `query-field` and the Query side autoconfiguration.

## License

This project is licensed under the [Apache License 2.0](LICENSE).
