/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageTypes
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.Stagger;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class StunChanceEffect
extends Effect
implements Hooks.Combat,
Hooks.Ticking {
    private final double chance;
    private final int stunTicks;

    private StunChanceEffect(String key, double chance, int stunTicks) {
        super(key);
        this.chance = chance;
        this.stunTicks = stunTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new StunChanceEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.08, 0.0, 1.0)), (int)Math.round(f.number("stun_seconds", 2.0, 0.1, 30.0) * 20.0));
    }

    @Override
    public void onDamageDealt(EffectContext ctx, ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
        Mob mob;
        if (victim == attacker || !victim.isAlive() || source.getDirectEntity() != attacker) {
            return;
        }
        if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MACE_SMASH)) {
            return;
        }
        if (victim instanceof Mob && Stagger.isStaggered(mob = (Mob)victim)) {
            return;
        }
        if (attacker.getRandom().nextDouble() >= this.chance) {
            return;
        }
        if (!Stagger.apply(victim, this.stunTicks, ctx.gameTime())) {
            return;
        }
        attacker.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 1.7f);
    }

    @Override
    public void tick(EffectContext ctx) {
        Stagger.tick(ctx.gameTime());
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance), Fmt.num((double)this.stunTicks / 20.0));
    }
}

