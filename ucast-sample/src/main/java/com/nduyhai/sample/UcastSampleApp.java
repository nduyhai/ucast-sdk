package com.nduyhai.sample;

import com.nduyhai.core.UcastExpression;
import com.nduyhai.evaluator.DefaultPartialUcastEvaluator;
import com.nduyhai.evaluator.PartialEvaluationResult;
import com.nduyhai.evaluator.PartialUcastEvaluator;
import com.nduyhai.evaluator.UcastFieldResolver;
import com.nduyhai.jpa.DefaultUcastJpaPredicateBuilder;
import com.nduyhai.jpa.JpaCriteriaContext;
import com.nduyhai.jpa.JpaPathResolver;
import com.nduyhai.jpa.UcastJpaPredicateBuilder;
import com.nduyhai.mongodb.DefaultUcastMongoRenderer;
import com.nduyhai.mongodb.MongoFieldResolver;
import com.nduyhai.mongodb.MongoFilter;
import com.nduyhai.mongodb.UcastMongoRenderer;
import com.nduyhai.parser.JacksonUcastParser;
import com.nduyhai.parser.UcastParser;
import com.nduyhai.sql.DefaultUcastSqlRenderer;
import com.nduyhai.sql.SqlFieldResolver;
import com.nduyhai.sql.SqlPredicate;
import com.nduyhai.sql.UcastSqlRenderer;
import com.nduyhai.validator.DefaultUcastValidator;
import com.nduyhai.validator.UcastValidator;
import com.nduyhai.validator.ValidationResult;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.util.List;
import java.util.Map;

public final class UcastSampleApp {
    private static final String SAMPLE_JSON = """
            {
              "type": "compound",
              "operator": "and",
              "value": [
                { "type": "field", "field": "tenantId", "operator": "eq", "value": "acme" },
                { "type": "field", "field": "age", "operator": "gte", "value": 18 },
                { "type": "field", "field": "name", "operator": "contains", "value": "Hai" }
              ]
            }
            """;

    private UcastSampleApp() {
    }

    public static void main(String[] args) {
        UcastParser parser = new JacksonUcastParser();
        UcastExpression expression = parser.parse(SAMPLE_JSON);
        System.out.println("Parsed expression: " + expression);

        UcastValidator validator = new DefaultUcastValidator();
        ValidationResult validation = validator.validate(expression);
        System.out.println("Valid: " + validation.valid());
        System.out.println("Violations: " + validation.violations());

        PartialUcastEvaluator evaluator = new DefaultPartialUcastEvaluator();
        PartialEvaluationResult partial = evaluator.evaluate(
                expression,
                UcastFieldResolver.fromMap(Map.of("tenantId", "acme"))
        );
        System.out.println("Partial value: " + partial.value());
        System.out.println("Residual expression: " + partial.residual());

        UcastExpression residual = partial.residual().orElse(expression);
        renderSql(residual);
        renderMongo(residual);
        runJpaDemo(residual);
    }

    private static void renderSql(UcastExpression expression) {
        UcastSqlRenderer renderer = new DefaultUcastSqlRenderer(SqlFieldResolver.fromMap(Map.of(
                "tenantId", "tenant_id",
                "age", "age",
                "name", "name"
        )));
        SqlPredicate predicate = renderer.render(expression);
        System.out.println("SQL predicate: " + predicate.sql());
        System.out.println("SQL parameters: " + predicate.parameters());
    }

    private static void renderMongo(UcastExpression expression) {
        UcastMongoRenderer renderer = new DefaultUcastMongoRenderer(MongoFieldResolver.fromMap(Map.of(
                "tenantId", "tenantId",
                "age", "profile.age",
                "name", "profile.name"
        )));
        MongoFilter filter = renderer.render(expression);
        System.out.println("MongoDB filter: " + filter.document());
    }

    private static void runJpaDemo(UcastExpression expression) {
        EntityManagerFactory factory = Persistence.createEntityManagerFactory("ucast-sample");
        try {
            seed(factory);
            EntityManager entityManager = factory.createEntityManager();
            try {
                CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
                CriteriaQuery<UserAccount> query = criteriaBuilder.createQuery(UserAccount.class);
                Root<UserAccount> root = query.from(UserAccount.class);

                UcastJpaPredicateBuilder builder = new DefaultUcastJpaPredicateBuilder(JpaPathResolver.fromMap(Map.of(
                        "tenantId", "tenantId",
                        "age", "age",
                        "name", "name"
                )));
                Predicate predicate = builder.build(expression, new JpaCriteriaContext<>(criteriaBuilder, root));
                query.select(root).where(predicate);

                List<UserAccount> users = entityManager.createQuery(query).getResultList();
                System.out.println("JPA matching users: " + users.stream().map(UserAccount::getName).toList());
            } finally {
                entityManager.close();
            }
        } finally {
            factory.close();
        }
    }

    private static void seed(EntityManagerFactory factory) {
        EntityManager entityManager = factory.createEntityManager();
        try {
            entityManager.getTransaction().begin();
            entityManager.persist(new UserAccount("acme", "Hai Nguyen", 30));
            entityManager.persist(new UserAccount("acme", "Lan Tran", 22));
            entityManager.persist(new UserAccount("other", "Other User", 40));
            entityManager.getTransaction().commit();
        } finally {
            entityManager.close();
        }
    }
}
