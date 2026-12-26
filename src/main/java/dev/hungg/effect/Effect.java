/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerPlayer
 */
package dev.hungg.effect;

import dev.hungg.effect.EffectContext;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

public abstract class Effect {
    private final String key;

    protected Effect(String key) {
        this.key = key;
    }

    public final String key() {
        return this.key;
    }

    public List<Effect> parts() {
        return List.of(this);
    }

    public List<String> describeArgs() {
        return List.of();
    }

    public void apply(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            this.applyToPlayer(ctx, player);
        }
    }

    public void remove(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            this.removeFromPlayer(ctx, player);
        }
    }

    public void applyToPlayer(EffectContext ctx, ServerPlayer player) {
    }

    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
    }
}

