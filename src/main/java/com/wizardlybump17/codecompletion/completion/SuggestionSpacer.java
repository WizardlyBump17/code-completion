package com.wizardlybump17.codecompletion.completion;

import com.intellij.openapi.editor.EditorCustomElementRenderer;
import com.intellij.openapi.editor.Inlay;
import org.jetbrains.annotations.NotNull;

/**
 * Empty block inlay that reserves the vertical space taken by the lines of a multi-line suggestion
 * which {@link SuggestionRenderer} paints outside of the line its inline inlay lives on.
 */
public final class SuggestionSpacer implements EditorCustomElementRenderer {

    private final int height;

    public SuggestionSpacer(int height) {
        this.height = height;
    }

    @Override
    public int calcWidthInPixels(@NotNull Inlay inlay) {
        return 0;
    }

    @Override
    public int calcHeightInPixels(@NotNull Inlay inlay) {
        return height;
    }
}