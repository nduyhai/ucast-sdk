package com.nduyhai.evaluator;

import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.CompoundOperator;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastScalar;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultPartialUcastEvaluatorTest {
    private final PartialUcastEvaluator evaluator = new DefaultPartialUcastEvaluator();

    @Test
    void resolvesFullyKnownExpression() {
        PartialEvaluationResult result = evaluator.evaluate(
                new FieldExpression("age", FieldOperator.GTE, new UcastScalar(BigDecimal.valueOf(18))),
                UcastFieldResolver.fromMap(Map.of("age", 21))
        );

        assertEquals(true, result.value().orElseThrow());
        assertTrue(result.residual().isEmpty());
    }

    @Test
    void removesTrueAndTermsAndKeepsUnknownResidual() {
        FieldExpression known = new FieldExpression("tenant", FieldOperator.EQ, new UcastScalar("acme"));
        FieldExpression unknown = new FieldExpression("age", FieldOperator.GTE, new UcastScalar(BigDecimal.valueOf(18)));

        PartialEvaluationResult result = evaluator.evaluate(
                new CompoundExpression(CompoundOperator.AND, List.of(known, unknown)),
                UcastFieldResolver.fromMap(Map.of("tenant", "acme"))
        );

        assertTrue(result.value().isEmpty());
        assertEquals(unknown, result.residual().orElseThrow());
    }

    @Test
    void shortCircuitsOrWhenKnownTermIsTrue() {
        PartialEvaluationResult result = evaluator.evaluate(
                new CompoundExpression(CompoundOperator.OR, List.of(
                        new FieldExpression("tenant", FieldOperator.EQ, new UcastScalar("acme")),
                        new FieldExpression("age", FieldOperator.GTE, new UcastScalar(BigDecimal.valueOf(18)))
                )),
                UcastFieldResolver.fromMap(Map.of("tenant", "acme"))
        );

        assertEquals(true, result.value().orElseThrow());
        assertTrue(result.residual().isEmpty());
    }

    @Test
    void negatesResolvedResult() {
        PartialEvaluationResult result = evaluator.evaluate(
                new CompoundExpression(CompoundOperator.NOT, List.of(
                        new FieldExpression("deleted", FieldOperator.EQ, new UcastScalar(true))
                )),
                UcastFieldResolver.fromMap(Map.of("deleted", true))
        );

        assertEquals(false, result.value().orElseThrow());
        assertFalse(result.value().orElseThrow());
    }
}
