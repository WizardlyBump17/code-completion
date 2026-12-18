package com.wizardlybump17.codecompletion.completion;

import org.jetbrains.annotations.Nullable;

/**
 * Shifts the configured sampling parameters for every completion request issued after the first one,
 * so follow-up requests sample from a different distribution instead of repeating the initial one.
 */
public final class SamplingAdjustments {

    private SamplingAdjustments() {
    }

    /**
     * Adds {@code step * attempt} to {@code base}.
     *
     * @param base    the configured value, or {@code null} when the parameter is left out of the request
     * @param step    the amount added per request, or {@code null} when the parameter stays fixed
     * @param attempt zero-based index of the request being built; the first request keeps the base value
     * @param minimum lowest value the parameter may take, or {@code null} when unbounded
     * @param maximum highest value the parameter may take, or {@code null} when unbounded
     */
    public static @Nullable Double adjust(@Nullable Double base,
                                          @Nullable Double step,
                                          int attempt,
                                          @Nullable Double minimum,
                                          @Nullable Double maximum) {
        if (base == null || step == null || attempt <= 0) {
            return base;
        }
        return clamp(base + step * attempt, minimum, maximum);
    }

    /**
     * Integer counterpart of {@link #adjust}; the shifted value is rounded to the nearest whole number.
     */
    public static @Nullable Integer adjustInt(@Nullable Integer base,
                                              @Nullable Integer step,
                                              int attempt,
                                              @Nullable Integer minimum,
                                              @Nullable Integer maximum) {
        if (base == null || step == null || attempt <= 0) {
            return base;
        }
        double shifted = base + (double) step * attempt;
        if (minimum != null) {
            shifted = Math.max(minimum, shifted);
        }
        if (maximum != null) {
            shifted = Math.min(maximum, shifted);
        }
        return (int) Math.round(shifted);
    }

    private static Double clamp(double value, @Nullable Double minimum, @Nullable Double maximum) {
        if (minimum != null) {
            value = Math.max(minimum, value);
        }
        if (maximum != null) {
            value = Math.min(maximum, value);
        }
        return value;
    }
}