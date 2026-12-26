/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.Holder
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageType
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player
 */
package dev.hungg.effect.types;

import dev.hungg.Wildcards;
import dev.hungg.effect.EffectContext;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class Aura {
    public static final int MAX = 100;
    public static final int MIN = -100;
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create((ResourceKey)Registries.DAMAGE_TYPE, (Identifier)Wildcards.id("aura"));

    private Aura() {
    }

    private static String key(UUID player) {
        return "wildcards:aura/" + String.valueOf(player);
    }

    public static int get(EffectContext ctx, UUID player) {
        return (int)ctx.counter(Aura.key(player));
    }

    public static void add(EffectContext ctx, UUID player, int delta) {
        int now = Aura.get(ctx, player);
        int next = Math.max(-100, Math.min(100, now + delta));
        if (next != now) {
            ctx.setCounter(Aura.key(player), next);
        }
    }

    public static DamageSource damageSource(ServerLevel level, ServerPlayer owner) {
        return level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).get(DAMAGE).map(type -> new DamageSource((Holder)type, (Entity)owner)).orElseGet(() -> level.damageSources().playerAttack((Player)owner));
    }
}

