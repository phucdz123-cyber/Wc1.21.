/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  it.unimi.dsi.fastutil.ints.IntArrayList
 *  it.unimi.dsi.fastutil.ints.IntList
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.Mth
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.monster.Creeper
 *  net.minecraft.world.entity.projectile.FireworkRocketEntity
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.item.component.FireworkExplosion
 *  net.minecraft.world.item.component.FireworkExplosion$Shape
 *  net.minecraft.world.item.component.Fireworks
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.EffectManager;
import dev.hungg.effect.Hooks;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CreeperFireworksEffect
extends Effect
implements Hooks.Ticking,
Hooks.Flag {
    public static final String FLAG = "creeper_fireworks";
    private static final int RISE_TICKS = 26;
    private static final int MAX_SHOWS = 12;
    private static final int BURST_GAP = 4;
    private static final Map<UUID, Show> SHOWS = new HashMap<UUID, Show>();

    private CreeperFireworksEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new CreeperFireworksEffect(key);
    }

    @Override
    public String flag() {
        return FLAG;
    }

    public static boolean busy(Mob mob) {
        return !SHOWS.isEmpty() && mob instanceof Creeper && SHOWS.containsKey(mob.getUUID());
    }

    public static boolean launch(Creeper creeper) {
        Level level;
        EffectManager manager = EffectManager.current();
        if (manager == null || !manager.hasFlag(FLAG) || !((level = creeper.level()) instanceof ServerLevel)) {
            return false;
        }
        ServerLevel level2 = (ServerLevel)level;
        try {
            if (SHOWS.containsKey(creeper.getUUID())) {
                return true;
            }
            if (SHOWS.size() >= 12) {
                level2.sendParticles((ParticleOptions)ParticleTypes.POOF, creeper.getX(), creeper.getY() + 1.0, creeper.getZ(), 12, 0.4, 0.5, 0.4, 0.05);
                creeper.discard();
                return true;
            }
            RandomSource random = creeper.getRandom();
            boolean powered = creeper.isPowered();
            double height = (powered ? 24 : 16) + random.nextInt(9);
            Vec3 top = creeper.position().add(0.0, height, 0.0);
            SHOWS.put(creeper.getUUID(), new Show(creeper, level2, height, CreeperFireworksEffect.plan(random, top, powered ? 8 : 4)));
            level2.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.AMBIENT, 4.0f, 0.9f);
            level2.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.PARROT_IMITATE_CREEPER, SoundSource.HOSTILE, 3.0f, 1.8f);
            return true;
        }
        catch (RuntimeException e) {
            SHOWS.remove(creeper.getUUID());
            return false;
        }
    }

    public static List<Burst> plan(RandomSource random, Vec3 top, int count) {
        ArrayList<FireworkExplosion.Shape> deck = new ArrayList<FireworkExplosion.Shape>();
        float hue = random.nextFloat();
        ArrayList<Burst> out = new ArrayList<Burst>();
        Vec3 previous = top;
        FireworkExplosion.Shape lastShape = null;
        for (int i = 0; i < count; ++i) {
            FireworkExplosion.Shape shape;
            if (deck.isEmpty()) {
                deck.addAll(List.of(FireworkExplosion.Shape.SMALL_BALL, FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.STAR, FireworkExplosion.Shape.BURST));
                do {
                    Collections.shuffle(deck, new Random(random.nextLong()));
                } while (deck.get(0) == lastShape);
            }
            lastShape = shape = (FireworkExplosion.Shape)deck.remove(0);
            hue = (hue + 0.382f) % 1.0f;
            out.add(new Burst(CreeperFireworksEffect.spot(random, top, previous), List.of(CreeperFireworksEffect.explosion(random, shape, hue)), 28 + i * 4));
            previous = ((Burst)out.get(out.size() - 1)).at();
        }
        hue = (hue + 0.382f) % 1.0f;
        int finaleTick = 30 + count * 4;
        out.add(new Burst(top.add(0.0, 3.0, 0.0), List.of(new FireworkExplosion(FireworkExplosion.Shape.CREEPER, CreeperFireworksEffect.colors(random, hue, true), CreeperFireworksEffect.fade(random, hue), true, true)), finaleTick));
        out.add(new Burst(top.add(0.0, 9.0, 0.0), List.of(new FireworkExplosion(FireworkExplosion.Shape.LARGE_BALL, CreeperFireworksEffect.colors(random, (hue + 0.5f) % 1.0f, true), CreeperFireworksEffect.fade(random, hue + 0.5f), true, true)), finaleTick + 9));
        return out;
    }

    private static Vec3 spot(RandomSource random, Vec3 top, Vec3 previous) {
        Vec3 best = top;
        for (int tries = 0; tries < 8; ++tries) {
            Vec3 candidate;
            best = candidate = top.add((random.nextDouble() - 0.5) * 16.0, random.nextDouble() * 10.0 - 4.0, (random.nextDouble() - 0.5) * 16.0);
            if (candidate.distanceTo(previous) >= 5.0) break;
        }
        return best;
    }

    private static FireworkExplosion explosion(RandomSource random, FireworkExplosion.Shape shape, float hue) {
        return new FireworkExplosion(shape, CreeperFireworksEffect.colors(random, hue, false), CreeperFireworksEffect.fade(random, hue), random.nextInt(100) < 50, random.nextInt(100) < 50);
    }

    private static IntList colors(RandomSource random, float hue, boolean forceTwo) {
        IntArrayList list = new IntArrayList();
        list.add(Mth.hsvToRgb((float)hue, (float)(0.75f + random.nextFloat() * 0.25f), (float)(0.9f + random.nextFloat() * 0.1f)));
        if (forceTwo || random.nextInt(100) < 55) {
            list.add(Mth.hsvToRgb((float)((hue + 0.5f) % 1.0f), (float)0.8f, (float)1.0f));
        }
        if (random.nextInt(100) < 15) {
            list.add(Mth.hsvToRgb((float)((hue + 0.25f) % 1.0f), (float)0.9f, (float)1.0f));
        }
        return list;
    }

    private static IntList fade(RandomSource random, float hue) {
        IntArrayList list = new IntArrayList();
        if (random.nextInt(100) < 70) {
            list.add(Mth.hsvToRgb((float)((hue + 0.1f + random.nextFloat() * 0.3f) % 1.0f), (float)(0.6f + random.nextFloat() * 0.4f), (float)0.8f));
        }
        return list;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (SHOWS.isEmpty()) {
            return;
        }
        Iterator<Show> it = SHOWS.values().iterator();
        while (it.hasNext()) {
            Show show = it.next();
            if (!this.step(show)) continue;
            it.remove();
        }
    }

    private boolean step(Show s) {
        boolean finished;
        int t;
        ServerLevel level = s.level;
        if ((t = s.ticks++) < 26 && !s.creeper.isRemoved() && s.creeper.isAlive()) {
            double p = (double)(t + 1) / 26.0;
            Vec3 at = s.start.add(Math.sin((double)t * 0.9) * 0.35 * p, s.height * p * p, Math.cos((double)t * 0.9) * 0.35 * p);
            s.creeper.noPhysics = true;
            s.creeper.setPos(at);
            s.creeper.setYRot(s.creeper.getYRot() + 47.0f);
            s.creeper.setDeltaMovement(0.0, 0.4, 0.0);
            s.creeper.needsSync = true;
            s.last = at;
            level.sendParticles((ParticleOptions)ParticleTypes.FIREWORK, at.x, at.y, at.z, 2, 0.12, 0.1, 0.12, 0.03);
            level.sendParticles((ParticleOptions)ParticleTypes.FLAME, at.x, at.y - 0.2, at.z, 1, 0.05, 0.05, 0.05, 0.02);
            level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, at.x, at.y - 0.4, at.z, 1, 0.08, 0.08, 0.08, 0.0);
        } else if (!s.popped) {
            s.popped = true;
            if (!s.creeper.isRemoved()) {
                level.playSound(null, s.last.x, s.last.y, s.last.z, SoundEvents.CREEPER_DEATH, SoundSource.HOSTILE, 6.0f, 1.9f);
                level.sendParticles((ParticleOptions)ParticleTypes.POOF, s.last.x, s.last.y, s.last.z, 10, 0.3, 0.3, 0.3, 0.05);
                s.creeper.noPhysics = false;
                s.creeper.discard();
            }
        }
        for (Burst burst : s.bursts) {
            if (burst.tick() != t) continue;
            ItemStack stack = new ItemStack((ItemLike)Items.FIREWORK_ROCKET);
            stack.set(DataComponents.FIREWORKS, (Object)new Fireworks(3, burst.explosions()));
            FireworkRocketEntity rocket = new FireworkRocketEntity((Level)level, burst.at().x, burst.at().y, burst.at().z, stack);
            rocket.noPhysics = true;
            rocket.setSilent(true);
            rocket.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity((Entity)rocket);
            s.rockets.add(new Object[]{rocket, t + 2, burst});
        }
        Iterator<Object[]> it = s.rockets.iterator();
        while (it.hasNext()) {
            Object[] r = it.next();
            if ((Integer)r[1] > t) continue;
            FireworkRocketEntity rocket = (FireworkRocketEntity)r[0];
            Burst burst = (Burst)r[2];
            if (!rocket.isRemoved()) {
                level.broadcastEntityEvent((Entity)rocket, (byte)17);
                CreeperFireworksEffect.blast(level, rocket.position(), burst);
                rocket.discard();
            }
            it.remove();
        }
        boolean bl = finished = t > 26 && s.rockets.isEmpty() && t > s.bursts.get(s.bursts.size() - 1).tick();
        if (finished && !s.creeper.isRemoved()) {
            s.creeper.discard();
        }
        return finished;
    }

    private static void blast(ServerLevel level, Vec3 at, Burst burst) {
        RandomSource random = level.getRandom();
        for (FireworkExplosion e : burst.explosions()) {
            boolean large = e.shape() != FireworkExplosion.Shape.SMALL_BALL;
            SoundEvent bang = large ? SoundEvents.FIREWORK_ROCKET_LARGE_BLAST : SoundEvents.FIREWORK_ROCKET_BLAST;
            level.playSound(null, at.x, at.y, at.z, bang, SoundSource.AMBIENT, 8.0f, 0.8f + random.nextFloat() * 0.4f);
            if (e.hasTwinkle()) {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.AMBIENT, 8.0f, 0.8f + random.nextFloat() * 0.5f);
            }
            if (e.shape() != FireworkExplosion.Shape.CREEPER) continue;
            level.playSound(null, at.x, at.y, at.z, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 6.0f, 1.0f);
        }
    }

    @Override
    public void remove(EffectContext ctx) {
        for (Show s : SHOWS.values()) {
            s.creeper.noPhysics = false;
            s.creeper.discard();
            for (Object[] r : s.rockets) {
                ((FireworkRocketEntity)r[0]).discard();
            }
        }
        SHOWS.clear();
    }

    private static final class Show {
        final Creeper creeper;
        final ServerLevel level;
        final Vec3 start;
        final double height;
        final List<Burst> bursts;
        final List<Object[]> rockets = new ArrayList<Object[]>();
        Vec3 last;
        int ticks;
        boolean popped;

        Show(Creeper creeper, ServerLevel level, double height, List<Burst> bursts) {
            this.creeper = creeper;
            this.level = level;
            this.last = this.start = creeper.position();
            this.height = height;
            this.bursts = bursts;
        }
    }

    public record Burst(Vec3 at, List<FireworkExplosion> explosions, int tick) {
    }
}

