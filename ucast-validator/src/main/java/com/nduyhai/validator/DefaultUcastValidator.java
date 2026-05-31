package com.nduyhai.validator;

import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastArray;
import com.nduyhai.core.UcastExpression;
import com.nduyhai.core.UcastScalar;
import com.nduyhai.core.UcastValue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class DefaultUcastValidator implements UcastValidator {
    @Override
    public ValidationResult validate(UcastExpression expression) {
        List<ValidationViolation> violations = new ArrayList<>();
        validateExpression(expression, "$", violations);
        return new ValidationResult(violations);
    }

    private void validateExpression(UcastExpression expression, String path, List<ValidationViolation> violations) {
        if (expression instanceof CompoundExpression compound) {
            validateCompound(compound, path, violations);
            return;
        }
        if (expression instanceof FieldExpression field) {
            validateField(field, path, violations);
            return;
        }
        violations.add(new ValidationViolation(path, "Unsupported expression"));
    }

    private void validateCompound(CompoundExpression expression, String path, List<ValidationViolation> violations) {
        if (expression.value().isEmpty()) {
            violations.add(new ValidationViolation(path + ".value", "compound.value must contain at least one expression"));
        }
        for (int i = 0; i < expression.value().size(); i++) {
            validateExpression(expression.value().get(i), path + ".value[" + i + "]", violations);
        }
    }

    private void validateField(FieldExpression expression, String path, List<ValidationViolation> violations) {
        if (expression.field().isBlank()) {
            violations.add(new ValidationViolation(path + ".field", "field must not be blank"));
        }
        FieldOperator operator = expression.operator();
        UcastValue value = expression.value();
        switch (operator) {
            case EQ, NE -> requireScalar(value, true, path + ".value", violations);
            case LT, LTE, GT, GTE -> requireNumber(value, path + ".value", violations);
            case IN, NIN -> requireArray(value, path + ".value", violations);
            case CONTAINS -> requireScalar(value, false, path + ".value", violations);
            case STARTS_WITH, ENDS_WITH -> requireString(value, path + ".value", violations);
        }
    }

    private void requireScalar(UcastValue value, boolean allowNull, String path, List<ValidationViolation> violations) {
        if (!(value instanceof UcastScalar scalar)) {
            violations.add(new ValidationViolation(path, "value must be scalar"));
            return;
        }
        if (!allowNull && scalar.value() == null) {
            violations.add(new ValidationViolation(path, "value must not be null"));
        }
    }

    private void requireNumber(UcastValue value, String path, List<ValidationViolation> violations) {
        if (!(value instanceof UcastScalar scalar) || !(scalar.value() instanceof BigDecimal)) {
            violations.add(new ValidationViolation(path, "value must be a number"));
        }
    }

    private void requireArray(UcastValue value, String path, List<ValidationViolation> violations) {
        if (!(value instanceof UcastArray)) {
            violations.add(new ValidationViolation(path, "value must be an array"));
        }
    }

    private void requireString(UcastValue value, String path, List<ValidationViolation> violations) {
        if (!(value instanceof UcastScalar scalar) || !(scalar.value() instanceof String)) {
            violations.add(new ValidationViolation(path, "value must be a string"));
        }
    }
}
