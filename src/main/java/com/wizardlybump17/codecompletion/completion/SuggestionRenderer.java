package com.wizardlybump17.codecompletion.completion;

import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorCustomElementRenderer;
import com.intellij.openapi.editor.Inlay;
import com.intellij.openapi.editor.colors.EditorFontType;
import com.intellij.openapi.editor.markup.TextAttributes;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

public final class SuggestionRenderer implements EditorCustomElementRenderer {

    private static final float MUTED_RATIO = 0.55f;

    private final Suggestion suggestion;
    private Font baseFont;
    private FontMetrics fontMetrics;

    public SuggestionRenderer(@NotNull Suggestion suggestion) {
        this.suggestion = suggestion;
    }

    @Override
    public int calcWidthInPixels(@NotNull Inlay inlay) {
        String[] lines = suggestion.getLines();
        if (lines.length == 0) {
            return 1;
        }

        FontMetrics metrics = metrics(inlay.getEditor());
        return Math.max(1, metrics.stringWidth(lines[0]));
    }

    @Override
    public void paint(@NotNull Inlay inlay, @NotNull Graphics2D graphics, @NotNull Rectangle2D bounds, @NotNull TextAttributes attributes) {
        String[] lines = suggestion.getLines();
        if (lines.length == 0) {
            return;
        }

        Editor editor = inlay.getEditor();
        FontMetrics metrics = metrics(editor);
        graphics.setFont(metrics.getFont());
        graphics.setColor(mutedColor(editor));

        int lineHeight = editor.getLineHeight();
        int textHeight = metrics.getAscent() + metrics.getDescent();
        int continuationX = -editor.getScrollingModel().getHorizontalScrollOffset();
        int x = (int) bounds.getX();
        int halfLeading = Math.round((lineHeight - textHeight) / 2f);
        int y = (int) bounds.getY() + halfLeading + metrics.getAscent();
        for (int i = 0; i < lines.length; i++) {
            if (!lines[i].isEmpty()) {
                graphics.drawString(lines[i], x, y);
            }
            x = continuationX;
            y += lineHeight;
        }
    }

    @NotNull
    private FontMetrics metrics(@NotNull Editor editor) {
        Font current = editor.getColorsScheme().getFont(EditorFontType.PLAIN);
        if (fontMetrics == null || !current.equals(baseFont)) {
            baseFont = current;
            fontMetrics = editor.getContentComponent().getFontMetrics(current);
        }
        return fontMetrics;
    }

    @NotNull
    private static Color mutedColor(@NotNull Editor editor) {
        Color foreground = editor.getColorsScheme().getDefaultForeground();
        Color background = editor.getColorsScheme().getDefaultBackground();
        if (foreground == null) {
            return Color.GRAY;
        }
        if (background == null) {
            return foreground;
        }
        float inverse = 1 - MUTED_RATIO;
        return new Color(
                Math.round(foreground.getRed() * MUTED_RATIO + background.getRed() * inverse),
                Math.round(foreground.getGreen() * MUTED_RATIO + background.getGreen() * inverse),
                Math.round(foreground.getBlue() * MUTED_RATIO + background.getBlue() * inverse));
    }
}