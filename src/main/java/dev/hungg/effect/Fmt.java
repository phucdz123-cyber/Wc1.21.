/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.effect;

import java.util.Locale;

public final class Fmt {
    private Fmt() {
    }

    public static String num(double value) {
        double rounded = (double)Math.round(value * 100.0) / 100.0;
        if (rounded == Math.rint(rounded)) {
            return Long.toString((long)rounded);
        }
        return String.format(Locale.ROOT, "%s", rounded);
    }

    public static String percent(double fraction) {
        return Fmt.num(Math.abs(fraction) * 100.0);
    }
}

