package com.nduyhai.sql;

import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.CompoundOperator;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastArray;
import com.nduyhai.core.UcastScalar;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultUcastSqlRendererTest {
    private final UcastSqlRenderer renderer = new DefaultUcastSqlRenderer(
            SqlFieldResolver.fromMap(Map.of("age", "users.age", "name", "users.name", "deleted", "users.deleted_at"))
    );

    @Test
    void rendersCompoundExpressionWithBindingParameters() {
        SqlPredicate predicate = renderer.render(new CompoundExpression(
                CompoundOperator.AND,
                List.of(
                        new FieldExpression("age", FieldOperator.GTE, new UcastScalar(BigDecimal.valueOf(18))),
                        new FieldExpression("name", FieldOperator.CONTAINS, new UcastScalar("ha_i%"))
                )
        ));

        assertEquals("(users.age >= ?) AND (users.name LIKE ? ESCAPE '\\')", predicate.sql());
        assertEquals(List.of(BigDecimal.valueOf(18), "%ha\\_i\\%%"), predicate.parameters());
    }

    @Test
    void rendersNullEqualityWithoutBindingParameter() {
        SqlPredicate predicate = renderer.render(
                new FieldExpression("deleted", FieldOperator.EQ, new UcastScalar(null))
        );

        assertEquals("users.deleted_at IS NULL", predicate.sql());
        assertEquals(List.of(), predicate.parameters());
    }

    @Test
    void rendersInExpressionWithOnePlaceholderPerValue() {
        SqlPredicate predicate = renderer.render(new FieldExpression(
                "age",
                FieldOperator.IN,
                new UcastArray(List.of(new UcastScalar(BigDecimal.ONE), new UcastScalar(BigDecimal.TEN)))
        ));

        assertEquals("users.age IN (?, ?)", predicate.sql());
        assertEquals(List.of(BigDecimal.ONE, BigDecimal.TEN), predicate.parameters());
    }

    @Test
    void rejectsUnknownFields() {
        assertThrows(SqlRenderException.class, () -> renderer.render(
                new FieldExpression("raw_sql", FieldOperator.EQ, new UcastScalar("boom"))
        ));
    }
}
