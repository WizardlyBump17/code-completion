package com.wizardlybump17.codecompletion.completion;

import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorCustomElementRenderer;
import com.intellij.openapi.editor.Inlay;
import com.intellij.openapi.editor.markup.TextAttributes;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

public final class SuggestionRenderer implements EditorCustomElementRenderer {

    private static final int PADDING = 6;
    private static final float MUTED_RATIO = 0.55f;

    private final Suggestion suggestion;
    private Font baseFont;
    private Font italicFont;
    private FontMetrics fontMetrics;

    public SuggestionRenderer(@NotNull Suggestion suggestion) {
        this.suggestion = suggestion;
    }

    @Override
    public int calcWidthInPixels(@NotNull Inlay inlay) {
        String[] lines = suggestion.getLines();
        if (lines.length == 0) {
            return 0;
        }

        FontMetrics metrics = metrics(inlay.getEditor());
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, metrics.stringWidth(line));
        }
        return width + PADDING * 2;
    }

    @Override
    public void paint(@NotNull Inlay inlay, @NotNull Graphics2D graphics, @NotNull Rectangle2D bounds, @NotNull TextAttributes attributes) {
        String[] lines = suggestion.getLines();
        if (lines.length == 0) {
            return;
        }

        Editor editor = inlay.getEditor();
        FontMetrics metrics = metrics(editor);
        graphics.setFont(font(editor));
        graphics.setColor(mutedColor(editor));

        int x = (int) bounds.getX() + PADDING;
        int y = (int) bounds.getY() + metrics.getAscent();
        for (String line : lines) {
            if (!line.isEmpty()) {
                graphics.drawString(line, x, y);
            }
            y += metrics.getHeight();
        }
    }

    @NotNull
    private FontMetrics metrics(@NotNull Editor editor) {
        Font current = editor.getContentComponent().getFont();
        if (fontMetrics == null || baseFont != current) {
            baseFont = current;
            italicFont = current.deriveFont(current.getStyle() | Font.ITALIC);
            fontMetrics = editor.getContentComponent().getFontMetrics(italicFont);
        }
        return fontMetrics;
    }

    @NotNull
    private Font font(@NotNull Editor editor) {
        metrics(editor);
        return italicFont;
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