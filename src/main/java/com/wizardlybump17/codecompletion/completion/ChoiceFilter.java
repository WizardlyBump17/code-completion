package com.wizardlybump17.codecompletion.completion;

import org.jetbrains.annotations.NotNull;

import java.util.List;

final class ChoiceFilter {

    private ChoiceFilter() {
    }

    /**
     * Adds the choices worth showing to {@code collected}. A choice that duplicates one already
     * collected, or one that merges away against the text already present at the caret, contributes
     * nothing and is dropped, so the slot it would have taken can be refilled by another request.
     *
     * @return the number of choices added
     */
    public static int addNew(@NotNull List<String> collected, @NotNull List<String> batch, @NotNull String existing) {
        int added = 0;
        for (String candidate : batch) {
            if (collected.contains(candidate) || SuggestionMerger.merge(candidate, existing).isEmpty()) {
                continue;
            }
            collected.add(candidate);
            added++;
        }
        return added;
    }
}