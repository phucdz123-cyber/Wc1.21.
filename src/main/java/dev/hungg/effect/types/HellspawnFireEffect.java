/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.tags.BlockTags
 *  net.minecraft.tags.DamageTypeTags
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.LivingEntity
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public final class HellspawnFireEffect
extends Effect
implements Hooks.Damage,
Hooks.HitFilter,
Hooks.Ticking {
    private final double heal;

    private HellspawnFireEffect(String key, double heal) {
        super(key);
        this.heal = heal;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new HellspawnFireEffect(key, f.number("heal", 1.0, 0.0, 100.0));
    }

    @Override
    public boolean ignoresHit(EffectContext ctx, LivingEntity victim, DamageSource source) {
        return victim instanceof ServerPlayer && source.is(DamageTypeTags.IS_FIRE);
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        return this.ignoresHit(ctx, victim, source) ? 0.0f : amount;
    }

    @Override
    public void tick(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            boolean inSource;
            if (!player.isAlive() || player.isSpectator()) continue;
            boolean bl = inSource = player.isInLava() || player.level().getBlockState(player.blockPosition()).is(BlockTags.FIRE);
            if (!inSource && !player.isOnFire()) continue;
            if (!inSource && player.getRemainingFireTicks() > 20) {
                player.setRemainingFireTicks(20);
            }
            if (ctx.gameTime() % 20L != 0L || !(player.getHealth() < player.getMaxHealth())) continue;
            player.heal((float)this.heal);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.heal));
    }
}

