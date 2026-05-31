package com.nduyhai.core;

public sealed interface UcastExpression permits CompoundExpression, FieldExpression {
    ExpressionType type();
}
