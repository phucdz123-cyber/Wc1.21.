/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerPlayer
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class HealthQualityEffect
extends Effect
implements Hooks.Ticking {
    private static final double[] LIMITS = new double[]{0.9, 0.8, 0.6, 0.4, 0.2, 0.1};
    private final Map<UUID, Integer> shown = new HashMap<UUID, Integer>();

    private HealthQualityEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new HealthQualityEffect(key);
    }

    public static int levelFor(double healthShare) {
        int level = 0;
        for (double limit : LIMITS) {
            if (!(healthShare < limit)) continue;
            ++level;
        }
        return level;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 5L != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            double share = player.getMaxHealth() <= 0.0f ? 1.0 : (double)(player.getHealth() / player.getMaxHealth());
            int level = HealthQualityEffect.levelFor(share);
            Integer before = this.shown.put(player.getUUID(), level);
            if (before != null && before == level) continue;
            player.clearPostEffects();
            if (level <= 0) continue;
            player.addPostEffect(Identifier.fromNamespaceAndPath((String)"wildcards", (String)("low_quality_" + level)));
        }
    }

    @Override
    public void applyToPlayer(EffectContext ctx, ServerPlayer player) {
        this.shown.remove(player.getUUID());
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        if (this.shown.remove(player.getUUID()) != null) {
            player.clearPostEffects();
        }
    }
}

