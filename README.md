# ucast-sdk

`ucast-sdk` is a Maven multi-module SDK for UCAST capabilities.

## Modules

- `ucast-core`: shared model and core contracts
- `ucast-parser`: parsing UCAST input into core model objects
- `ucast-validator`: validation rules and diagnostics
- `ucast-evaluator`: runtime evaluation
- `ucast-sql`: SQL integration
- `ucast-mongodb`: MongoDB integration
- `ucast-jpa`: JPA integration
- `ucast-sample`: runnable demo for parser, validator, evaluator, SQL, MongoDB, and JPA

## UCAST Model

The SDK models the expanded UCAST syntax as two expression types:

- `CompoundExpression`: `and`, `or`, `not`
- `FieldExpression`: `eq`, `ne`, `lt`, `lte`, `gt`, `gte`, `in`, `nin`, `contains`, `startswith`, `endswith`

JSON parsing starts from `JacksonUcastParser`, and schema-level validation starts from `DefaultUcastValidator`.

The source JSON Schema is bundled at `schema/ucast-expanded.schema.json` in `ucast-core`.

## SQL Rendering

`ucast-sql` renders a UCAST expression into a parameterized SQL predicate:

```java
UcastSqlRenderer renderer = new DefaultUcastSqlRenderer(
    SqlFieldResolver.fromMap(Map.of("age", "users.age", "name", "users.name"))
);

SqlPredicate predicate = renderer.render(expression);
// predicate.sql()        -> "(users.age >= ?) AND (users.name LIKE ? ESCAPE '\\')"
// predicate.parameters() -> [18, "%hai%"]
```

Prefer `SqlFieldResolver.fromMap(...)` for public APIs so client-provided field names are allowlisted before they become SQL identifiers.

## JPA Criteria

`ucast-jpa` builds a `jakarta.persistence.criteria.Predicate` from the same UCAST model:

```java
UcastJpaPredicateBuilder builder = new DefaultUcastJpaPredicateBuilder(
    JpaPathResolver.fromMap(Map.of("age", "age", "name", "profile.name"))
);

Predicate predicate = builder.build(expression, new JpaCriteriaContext<>(criteriaBuilder, root));
```

Use `JpaPathResolver.fromMap(...)` for public APIs to keep client-facing fields separate from entity paths.

## MongoDB Rendering

`ucast-mongodb` renders a UCAST expression into a MongoDB filter document represented as `Map<String, Object>`:

```java
UcastMongoRenderer renderer = new DefaultUcastMongoRenderer(
    MongoFieldResolver.fromMap(Map.of("age", "profile.age", "name", "profile.name"))
);

MongoFilter filter = renderer.render(expression);
// filter.document() -> { "$and": [{ "profile.age": { "$gte": 18 } }, ...] }
```

The module stays driver-neutral; pass `filter.document()` into your MongoDB driver or convert it to `Document` at the application boundary.

## Partial Evaluation

`ucast-evaluator` can reduce an expression against known in-memory values while preserving the unknown part:

```java
PartialUcastEvaluator evaluator = new DefaultPartialUcastEvaluator();

PartialEvaluationResult result = evaluator.evaluate(
    expression,
    UcastFieldResolver.fromMap(Map.of("tenantId", "acme"))
);

// result.value()    -> Optional<Boolean> when fully resolved
// result.residual() -> Optional<UcastExpression> for the remaining unknown filter
```

This is useful when one part of a filter can be checked in memory and the residual expression should still be rendered by `ucast-sql`, `ucast-jpa`, or another integration.

## Build

```bash
mvn clean verify
```

## Sample

Run the end-to-end sample:

```bash
mvn -pl ucast-sample -am exec:java
```

The sample parses a UCAST JSON expression, validates it, partially evaluates `tenantId`, renders the residual filter to SQL and MongoDB, then executes the same residual filter through JPA Criteria against an H2 in-memory database.

## Credits

This project uses and references ideas from [stalniy/ucast](https://github.com/stalniy/ucast), the original UCAST project.

## Release

Publishing uses the Maven Central Portal through `org.sonatype.central:central-publishing-maven-plugin`.

Required GitHub Actions secrets:

- `CENTRAL_USERNAME`: Maven Central Portal token username
- `CENTRAL_PASSWORD`: Maven Central Portal token password
- `GPG_PRIVATE_KEY`: ASCII-armored private key
- `GPG_PASSPHRASE`: private key passphrase

Create a release by pushing a version tag such as `v0.1.0`, or by running the `Release` workflow manually.
