package com.nduyhai.sql;

import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.CompoundOperator;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastArray;
import com.nduyhai.core.UcastExpression;
import com.nduyhai.core.UcastScalar;
import com.nduyhai.core.UcastValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

public final class DefaultUcastSqlRenderer implements UcastSqlRenderer {
    private static final char LIKE_ESCAPE = '\\';

    private final SqlFieldResolver fieldResolver;

    public DefaultUcastSqlRenderer() {
        this(SqlFieldResolver.strictIdentifier());
    }

    public DefaultUcastSqlRenderer(SqlFieldResolver fieldResolver) {
        this.fieldResolver = Objects.requireNonNull(fieldResolver, "fieldResolver");
    }

    @Override
    public SqlPredicate render(UcastExpression expression) {
        Objects.requireNonNull(expression, "expression");
        Rendered rendered = renderExpression(expression);
        return new SqlPredicate(rendered.sql(), rendered.parameters());
    }

    private Rendered renderExpression(UcastExpression expression) {
        if (expression instanceof CompoundExpression compound) {
            return renderCompound(compound);
        }
        if (expression instanceof FieldExpression field) {
            return renderField(field);
        }
        throw new SqlRenderException("Unsupported expression: " + expression.getClass().getName());
    }

    private Rendered renderCompound(CompoundExpression expression) {
        if (expression.value().isEmpty()) {
            throw new SqlRenderException("compound.value must contain at least one expression");
        }

        if (expression.operator() == CompoundOperator.NOT) {
            Rendered inner = renderJoined(expression.value(), " AND ");
            return new Rendered("NOT (" + inner.sql() + ")", inner.parameters());
        }

        String separator = expression.operator() == CompoundOperator.AND ? " AND " : " OR ";
        return renderJoined(expression.value(), separator);
    }

    private Rendered renderJoined(List<UcastExpression> expressions, String separator) {
        List<Object> parameters = new ArrayList<>();
        StringJoiner joiner = new StringJoiner(separator);
        for (UcastExpression expression : expressions) {
            Rendered rendered = renderExpression(expression);
            joiner.add("(" + rendered.sql() + ")");
            parameters.addAll(rendered.parameters());
        }
        return new Rendered(joiner.toString(), parameters);
    }

    private Rendered renderField(FieldExpression expression) {
        String field = fieldResolver.resolve(expression.field());
        FieldOperator operator = expression.operator();

        return switch (operator) {
            case EQ -> renderEquality(field, expression.value(), false);
            case NE -> renderEquality(field, expression.value(), true);
            case LT -> renderBinary(field, "<", expression.value());
            case LTE -> renderBinary(field, "<=", expression.value());
            case GT -> renderBinary(field, ">", expression.value());
            case GTE -> renderBinary(field, ">=", expression.value());
            case IN -> renderIn(field, expression.value(), false);
            case NIN -> renderIn(field, expression.value(), true);
            case CONTAINS -> renderLike(field, expression.value(), LikeMode.CONTAINS);
            case STARTS_WITH -> renderLike(field, expression.value(), LikeMode.STARTS_WITH);
            case ENDS_WITH -> renderLike(field, expression.value(), LikeMode.ENDS_WITH);
        };
    }

    private Rendered renderEquality(String field, UcastValue value, boolean negated) {
        Object scalar = scalarValue(value);
        if (scalar == null) {
            return new Rendered(field + (negated ? " IS NOT NULL" : " IS NULL"), List.of());
        }
        return new Rendered(field + (negated ? " <> ?" : " = ?"), List.of(scalar));
    }

    private Rendered renderBinary(String field, String operator, UcastValue value) {
        return new Rendered(field + " " + operator + " ?", List.of(scalarValue(value)));
    }

    private Rendered renderIn(String field, UcastValue value, boolean negated) {
        if (!(value instanceof UcastArray array)) {
            throw new SqlRenderException("IN/NIN value must be an array");
        }
        if (array.values().isEmpty()) {
            return new Rendered(negated ? "1 = 1" : "1 = 0", List.of());
        }

        List<Object> parameters = new ArrayList<>();
        StringJoiner placeholders = new StringJoiner(", ");
        for (UcastValue item : array.values()) {
            parameters.add(scalarValue(item));
            placeholders.add("?");
        }

        String operator = negated ? " NOT IN " : " IN ";
        return new Rendered(field + operator + "(" + placeholders + ")", parameters);
    }

    private Rendered renderLike(String field, UcastValue value, LikeMode mode) {
        Object scalar = scalarValue(value);
        if (scalar == null) {
            throw new SqlRenderException("LIKE value must not be null");
        }

        String escaped = escapeLike(String.valueOf(scalar));
        String pattern = switch (mode) {
            case CONTAINS -> "%" + escaped + "%";
            case STARTS_WITH -> escaped + "%";
            case ENDS_WITH -> "%" + escaped;
        };
        return new Rendered(field + " LIKE ? ESCAPE '" + LIKE_ESCAPE + "'", List.of(pattern));
    }

    private Object scalarValue(UcastValue value) {
        if (!(value instanceof UcastScalar scalar)) {
            throw new SqlRenderException("Value must be scalar");
        }
        return scalar.value();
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

    private record Rendered(String sql, List<Object> parameters) {
        private Rendered {
            parameters = List.copyOf(parameters);
        }
    }
}
