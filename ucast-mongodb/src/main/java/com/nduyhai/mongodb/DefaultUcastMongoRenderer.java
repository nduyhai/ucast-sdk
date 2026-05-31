package com.nduyhai.mongodb;

import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.CompoundOperator;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastArray;
import com.nduyhai.core.UcastExpression;
import com.nduyhai.core.UcastScalar;
import com.nduyhai.core.UcastValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public final class DefaultUcastMongoRenderer implements UcastMongoRenderer {
    private final MongoFieldResolver fieldResolver;

    public DefaultUcastMongoRenderer() {
        this(MongoFieldResolver.strictPath());
    }

    public DefaultUcastMongoRenderer(MongoFieldResolver fieldResolver) {
        this.fieldResolver = Objects.requireNonNull(fieldResolver, "fieldResolver");
    }

    @Override
    public MongoFilter render(UcastExpression expression) {
        Objects.requireNonNull(expression, "expression");
        return new MongoFilter(renderExpression(expression));
    }

    private Map<String, Object> renderExpression(UcastExpression expression) {
        if (expression instanceof CompoundExpression compound) {
            return renderCompound(compound);
        }
        if (expression instanceof FieldExpression field) {
            return renderField(field);
        }
        throw new MongoRenderException("Unsupported expression: " + expression.getClass().getName());
    }

    private Map<String, Object> renderCompound(CompoundExpression expression) {
        if (expression.value().isEmpty()) {
            throw new MongoRenderException("compound.value must contain at least one expression");
        }

        List<Map<String, Object>> filters = expression.value().stream()
                .map(this::renderExpression)
                .toList();

        return switch (expression.operator()) {
            case AND -> operator("$and", filters);
            case OR -> operator("$or", filters);
            case NOT -> operator("$nor", filters);
        };
    }

    private Map<String, Object> renderField(FieldExpression expression) {
        String field = fieldResolver.resolve(expression.field());
        FieldOperator operator = expression.operator();

        return switch (operator) {
            case EQ -> field(field, scalarValue(expression.value()));
            case NE -> fieldOperator(field, "$ne", scalarValue(expression.value()));
            case LT -> fieldOperator(field, "$lt", scalarValue(expression.value()));
            case LTE -> fieldOperator(field, "$lte", scalarValue(expression.value()));
            case GT -> fieldOperator(field, "$gt", scalarValue(expression.value()));
            case GTE -> fieldOperator(field, "$gte", scalarValue(expression.value()));
            case IN -> fieldOperator(field, "$in", arrayValues(expression.value()));
            case NIN -> fieldOperator(field, "$nin", arrayValues(expression.value()));
            case CONTAINS -> regex(field, scalarValue(expression.value()), RegexMode.CONTAINS);
            case STARTS_WITH -> regex(field, scalarValue(expression.value()), RegexMode.STARTS_WITH);
            case ENDS_WITH -> regex(field, scalarValue(expression.value()), RegexMode.ENDS_WITH);
        };
    }

    private Map<String, Object> operator(String operator, List<Map<String, Object>> filters) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put(operator, filters);
        return document;
    }

    private Map<String, Object> field(String field, Object value) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put(field, value);
        return document;
    }

    private Map<String, Object> fieldOperator(String field, String operator, Object value) {
        Map<String, Object> condition = new LinkedHashMap<>();
        condition.put(operator, value);
        return field(field, condition);
    }

    private Map<String, Object> regex(String field, Object value, RegexMode mode) {
        if (value == null) {
            throw new MongoRenderException("Regex value must not be null");
        }

        String quoted = Pattern.quote(String.valueOf(value));
        String pattern = switch (mode) {
            case CONTAINS -> quoted;
            case STARTS_WITH -> "^" + quoted;
            case ENDS_WITH -> quoted + "$";
        };
        return fieldOperator(field, "$regex", pattern);
    }

    private Object scalarValue(UcastValue value) {
        if (!(value instanceof UcastScalar scalar)) {
            throw new MongoRenderException("Value must be scalar");
        }
        return scalar.value();
    }

    private List<Object> arrayValues(UcastValue value) {
        if (!(value instanceof UcastArray array)) {
            throw new MongoRenderException("IN/NIN value must be an array");
        }
        List<Object> values = new ArrayList<>();
        for (UcastValue item : array.values()) {
            values.add(scalarValue(item));
        }
        return values;
    }

    private enum RegexMode {
        CONTAINS,
        STARTS_WITH,
        ENDS_WITH
    }
}
