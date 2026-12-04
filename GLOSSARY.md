# Glossary

This file defines the domain terms of this repo.

**Answer**
The `Answer` record holds the model text, the cited object ids and an `answered` flag.

**Non-answer**
A non-answer is the `Answer` with `answered` false, which the use case returns with no model call when retrieval finds no object.

**Citation**
A citation is an object id that the model reply cites and that retrieval returned.

**Retrieval**
Retrieval is one browse call to the `QueryService`, with no filter, text, sort or facet, and one page of `maxObjects` objects.

**InferencePort**
`InferencePort` is the outbound port with one method, `complete`, which takes a system prompt and a user prompt and returns a `String`.

**Scope**
A `Scope` is the kernel-identity record that holds a non-null `TenantId` and a non-null `Principal`.

**Field scope**
A field scope is the query-field `FieldScopeRequest` record that the use case builds for each retrieval.
