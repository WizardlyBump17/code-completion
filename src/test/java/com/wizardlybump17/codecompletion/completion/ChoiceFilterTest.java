package com.wizardlybump17.codecompletion.completion;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

class ChoiceFilterTest {

    @Test
    void testEveryChoiceIsKeptWhenNothingExistsYet() {
        List<String> collected = new ArrayList<>();
        Assertions.assertEquals(2, ChoiceFilter.addNew(collected, List.of("foo()", "bar()"), ""));
        Assertions.assertEquals(List.of("foo()", "bar()"), collected);
    }

    @Test
    void testChoiceAlreadyCollectedIsDropped() {
        List<String> collected = new ArrayList<>(List.of("foo()"));
        Assertions.assertEquals(1, ChoiceFilter.addNew(collected, List.of("foo()", "bar()"), ""));
        Assertions.assertEquals(List.of("foo()", "bar()"), collected);
    }

    @Test
    void testDuplicateWithinTheSameBatchIsDropped() {
        List<String> collected = new ArrayList<>();
        Assertions.assertEquals(1, ChoiceFilter.addNew(collected, List.of("foo()", "foo()"), ""));
        Assertions.assertEquals(List.of("foo()"), collected);
    }

    @Test
    void testChoiceThatMergesAwayIsDropped() {
        List<String> collected = new ArrayList<>();
        Assertions.assertEquals(1, ChoiceFilter.addNew(collected, List.of("}", "bar()"), "}"));
        Assertions.assertEquals(List.of("bar()"), collected);
    }

    @Test
    void testOrderIsPreserved() {
        List<String> collected = new ArrayList<>();
        ChoiceFilter.addNew(collected, List.of("c", "a", "b", "a"), "");
        Assertions.assertEquals(List.of("c", "a", "b"), collected);
    }

    @Test
    void testEmptyBatchAddsNothing() {
        List<String> collected = new ArrayList<>(List.of("foo()"));
        Assertions.assertEquals(0, ChoiceFilter.addNew(collected, List.of(), ""));
        Assertions.assertEquals(List.of("foo()"), collected);
    }
}