package com.nduyhai.jpa;

import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.CompoundOperator;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastArray;
import com.nduyhai.core.UcastExpression;
import com.nduyhai.core.UcastScalar;
import com.nduyhai.core.UcastValue;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class DefaultUcastJpaPredicateBuilder implements UcastJpaPredicateBuilder {
    private static final char LIKE_ESCAPE = '\\';

    private final JpaPathResolver pathResolver;

    public DefaultUcastJpaPredicateBuilder() {
        this(JpaPathResolver.strictPath());
    }

    public DefaultUcastJpaPredicateBuilder(JpaPathResolver pathResolver) {
        this.pathResolver = Objects.requireNonNull(pathResolver, "pathResolver");
    }

    @Override
    public Predicate build(UcastExpression expression, JpaCriteriaContext<?> context) {
        Objects.requireNonNull(expression, "expression");
        Objects.requireNonNull(context, "context");
        return buildExpression(expression, context);
    }

    private Predicate buildExpression(UcastExpression expression, JpaCriteriaContext<?> context) {
        if (expression instanceof CompoundExpression compound) {
            return buildCompound(compound, context);
        }
        if (expression instanceof FieldExpression field) {
            return buildField(field, context);
        }
        throw new JpaRenderException("Unsupported expression: " + expression.getClass().getName());
    }

    private Predicate buildCompound(CompoundExpression expression, JpaCriteriaContext<?> context) {
        if (expression.value().isEmpty()) {
            throw new JpaRenderException("compound.value must contain at least one expression");
        }

        CriteriaBuilder criteriaBuilder = context.criteriaBuilder();
        Predicate[] predicates = expression.value().stream()
                .map(item -> buildExpression(item, context))
                .toArray(Predicate[]::new);

        if (expression.operator() == CompoundOperator.AND) {
            return criteriaBuilder.and(predicates);
        }
        if (expression.operator() == CompoundOperator.OR) {
            return criteriaBuilder.or(predicates);
        }
        return criteriaBuilder.not(criteriaBuilder.and(predicates));
    }

    private Predicate buildField(FieldExpression expression, JpaCriteriaContext<?> context) {
        CriteriaBuilder criteriaBuilder = context.criteriaBuilder();
        Path<?> path = pathResolver.resolve(context.root(), expression.field());
        FieldOperator operator = expression.operator();

        return switch (operator) {
            case EQ -> buildEquality(criteriaBuilder, path, expression.value(), false);
            case NE -> buildEquality(criteriaBuilder, path, expression.value(), true);
            case LT -> criteriaBuilder.lessThan(comparable(path), comparableScalar(expression.value()));
            case LTE -> criteriaBuilder.lessThanOrEqualTo(comparable(path), comparableScalar(expression.value()));
            case GT -> criteriaBuilder.greaterThan(comparable(path), comparableScalar(expression.value()));
            case GTE -> criteriaBuilder.greaterThanOrEqualTo(comparable(path), comparableScalar(expression.value()));
            case IN -> buildIn(path, expression.value(), false);
            case NIN -> buildIn(path, expression.value(), true);
            case CONTAINS -> buildLike(criteriaBuilder, path, expression.value(), LikeMode.CONTAINS);
            case STARTS_WITH -> buildLike(criteriaBuilder, path, expression.value(), LikeMode.STARTS_WITH);
            case ENDS_WITH -> buildLike(criteriaBuilder, path, expression.value(), LikeMode.ENDS_WITH);
        };
    }

    private Predicate buildEquality(CriteriaBuilder criteriaBuilder, Path<?> path, UcastValue value, boolean negated) {
        Object scalar = scalarValue(value);
        if (scalar == null) {
            return negated ? criteriaBuilder.isNotNull(path) : criteriaBuilder.isNull(path);
        }
        return negated ? criteriaBuilder.notEqual(path, scalar) : criteriaBuilder.equal(path, scalar);
    }

    private Predicate buildIn(Path<?> path, UcastValue value, boolean negated) {
        if (!(value instanceof UcastArray array)) {
            throw new JpaRenderException("IN/NIN value must be an array");
        }

        Predicate in = path.in(scalarValues(array));
        return negated ? in.not() : in;
    }

    private Predicate buildLike(CriteriaBuilder criteriaBuilder, Path<?> path, UcastValue value, LikeMode mode) {
        Object scalar = scalarValue(value);
        if (scalar == null) {
            throw new JpaRenderException("LIKE value must not be null");
        }

        String escaped = escapeLike(String.valueOf(scalar));
        String pattern = switch (mode) {
            case CONTAINS -> "%" + escaped + "%";
            case STARTS_WITH -> escaped + "%";
            case ENDS_WITH -> "%" + escaped;
        };
        return criteriaBuilder.like(path.as(String.class), pattern, LIKE_ESCAPE);
    }

    private List<Object> scalarValues(UcastArray array) {
        List<Object> values = new ArrayList<>();
        for (UcastValue value : array.values()) {
            values.add(scalarValue(value));
        }
        return values;
    }

    private Object scalarValue(UcastValue value) {
        if (!(value instanceof UcastScalar scalar)) {
            throw new JpaRenderException("Value must be scalar");
        }
        return scalar.value();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Expression<Comparable> comparable(Path<?> path) {
        return (Expression<Comparable>) path;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Comparable comparableScalar(UcastValue value) {
        Object scalar = scalarValue(value);
        if (!(scalar instanceof Comparable<?> comparable)) {
            throw new JpaRenderException("Value must be comparable");
        }
        return comparable;
    }

    private String escapeLike(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == LIKE_ESCAPE || character == '%' || character == '_') {
                builder.append(LIKE_ESCAPE);
            }
            builder.append(character);
        }
        return builder.toString();
    }

    private enum LikeMode {
        CONTAINS,
        STARTS_WITH,
        ENDS_WITH
    }
}
