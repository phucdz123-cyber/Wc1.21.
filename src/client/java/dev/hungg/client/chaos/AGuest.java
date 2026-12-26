/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.Minecraft
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class AGuest
extends ChaosCard {
    private int ticks = -1;
    private boolean here;

    AGuest() {
        super("a_guest");
    }

    @Override
    protected void tick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        if (this.ticks < 0) {
            this.ticks = 2400 + ThreadLocalRandom.current().nextInt(3600);
        }
        if (--this.ticks > 0) {
            return;
        }
        this.here = !this.here;
        MutableComponent name = Component.literal((String)"Herobrine");
        mc.gui.hud.getChat().addClientSystemMessage((Component)Component.translatable((String)(this.here ? "multiplayer.player.joined" : "multiplayer.player.left"), (Object[])new Object[]{name}).withStyle(ChatFormatting.YELLOW));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        this.ticks = this.here ? 200 + random.nextInt(600) : 2400 + random.nextInt(3600);
    }

    @Override
    protected void idle() {
        this.ticks = -1;
        this.here = false;
    }

    public void forceNow() {
        this.ticks = 1;
    }
}

