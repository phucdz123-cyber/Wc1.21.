/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.effect.MobEffects
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.entity.boss.wither.WitherBoss
 */
package dev.hungg.effect;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;

public final class Stagger {
    private static final float HEAD_DOWN = 55.0f;
    private static final Map<UUID, Entry> STAGGERED = new HashMap<UUID, Entry>();

    private Stagger() {
    }

    public static boolean isStaggered(Mob mob) {
        if (STAGGERED.isEmpty()) {
            return false;
        }
        Entry e = STAGGERED.get(mob.getUUID());
        return e != null && e.until > mob.level().getGameTime();
    }

    public static boolean apply(LivingEntity target, int ticks, long now) {
        if (target instanceof Mob) {
            Mob mob = (Mob)target;
            if (mob instanceof EnderDragon || mob instanceof WitherBoss) {
                return false;
            }
            STAGGERED.put(mob.getUUID(), new Entry(mob, now + (long)ticks));
            Stagger.freeze(mob);
            return true;
        }
        if (target instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)target;
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 4, false, false));
            return true;
        }
        return false;
    }

    private static void freeze(Mob mob) {
        mob.getNavigation().stop();
        mob.setZza(0.0f);
        mob.setXxa(0.0f);
        mob.setJumping(false);
        mob.setDeltaMovement(0.0, mob.getDeltaMovement().y, 0.0);
        mob.setXRot(55.0f);
    }

    public static void tick(long now) {
        if (STAGGERED.isEmpty()) {
            return;
        }
        Iterator<Entry> it = STAGGERED.values().iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (e.mob.isRemoved() || e.until <= now) {
                it.remove();
                continue;
            }
            Stagger.freeze(e.mob);
        }
    }

    public static void release(Mob mob) {
        STAGGERED.remove(mob.getUUID());
    }

    private record Entry(Mob mob, long until) {
    }
}

