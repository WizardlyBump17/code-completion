package com.wizardlybump17.codecompletion.completion;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class SamplingAdjustmentsTest {

    private static final double EPSILON = 1e-9;

    @Test
    void testFirstRequestKeepsBaseValue() {
        Assertions.assertEquals(0.7, SamplingAdjustments.adjust(0.7, 0.1, 0, 0.0, null), EPSILON);
        Assertions.assertEquals(0.7, SamplingAdjustments.adjust(0.7, 0.1, -1, 0.0, null), EPSILON);
    }

    @Test
    void testStepAccumulatesPerRequest() {
        Assertions.assertEquals(0.8, SamplingAdjustments.adjust(0.7, 0.1, 1, 0.0, null), EPSILON);
        Assertions.assertEquals(0.9, SamplingAdjustments.adjust(0.7, 0.1, 2, 0.0, null), EPSILON);
        Assertions.assertEquals(1.0, SamplingAdjustments.adjust(0.7, 0.1, 3, 0.0, null), EPSILON);
    }

    @Test
    void testNegativeStepDecreases() {
        Assertions.assertEquals(0.6, SamplingAdjustments.adjust(0.7, -0.1, 1, 0.0, null), EPSILON);
    }

    @Test
    void testUnsetParameterStaysUnset() {
        Assertions.assertNull(SamplingAdjustments.adjust(null, 0.1, 3, 0.0, null));
        Assertions.assertNull(SamplingAdjustments.adjustInt(null, 2, 3, 1, null));
    }

    @Test
    void testMissingStepKeepsParameterFixed() {
        Assertions.assertEquals(0.7, SamplingAdjustments.adjust(0.7, null, 3, 0.0, null), EPSILON);
        Assertions.assertEquals(40, SamplingAdjustments.adjustInt(40, null, 3, 1, null));
    }

    @Test
    void testValuesAreClamped() {
        Assertions.assertEquals(0.0, SamplingAdjustments.adjust(0.1, -0.2, 3, 0.0, null), EPSILON);
        Assertions.assertEquals(1.0, SamplingAdjustments.adjust(0.9, 0.2, 3, 0.0, 1.0), EPSILON);
        Assertions.assertEquals(1, SamplingAdjustments.adjustInt(2, -1, 3, 1, null));
    }

    @Test
    void testIntegerParameterAccumulates() {
        Assertions.assertEquals(42, SamplingAdjustments.adjustInt(40, 1, 2, 1, null));
        Assertions.assertEquals(38, SamplingAdjustments.adjustInt(40, -1, 2, 1, null));
    }
}