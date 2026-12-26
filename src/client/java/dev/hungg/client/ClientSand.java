/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.util.Util
 */
package dev.hungg.client;

import dev.hungg.network.SandStatePayload;
import net.minecraft.util.Util;

public final class ClientSand {
    private static boolean active;
    private static int sand;
    private static final int[] COST;
    private static final long[] COOLDOWN_END;
    private static final int[] COOLDOWN_TOTAL_MS;
    private static int charging;
    private static long chargeEnd;
    private static int chargeTotalMs;

    private ClientSand() {
    }

    public static void set(SandStatePayload p) {
        long now = Util.getMillis();
        active = p.active();
        sand = p.sand();
        for (int i = 0; i < 3; ++i) {
            ClientSand.COST[i] = p.costs()[i];
            ClientSand.COOLDOWN_END[i] = now + (long)p.cooldownLeft()[i] * 50L;
            ClientSand.COOLDOWN_TOTAL_MS[i] = p.cooldownTotal()[i] * 50;
        }
        charging = p.charging();
        chargeEnd = now + (long)p.chargeLeft() * 50L;
        chargeTotalMs = p.chargeTotal() * 50;
    }

    public static void reset() {
        active = false;
        sand = 0;
        charging = -1;
    }

    public static boolean active() {
        return active;
    }

    public static int sand() {
        return sand;
    }

    public static int cost(int ability) {
        return COST[ability];
    }

    public static int charging() {
        return charging >= 0 && chargeEnd > Util.getMillis() ? charging : -1;
    }

    public static int chargeSeconds() {
        return ClientSand.seconds(chargeEnd);
    }

    public static float cooldownShare(int ability) {
        if (COOLDOWN_TOTAL_MS[ability] <= 0) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (float)(COOLDOWN_END[ability] - Util.getMillis()) / (float)COOLDOWN_TOTAL_MS[ability]));
    }

    public static int cooldownSeconds(int ability) {
        return ClientSand.seconds(COOLDOWN_END[ability]);
    }

    private static int seconds(long end) {
        return (int)Math.ceil((double)Math.max(0L, end - Util.getMillis()) / 1000.0);
    }

    static {
        COST = new int[3];
        COOLDOWN_END = new long[3];
        COOLDOWN_TOTAL_MS = new int[3];
        charging = -1;
    }
}

