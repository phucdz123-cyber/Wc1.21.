/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.animal.chicken.Chicken
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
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
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public final class DiamondChickenEffect
extends Effect
implements Hooks.EntityLoad,
Hooks.ChickenTick {
    public static final String DIAMOND_TAG = "wildcards_diamond_chicken";
    private static final String ROLLED_TAG = "wildcards_chicken_rolled";
    private final double chance;
    private final int layTicks;

    private DiamondChickenEffect(String key, double chance, int layTicks) {
        super(key);
        this.chance = chance;
        this.layTicks = layTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new DiamondChickenEffect(key, f.number("chance", 0.02, 0.0, 1.0), f.integer("lay_seconds", 60, 1, 100000) * 20);
    }

    @Override
    public void onEntityLoad(EffectContext ctx, Entity entity) {
        Chicken chicken;
        if (!(entity instanceof Chicken) || (chicken = (Chicken)entity).entityTags().contains(ROLLED_TAG)) {
            return;
        }
        chicken.addTag(ROLLED_TAG);
        if (chicken.getRandom().nextDouble() >= this.chance) {
            return;
        }
        chicken.addTag(DIAMOND_TAG);
        chicken.setGlowingTag(true);
    }

    @Override
    public void onChickenTick(EffectContext ctx, Chicken chicken) {
        long phase = (long)Math.floorMod(chicken.getUUID().hashCode(), this.layTicks / 20) * 20L;
        if (chicken.tickCount <= 0 || ((long)chicken.tickCount - phase) % (long)this.layTicks != 0L || chicken.isBaby() || !chicken.isAlive()) {
            return;
        }
        Level level = chicken.level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        chicken.spawnAtLocation(level2, (ItemLike)Items.DIAMOND);
        level2.playSound(null, chicken.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 1.0f, 1.6f);
        level2.sendParticles((ParticleOptions)ParticleTypes.END_ROD, chicken.getX(), chicken.getY() + 0.5, chicken.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance), Fmt.num((double)this.layTicks / 20.0));
    }
}

