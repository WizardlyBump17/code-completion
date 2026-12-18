package com.wizardlybump17.codecompletion.completion;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class SuggestionMergerTest {

    @Test
    void testSimple() {
        Assertions.assertEquals(
                "Hello",
                SuggestionMerger.merge("Hello}", "}")
        );

        Assertions.assertEquals(
                "Hello",
                SuggestionMerger.merge("Hello World", " World")
        );
    }

    @Test
    void testEmptyExistingTextIsReturnedVerbatim() {
        Assertions.assertEquals(
                "foo()",
                SuggestionMerger.merge("foo()", "")
        );
    }

    @Test
    void testNonOverlappingSuggestionIsReturnedVerbatim() {
        Assertions.assertEquals(
                "foo()",
                SuggestionMerger.merge("foo()", "bar()")
        );
    }

    @Test
    void testFullyDuplicatedSuggestionMergesAway() {
        Assertions.assertEquals(
                "",
                SuggestionMerger.merge("}", "}")
        );

        Assertions.assertEquals(
                "",
                SuggestionMerger.merge("abc", "abcdef")
        );
    }

    @Test
    void testTrailingDuplicationIsDropped() {
        Assertions.assertEquals(
                "Hello ",
                SuggestionMerger.merge("Hello World", "World")
        );
    }

    @Test
    void testMultiLineTrailingDuplicationIsDropped() {
        Assertions.assertEquals(
                "int x = 1;\n",
                SuggestionMerger.merge("int x = 1;\n}\n", "}\n")
        );
    }

    @Test
    void testMatchingIsCaseSensitive() {
        Assertions.assertEquals(
                "Hello",
                SuggestionMerger.merge("Hello", "hello")
        );
    }

    @Test
    void testMatchingIsWhitespaceSensitive() {
        Assertions.assertEquals(
                "Hello",
                SuggestionMerger.merge("Hello ", " Hello")
        );
    }

    @Test
    void testEmptySuggestionStaysEmpty() {
        Assertions.assertEquals(
                "",
                SuggestionMerger.merge("", "anything")
        );
    }

    @Test
    void testLongestOverlapWins() {
        Assertions.assertEquals(
                "x",
                SuggestionMerger.merge("xyzzy", "yzzy!")
        );
    }
}