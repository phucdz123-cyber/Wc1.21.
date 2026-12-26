/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.data;

public final class LangKeys {
    private LangKeys() {
    }

    private static String dotted(String id) {
        return id.replace(':', '.').replace('/', '.');
    }

    public static String modifierName(String id) {
        return "modifier." + LangKeys.dotted(id) + ".name";
    }

    public static String modifierDescription(String id) {
        return "modifier." + LangKeys.dotted(id) + ".desc";
    }

    public static String legendaryName(String id) {
        return "legendary." + LangKeys.dotted(id) + ".name";
    }

    public static String legendaryBuff(String id) {
        return "legendary." + LangKeys.dotted(id) + ".buff";
    }

    public static String legendaryDebuff(String id) {
        return "legendary." + LangKeys.dotted(id) + ".debuff";
    }
}

