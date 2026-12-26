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
 *  net.minecraft.tags.DamageTypeTags
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.boss.enderdragon.EndCrystal
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public final class CrystalHitsEffect
extends Effect
implements Hooks.CrystalHit {
    private static final String TAG_PREFIX = "wildcards_crystal_hits_";
    private final int extraHits;

    private CrystalHitsEffect(String key, int extraHits) {
        super(key);
        this.extraHits = extraHits;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new CrystalHitsEffect(key, (int)Params.sum(key, applications, "extra_hits", 2.0, 0.0, 50.0));
    }

    @Override
    public boolean soaksHit(EffectContext ctx, EndCrystal crystal, ServerLevel level, DamageSource source) {
        if (CrystalHitsEffect.ignoredByVanilla(crystal, source)) {
            return false;
        }
        int hits = CrystalHitsEffect.hitsSoFar(crystal) + 1;
        if (hits > this.extraHits) {
            return false;
        }
        CrystalHitsEffect.setHits(crystal, hits);
        level.playSound(null, crystal.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.6f, 1.6f);
        level.sendParticles((ParticleOptions)ParticleTypes.CRIT, crystal.getX(), crystal.getY() + 1.0, crystal.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
        return true;
    }

    private static boolean ignoredByVanilla(EndCrystal crystal, DamageSource source) {
        return crystal.isRemoved() || crystal.isInvulnerable() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.isCreativePlayer() || source.is(DamageTypeTags.IS_FIRE) && crystal.fireImmune() || source.getEntity() instanceof EnderDragon;
    }

    private static int hitsSoFar(EndCrystal crystal) {
        for (String tag : crystal.entityTags()) {
            if (!tag.startsWith(TAG_PREFIX)) continue;
            return Integer.parseInt(tag.substring(TAG_PREFIX.length()));
        }
        return 0;
    }

    private static void setHits(EndCrystal crystal, int hits) {
        for (String tag : List.copyOf(crystal.entityTags())) {
            if (!tag.startsWith(TAG_PREFIX)) continue;
            crystal.removeTag(tag);
        }
        crystal.addTag(TAG_PREFIX + hits);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.extraHits));
    }
}

