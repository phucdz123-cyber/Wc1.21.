/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.effect.MobEffect
 *  net.minecraft.world.effect.MobEffectInstance
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public final class LowHealthEffect
extends Effect
implements Hooks.Ticking {
    private final double healthBelow;
    private final String effect;
    private final int amplifier;
    private final int duration;
    private final int cooldown;
    private final Map<UUID, Long> readyAt = new HashMap<UUID, Long>();
    private Holder<MobEffect> holder;

    private LowHealthEffect(String key, double healthBelow, String effect, int amplifier, int duration, int cooldown) {
        super(key);
        this.healthBelow = healthBelow;
        this.effect = effect;
        this.amplifier = amplifier;
        this.duration = duration;
        this.cooldown = cooldown;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new LowHealthEffect(key, f.number("health_below", 6.0, 0.5, 1000.0), f.string("effect", "minecraft:regeneration"), f.integer("amplifier", 1, 0, 255), f.integer("duration_ticks", 160, 1, 1000000), f.integer("cooldown_ticks", 1800, 0, 10000000));
    }

    public static String checkInGame(JsonObject params) {
        return params.has("effect") ? Params.checkMobEffect(params, "effect") : null;
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator() || (double)player.getHealth() >= this.healthBelow || now < this.readyAt.getOrDefault(player.getUUID(), 0L)) continue;
            if (this.holder == null) {
                this.holder = Params.mobEffect(this.effect);
            }
            player.addEffect(new MobEffectInstance(this.holder, this.duration, this.amplifier));
            this.readyAt.put(player.getUUID(), now + (long)this.cooldown);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.healthBelow), Fmt.num((double)this.duration / 20.0), Fmt.num((double)this.cooldown / 20.0));
    }
}

