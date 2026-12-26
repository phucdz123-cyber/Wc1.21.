/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.effect.MobEffect
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.level.Level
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
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;

public final class MorningSunEffect
extends Effect
implements Hooks.Ticking {
    private final String effect;
    private final int amplifier;
    private final int duration;
    private final int from;
    private final int to;
    private Holder<MobEffect> holder;

    private MorningSunEffect(String key, String effect, int amplifier, int duration, int from, int to) {
        super(key);
        this.effect = effect;
        this.amplifier = amplifier;
        this.duration = duration;
        this.from = from;
        this.to = to;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new MorningSunEffect(key, f.string("effect", "minecraft:regeneration"), f.integer("amplifier", 1, 0, 255), f.integer("duration_ticks", 2400, 20, 1000000), f.integer("from_tick", 0, 0, 23999), f.integer("to_tick", 3000, 1, 24000));
    }

    public static String checkInGame(JsonObject params) {
        return params.has("effect") ? Params.checkMobEffect(params, "effect") : null;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 20L != 0L) {
            return;
        }
        long time = ctx.timeOfDay();
        if (time < (long)this.from || time >= (long)this.to) {
            return;
        }
        if (this.holder == null) {
            this.holder = Params.mobEffect(this.effect);
        }
        for (ServerPlayer player : ctx.players()) {
            ServerLevel level = player.level();
            if (!player.isAlive() || player.isSpectator() || level.dimension() != Level.OVERWORLD || !level.canSeeSky(player.blockPosition()) || level.isRaining() || player.hasEffect(this.holder)) continue;
            player.addEffect(new MobEffectInstance(this.holder, this.duration, this.amplifier));
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.duration / 1200.0));
    }
}

