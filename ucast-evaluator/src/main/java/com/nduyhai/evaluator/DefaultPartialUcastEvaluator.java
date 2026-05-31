package com.nduyhai.evaluator;

import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.CompoundOperator;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastArray;
import com.nduyhai.core.UcastExpression;
import com.nduyhai.core.UcastScalar;
import com.nduyhai.core.UcastValue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class DefaultPartialUcastEvaluator implements PartialUcastEvaluator {
    @Override
    public PartialEvaluationResult evaluate(UcastExpression expression, UcastFieldResolver fieldResolver) {
        Objects.requireNonNull(expression, "expression");
        Objects.requireNonNull(fieldResolver, "fieldResolver");
        return evaluateExpression(expression, fieldResolver);
    }

    private PartialEvaluationResult evaluateExpression(UcastExpression expression, UcastFieldResolver fieldResolver) {
        if (expression instanceof CompoundExpression compound) {
            return evaluateCompound(compound, fieldResolver);
        }
        if (expression instanceof FieldExpression field) {
            return evaluateField(field, fieldResolver);
        }
        throw new EvaluationException("Unsupported expression: " + expression.getClass().getName());
    }

    private PartialEvaluationResult evaluateCompound(CompoundExpression expression, UcastFieldResolver fieldResolver) {
        if (expression.value().isEmpty()) {
            throw new EvaluationException("compound.value must contain at least one expression");
        }

        return switch (expression.operator()) {
            case AND -> evaluateAnd(expression.value(), fieldResolver);
            case OR -> evaluateOr(expression.value(), fieldResolver);
            case NOT -> evaluateNot(expression.value(), fieldResolver);
        };
    }

    private PartialEvaluationResult evaluateAnd(List<UcastExpression> expressions, UcastFieldResolver fieldResolver) {
        List<UcastExpression> residuals = new ArrayList<>();
        for (UcastExpression expression : expressions) {
            PartialEvaluationResult result = evaluateExpression(expression, fieldResolver);
            if (result.value().isPresent() && !result.value().get()) {
                return PartialEvaluationResult.falseResult();
            }
            result.residual().ifPresent(residuals::add);
        }
        return residuals.isEmpty()
                ? PartialEvaluationResult.trueResult()
                : PartialEvaluationResult.unknown(compound(CompoundOperator.AND, residuals));
    }

    private PartialEvaluationResult evaluateOr(List<UcastExpression> expressions, UcastFieldResolver fieldResolver) {
        List<UcastExpression> residuals = new ArrayList<>();
        for (UcastExpression expression : expressions) {
            PartialEvaluationResult result = evaluateExpression(expression, fieldResolver);
            if (result.value().isPresent() && result.value().get()) {
                return PartialEvaluationResult.trueResult();
            }
            result.residual().ifPresent(residuals::add);
        }
        return residuals.isEmpty()
                ? PartialEvaluationResult.falseResult()
                : PartialEvaluationResult.unknown(compound(CompoundOperator.OR, residuals));
    }

    private PartialEvaluationResult evaluateNot(List<UcastExpression> expressions, UcastFieldResolver fieldResolver) {
        PartialEvaluationResult inner = evaluateAnd(expressions, fieldResolver);
        if (inner.value().isPresent()) {
            return inner.value().get()
                    ? PartialEvaluationResult.falseResult()
                    : PartialEvaluationResult.trueResult();
        }
        return PartialEvaluationResult.unknown(compound(CompoundOperator.NOT, List.of(inner.residual().orElseThrow())));
    }

    private PartialEvaluationResult evaluateField(FieldExpression expression, UcastFieldResolver fieldResolver) {
        FieldValue fieldValue = fieldResolver.resolve(expression.field());
        if (!fieldValue.known()) {
            return PartialEvaluationResult.unknown(expression);
        }
        return evaluateKnownField(expression, fieldValue.value())
                ? PartialEvaluationResult.trueResult()
                : PartialEvaluationResult.falseResult();
    }

    private boolean evaluateKnownField(FieldExpression expression, Object actual) {
        Object expected = scalarOrArray(expression.value());
        FieldOperator operator = expression.operator();
        return switch (operator) {
            case EQ -> valueEquals(actual, expected);
            case NE -> !valueEquals(actual, expected);
            case LT -> compare(actual, expected) < 0;
            case LTE -> compare(actual, expected) <= 0;
            case GT -> compare(actual, expected) > 0;
            case GTE -> compare(actual, expected) >= 0;
            case IN -> containsExpected(expected, actual);
            case NIN -> !containsExpected(expected, actual);
            case CONTAINS -> contains(actual, expected);
            case STARTS_WITH -> actual instanceof String actualString
                    && expected instanceof String expectedString
                    && actualString.startsWith(expectedString);
            case ENDS_WITH -> actual instanceof String actualString
                    && expected instanceof String expectedString
                    && actualString.endsWith(expectedString);
        };
    }

    private Object scalarOrArray(UcastValue value) {
        if (value instanceof UcastScalar scalar) {
            return scalar.value();
        }
        if (value instanceof UcastArray array) {
            List<Object> values = new ArrayList<>();
            for (UcastValue item : array.values()) {
                if (!(item instanceof UcastScalar scalar)) {
                    throw new EvaluationException("Array values must be scalar");
                }
                values.add(scalar.value());
            }
            return values;
        }
        throw new EvaluationException("Unsupported value: " + value.getClass().getName());
    }

    private int compare(Object actual, Object expected) {
        if (actual instanceof Number actualNumber && expected instanceof Number expectedNumber) {
            return toBigDecimal(actualNumber).compareTo(toBigDecimal(expectedNumber));
        }
        if (actual instanceof Comparable<?> comparable && expected != null && actual.getClass().isInstance(expected)) {
            @SuppressWarnings("unchecked")
            Comparable<Object> typedComparable = (Comparable<Object>) comparable;
            return typedComparable.compareTo(expected);
        }
        throw new EvaluationException("Values are not comparable: " + actual + ", " + expected);
    }

    private BigDecimal toBigDecimal(Number value) {
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        return new BigDecimal(value.toString());
    }

    private boolean containsExpected(Object expected, Object actual) {
        if (!(expected instanceof Collection<?> values)) {
            throw new EvaluationException("IN/NIN expected value must be an array");
        }
        return values.stream().anyMatch(value -> valueEquals(actual, value));
    }

    private boolean contains(Object actual, Object expected) {
        if (actual instanceof String actualString) {
            return actualString.contains(String.valueOf(expected));
        }
        if (actual instanceof Collection<?> values) {
            return values.stream().anyMatch(value -> valueEquals(value, expected));
        }
        return false;
    }

    private boolean valueEquals(Object actual, Object expected) {
        if (actual instanceof Number actualNumber && expected instanceof Number expectedNumber) {
            return toBigDecimal(actualNumber).compareTo(toBigDecimal(expectedNumber)) == 0;
        }
        return Objects.equals(actual, expected);
    }

    private UcastExpression compound(CompoundOperator operator, List<UcastExpression> expressions) {
        if (expressions.size() == 1 && operator != CompoundOperator.NOT) {
            return expressions.get(0);
        }
        return new CompoundExpression(operator, expressions);
    }
}
