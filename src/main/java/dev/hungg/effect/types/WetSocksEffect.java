/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.effect.MobEffects
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class WetSocksEffect
extends Effect
implements Hooks.Ticking {
    private final int ticks;
    private final Set<UUID> wet = new HashSet<UUID>();

    private WetSocksEffect(String key, int ticks) {
        super(key);
        this.ticks = ticks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new WetSocksEffect(key, (int)Math.round(Params.sum(key, applications, "seconds", 0.5, 600.0) * 20.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 2L != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive()) {
                this.wet.remove(player.getUUID());
                continue;
            }
            if (player.isInWater()) {
                this.wet.add(player.getUUID());
                continue;
            }
            if (!this.wet.remove(player.getUUID())) continue;
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, this.ticks, 0, true, true));
        }
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.wet.remove(player.getUUID());
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.ticks / 20.0));
    }
}

