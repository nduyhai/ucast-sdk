package com.nduyhai.mongodb;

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

class DefaultUcastMongoRendererTest {
    private final UcastMongoRenderer renderer = new DefaultUcastMongoRenderer(
            MongoFieldResolver.fromMap(Map.of("age", "profile.age", "name", "profile.name", "deleted", "deletedAt"))
    );

    @Test
    void rendersCompoundFilter() {
        MongoFilter filter = renderer.render(new CompoundExpression(
                CompoundOperator.AND,
                List.of(
                        new FieldExpression("age", FieldOperator.GTE, new UcastScalar(BigDecimal.valueOf(18))),
                        new FieldExpression("name", FieldOperator.CONTAINS, new UcastScalar("ha.i"))
                )
        ));

        assertEquals(Map.of("$and", List.of(
                Map.of("profile.age", Map.of("$gte", BigDecimal.valueOf(18))),
                Map.of("profile.name", Map.of("$regex", "\\Qha.i\\E"))
        )), filter.document());
    }

    @Test
    void rendersNullEquality() {
        MongoFilter filter = renderer.render(
                new FieldExpression("deleted", FieldOperator.EQ, new UcastScalar(null))
        );

        assertEquals(1, filter.document().size());
        assertEquals(null, filter.document().get("deletedAt"));
    }

    @Test
    void rendersInFilter() {
        MongoFilter filter = renderer.render(new FieldExpression(
                "age",
                FieldOperator.IN,
                new UcastArray(List.of(new UcastScalar(BigDecimal.ONE), new UcastScalar(BigDecimal.TEN)))
        ));

        assertEquals(Map.of("profile.age", Map.of("$in", List.of(BigDecimal.ONE, BigDecimal.TEN))), filter.document());
    }

    @Test
    void rejectsUnknownFields() {
        assertThrows(MongoRenderException.class, () -> renderer.render(
                new FieldExpression("raw", FieldOperator.EQ, new UcastScalar("boom"))
        ));
    }
}
