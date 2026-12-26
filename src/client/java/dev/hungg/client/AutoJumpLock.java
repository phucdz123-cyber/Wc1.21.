/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.OptionInstance
 */
package dev.hungg.client;

import dev.hungg.client.ClientRun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

public final class AutoJumpLock {
    private static final String CARD = "wildcards:auto_jump";
    private static Boolean saved;

    private AutoJumpLock() {
    }

    public static void tick(Minecraft mc) {
        if (mc.options == null) {
            return;
        }
        OptionInstance option = mc.options.autoJump();
        if (ClientRun.has(CARD)) {
            if (saved == null) {
                saved = (Boolean)option.get();
            }
            if (!((Boolean)option.get()).booleanValue()) {
                option.set((Object)true);
            }
        } else if (saved != null) {
            option.set((Object)saved);
            saved = null;
        }
    }

    public static boolean holds(Object option) {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.options != null && mc.options.autoJump() == option && ClientRun.has(CARD);
    }
}

