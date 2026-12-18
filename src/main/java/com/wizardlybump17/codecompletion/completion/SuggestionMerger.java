package com.wizardlybump17.codecompletion.completion;

import org.jetbrains.annotations.NotNull;

final class SuggestionMerger {

    private SuggestionMerger() {
    }

    /**
     * Merges a suggested completion into the text already present at the caret, so
     * accepting the suggestion behaves like a patch instead of a blind insert. The
     * longest trailing portion of the suggestion that duplicates the leading portion
     * of the existing text is dropped, which prevents duplicated closers such as
     * {@code }} when the model echoes back a brace that is already in the document.
     */
    @NotNull
    public static String merge(@NotNull String suggestion, @NotNull String existing) {
        if (existing.isEmpty()) {
            return suggestion;
        }

        int max = Math.min(suggestion.length(), existing.length());
        int overlap = 0;
        for (int k = max; k >= 1; k--) {
            if (suggestion.regionMatches(suggestion.length() - k, existing, 0, k)) {
                overlap = k;
                break;
            }
        }

        return overlap == 0 ? suggestion : suggestion.substring(0, suggestion.length() - overlap);
    }
}