/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.tags.BlockTags
 *  net.minecraft.world.item.BoneMealItem
 *  net.minecraft.world.item.ItemStack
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public final class GreenThumbEffect
extends Effect
implements Hooks.Ticking {
    private final int radius;
    private final int intervalTicks;

    private GreenThumbEffect(String key, int radius, int intervalTicks) {
        super(key);
        this.radius = radius;
        this.intervalTicks = intervalTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        int radius = f.integer("radius", 2, 1, 8);
        double seconds = f.number("interval_seconds", 3.0, 0.5, 600.0);
        int interval = (int)Math.max(10L, Math.round(seconds * 20.0 / (double)applications.size()));
        return new GreenThumbEffect(key, radius, interval);
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % (long)this.intervalTicks != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            ServerLevel serverLevel;
            if (!player.isAlive() || player.isSpectator() || !((serverLevel = player.level()) instanceof ServerLevel)) continue;
            ServerLevel level = serverLevel;
            BlockPos center = player.blockPosition();
            boolean grew = false;
            for (BlockPos pos : BlockPos.betweenClosed((BlockPos)center.offset(-this.radius, -1, -this.radius), (BlockPos)center.offset(this.radius, 1, this.radius))) {
                if (!level.getBlockState(pos).is(BlockTags.CROPS) || !BoneMealItem.growCrop((ItemStack)new ItemStack((ItemLike)Items.BONE_MEAL), (Level)level, (BlockPos)pos.immutable())) continue;
                grew = true;
                level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, (double)pos.getX() + 0.5, (double)pos.getY() + 0.4, (double)pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.0);
            }
            if (!grew) continue;
            level.playSound(null, center, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.7f, 1.0f);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.radius), Fmt.num((double)this.intervalTicks / 20.0));
    }
}

