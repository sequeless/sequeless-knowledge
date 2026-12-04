# Diagrams

## Maven dependencies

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

## Answer flow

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

## Autoconfiguration

`KnowledgeAutoConfiguration` runs after `QueryServiceAutoConfiguration` from `query-spring-boot-autoconfig`. As a result, the `QueryService` bean is available before the `KnowledgeAutoConfiguration` conditions run.

```mermaid
flowchart TD
    qac["QueryServiceAutoConfiguration runs first"] --> cond{"QueryService, SchemaSource and InferencePort beans present?"}
    cond -- "no" --> skip["No bean registered"]
    cond -- "yes" --> has{"Host has AnswerQuestion bean?"}
    has -- "yes" --> skip
    has -- "no" --> reg["Register answerQuestion"]
```
