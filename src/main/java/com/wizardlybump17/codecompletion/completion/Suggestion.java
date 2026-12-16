package com.wizardlybump17.codecompletion.completion;

import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class Suggestion {

    private final List<String> choices;
    private final int offset;
    private int index;

    public Suggestion(@NotNull List<String> choices, int offset) {
        this.choices = List.copyOf(choices);
        this.offset = offset;
    }

    @NotNull
    public List<String> getChoices() {
        return choices;
    }

    public int getOffset() {
        return offset;
    }

    public int getIndex() {
        return index;
    }

    @NotNull
    public String getText() {
        return choices.get(index);
    }

    @NotNull
    public String[] getLines() {
        return getText().split("\n", -1);
    }

    public int getLineCount() {
        return getLines().length;
    }

    public boolean hasAlternatives() {
        return choices.size() > 1;
    }

    public void cycle(int delta) {
        index = Math.floorMod(index + delta, choices.size());
    }
}