/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.achievement.Achievements;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import dev.hungg.effect.types.StillDamageEffect;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class HellspawnWaterEffect
extends Effect
implements Hooks.Ticking,
Hooks.WaterBottle {
    private final double amount;
    private final int intervalTicks;
    private final double bottle;

    private HellspawnWaterEffect(String key, double amount, int intervalTicks, double bottle) {
        super(key);
        this.amount = amount;
        this.intervalTicks = intervalTicks;
        this.bottle = bottle;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        int ticks = Math.max(1, (int)Math.round(f.number("seconds", 0.5, 0.05, 60.0) * 20.0));
        return new HellspawnWaterEffect(key, f.number("amount", 2.0, 0.0, 100.0), ticks, f.number("bottle", 6.0, 0.0, 100.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % (long)this.intervalTicks != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (!HellspawnWaterEffect.canHurt(player) || !player.isInWaterOrRain()) continue;
            HellspawnWaterEffect.hurt(player, this.amount);
        }
    }

    @Override
    public void onWaterBottle(EffectContext ctx, ServerPlayer player) {
        if (!HellspawnWaterEffect.canHurt(player)) {
            return;
        }
        HellspawnWaterEffect.hurt(player, this.bottle);
        Achievements.award(player, "stay_hydrated");
    }

    private static boolean canHurt(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private static void hurt(ServerPlayer player, double hp) {
        if (hp <= 0.0) {
            return;
        }
        ServerLevel level = player.level();
        player.hurtServer(level, StillDamageEffect.trueDamage(level), (float)hp);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.amount), Fmt.num((double)this.intervalTicks / 20.0));
    }
}

