/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.Mth
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageTypes
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.HumanoidArm
 *  net.minecraft.world.entity.LightningBolt
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.TamableAnimal
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation
 *  net.minecraft.world.entity.ai.attributes.Attributes
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.ClipContext
 *  net.minecraft.world.level.ClipContext$Block
 *  net.minecraft.world.level.ClipContext$Fluid
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.HitResult$Type
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.Wildcards;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SpearChargeEffect
extends Effect
implements Hooks.Ticking,
Hooks.ReleaseUse {
    private static final Tier[] TIERS = new Tier[]{new Tier(20, 1.5, 1.0, 6.0, 0.5f), new Tier(60, 3.0, 1.5, 10.0, 0.9f), new Tier(120, 6.0, 2.0, 18.0, 1.4f), new Tier(200, 10.0, 3.0, 30.0, 2.0f)};
    private final int durabilityCost;
    private final int cooldownTicks;

    private SpearChargeEffect(String key, int durabilityCost, int cooldownTicks) {
        super(key);
        this.durabilityCost = durabilityCost;
        this.cooldownTicks = cooldownTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new SpearChargeEffect(key, f.integer("durability_cost", 150, 0, 100000), f.integer("cooldown_seconds", 15, 0, 3600) * 20);
    }

    private static int tierOf(int ticksHeld) {
        int tier = -1;
        for (int i = 0; i < TIERS.length; ++i) {
            if (ticksHeld < SpearChargeEffect.TIERS[i].ticks) continue;
            tier = i;
        }
        return tier;
    }

    @Override
    public void tick(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            int held;
            int tier;
            if (!player.isUsingItem() || !player.getUseItem().has(DataComponents.KINETIC_WEAPON) || (tier = SpearChargeEffect.tierOf(held = player.getTicksUsingItem())) < 0) continue;
            ServerLevel level = player.level();
            if (held == SpearChargeEffect.TIERS[tier].ticks) {
                SpearChargeEffect.milestone(level, player, tier);
            }
            SpearChargeEffect.chargeParticles(level, player, tier, held);
        }
    }

    private static void milestone(ServerLevel level, ServerPlayer player, int tier) {
        level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.2f, SpearChargeEffect.TIERS[tier].pitch);
        Vec3 hand = SpearChargeEffect.handPosition(player);
        level.sendParticles((ParticleOptions)ParticleTypes.FIREWORK, hand.x, hand.y, hand.z, 10 + tier * 8, 0.25, 0.25, 0.25, 0.08);
        if (tier >= 1) {
            SpearChargeEffect.outwardRing(level, player.position().add(0.0, 0.15, 0.0), new Vec3(0.0, 1.0, 0.0), 6 + tier * 6, 0.18 + (double)tier * 0.04);
        }
        if (tier == 3) {
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 2.0f);
            level.sendParticles((ParticleOptions)ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 30, 0.4, 0.4, 0.4, 0.2);
        }
    }

    private static void chargeParticles(ServerLevel level, ServerPlayer player, int tier, int held) {
        if (held % 3 != 0) {
            return;
        }
        Vec3 hand = SpearChargeEffect.handPosition(player);
        level.sendParticles((ParticleOptions)ParticleTypes.FIREWORK, hand.x, hand.y, hand.z, 2 + tier * 2, 0.2, 0.2, 0.2, 0.02);
        if (tier >= 1 && held % 9 == 0) {
            SpearChargeEffect.outwardRing(level, player.position().add(0.0, 0.15, 0.0), new Vec3(0.0, 1.0, 0.0), 6 + tier * 3, 0.1 + (double)tier * 0.03);
        }
        if (tier >= 2) {
            level.sendParticles((ParticleOptions)ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 1 + tier, 0.25, 0.25, 0.25, 0.1);
        }
        if (tier == 3) {
            level.sendParticles((ParticleOptions)ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 3, 0.3, 0.3, 0.3, 0.03);
        }
    }

    private static Vec3 handPosition(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
        boolean rightHand = player.getUsedItemHand() == InteractionHand.MAIN_HAND == (player.getMainArm() == HumanoidArm.RIGHT);
        return player.getEyePosition().add(look.scale(0.9)).add(right.scale(rightHand ? 0.35 : -0.35)).add(0.0, -0.3, 0.0);
    }

    private static void outwardRing(ServerLevel level, Vec3 center, Vec3 axis, int points, double speed) {
        Vec3 u = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 v = axis.cross(u).normalize();
        for (int i = 0; i < points; ++i) {
            double angle = (double)i * Math.PI * 2.0 / (double)points;
            Vec3 dir = u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
            level.sendParticles((ParticleOptions)ParticleTypes.END_ROD, center.x, center.y, center.z, 0, dir.x, dir.y, dir.z, speed);
        }
    }

    @Override
    public void onReleaseUse(EffectContext ctx, ServerPlayer player, ItemStack stack, int ticksHeld) {
        if (!stack.has(DataComponents.KINETIC_WEAPON)) {
            return;
        }
        int tier = SpearChargeEffect.tierOf(ticksHeld);
        if (tier < 0) {
            return;
        }
        this.cast(player, stack, tier);
    }

    private void cast(ServerPlayer player, ItemStack stack, int tierIndex) {
        double length;
        Vec3 end;
        Tier tier = TIERS[tierIndex];
        ServerLevel level = player.level();
        InteractionHand hand = player.getUsedItemHand();
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(0.6));
        BlockHitResult wall = level.clip(new ClipContext(start, end = start.add(look.scale(length = tier.length)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)player));
        if (wall.getType() != HitResult.Type.MISS) {
            end = wall.getLocation();
            length = start.distanceTo(end);
        }
        float damage = (float)((SpearChargeEffect.baseDamage(player, stack) + 1.0) * tier.damage);
        DamageSource source = level.damageSources().source(DamageTypes.SPEAR, (Entity)player);
        int hits = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(tier.radius))) {
            TamableAnimal pet;
            if (target == player || target == player.getVehicle() || !target.isAlive() || target.isSpectator() || target instanceof TamableAnimal && (pet = (TamableAnimal)target).isTame()) continue;
            double along = Mth.clamp((double)target.getBoundingBox().getCenter().subtract(start).dot(look), (double)0.0, (double)length);
            Vec3 nearest = start.add(look.scale(along));
            if (target.getBoundingBox().distanceToSqr(nearest) > tier.radius * tier.radius || !target.hurtServer(level, source, damage)) continue;
            ++hits;
            Vec3 push = look.scale(0.4 + 0.25 * (double)tierIndex);
            target.push(push.x, 0.25, push.z);
        }
        Wildcards.LOGGER.info("Longinus: {} released tier {} ({} damage each, length {}) and hit {} targets", new Object[]{player.getName().getString(), tierIndex + 1, Float.valueOf(damage), Math.round(length), hits});
        SpearChargeEffect.castEffects(level, player, start, end, look, length, tier, tierIndex);
        if (tierIndex == TIERS.length - 1) {
            if (this.cooldownTicks > 0) {
                player.getCooldowns().addCooldown(stack, this.cooldownTicks);
            }
            if (this.durabilityCost > 0) {
                stack.hurtAndBreak(this.durabilityCost, (LivingEntity)player, hand);
            }
        }
    }

    private static double baseDamage(ServerPlayer player, ItemStack stack) {
        double[] damage = new double[]{player.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue()};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                damage[0] = damage[0] + modifier.amount();
            }
        });
        return damage[0];
    }

    private static void castEffects(ServerLevel level, ServerPlayer player, Vec3 start, Vec3 end, Vec3 look, double length, Tier tier, int tierIndex) {
        BlockPos pos = player.blockPosition();
        level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f + (float)tierIndex, 1.1f - (float)tierIndex * 0.15f);
        level.playSound(null, pos, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.3f - (float)tierIndex * 0.2f);
        if (tierIndex >= 1) {
            level.playSound(null, pos, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0f + (float)tierIndex * 0.5f, 1.2f - (float)tierIndex * 0.15f);
        }
        if (tierIndex >= 2) {
            level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 2.0f, 0.9f);
        }
        double spread = tier.radius * 0.4;
        int boomEvery = tierIndex == 3 ? 3 : 5;
        int step = 0;
        while ((double)step <= length) {
            Vec3 p = start.add(look.scale((double)step));
            level.sendParticles((ParticleOptions)ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 3 + tierIndex * 2, spread, spread, spread, 0.08);
            level.sendParticles((ParticleOptions)ParticleTypes.END_ROD, p.x, p.y, p.z, 2 + tierIndex, spread, spread, spread, 0.03);
            if (tierIndex >= 1) {
                level.sendParticles((ParticleOptions)ParticleTypes.FIREWORK, p.x, p.y, p.z, 2, spread, spread, spread, 0.04);
            }
            if (tierIndex >= 2 && step % boomEvery == 0) {
                level.sendParticles((ParticleOptions)ParticleTypes.GUST, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (step % 4 == 0) {
                SpearChargeEffect.outwardRing(level, p, look, (int)Math.round(tier.radius * 8.0), tier.radius / 9.0);
            }
            ++step;
        }
        if (tierIndex >= 1) {
            level.sendParticles((ParticleOptions)ParticleTypes.EXPLOSION, end.x, end.y, end.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (tierIndex == 3) {
            level.sendParticles((ParticleOptions)ParticleTypes.EXPLOSION_EMITTER, end.x, end.y, end.z, 1, 0.0, 0.0, 0.0, 0.0);
            SpearChargeEffect.visualLightning(level, end);
            SpearChargeEffect.visualLightning(level, start.add(look.scale(length / 2.0)));
        }
    }

    private static void visualLightning(ServerLevel level, Vec3 at) {
        if (!level.isPositionEntityTicking(BlockPos.containing((Position)at))) {
            return;
        }
        LightningBolt bolt = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create((Level)level, EntitySpawnReason.EVENT);
        if (bolt == null) {
            return;
        }
        bolt.setVisualOnly(true);
        bolt.snapTo(at.x, at.y, at.z);
        level.addFreshEntity((Entity)bolt);
    }

    private record Tier(int ticks, double damage, double radius, double length, float pitch) {
    }
}

