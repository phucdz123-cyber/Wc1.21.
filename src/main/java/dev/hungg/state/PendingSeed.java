/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.state;

import java.util.function.Supplier;

public final class PendingSeed {
    private static volatile String text = "";
    private static volatile Supplier<String> folder = () -> "";

    private PendingSeed() {
    }

    public static void set(String seedText, Supplier<String> targetFolder) {
        text = seedText == null ? "" : seedText.trim();
        folder = targetFolder;
    }

    public static String text() {
        return text;
    }

    public static void clear() {
        text = "";
        folder = () -> "";
    }

    public static Long takeFor(String worldFolder) {
        String t = text;
        if (t.isEmpty() || !folder.get().equals(worldFolder)) {
            return null;
        }
        PendingSeed.clear();
        return PendingSeed.parse(t);
    }

    public static long parse(String seedText) {
        try {
            return Long.parseLong(seedText.trim());
        }
        catch (NumberFormatException e) {
            return seedText.trim().hashCode();
        }
    }
}

