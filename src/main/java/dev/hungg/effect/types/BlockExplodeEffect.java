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
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.item.ItemInstance
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.Level$ExplosionInteraction
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.entity.BlockEntity
 *  net.minecraft.world.level.block.state.BlockState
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockExplodeEffect
extends Effect
implements Hooks.BlockBreak,
Hooks.Ticking {
    private final double chance;
    private final int fuse;
    private final float power;
    private final List<Pending> pending = new ArrayList<Pending>();

    private BlockExplodeEffect(String key, double chance, int fuse, float power) {
        super(key);
        this.chance = chance;
        this.fuse = fuse;
        this.power = power;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new BlockExplodeEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)), f.integer("fuse_ticks", 40, 1, 1200), (float)f.number("power", 2.0, 0.1, 10.0));
    }

    @Override
    public boolean allowBreak(EffectContext ctx, ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (player.isCreative() || player.isSpectator()) {
            return true;
        }
        for (Pending p : this.pending) {
            if (p.level() != level || !p.pos().equals((Object)pos)) continue;
            return false;
        }
        if (player.getRandom().nextDouble() >= this.chance) {
            return true;
        }
        this.pending.add(new Pending(level, pos.immutable(), ctx.gameTime() + (long)this.fuse, player.getUUID(), player.getMainHandItem().copy()));
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0f, 1.0f);
        level.sendParticles((ParticleOptions)ParticleTypes.SMOKE, (double)pos.getX() + 0.5, (double)pos.getY() + 1.0, (double)pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
        return false;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (this.pending.isEmpty()) {
            return;
        }
        long now = ctx.gameTime();
        for (Pending p : List.copyOf(this.pending)) {
            if (p.fireAt() > now) continue;
            this.pending.remove(p);
            this.blowUp(ctx, p);
        }
    }

    private void blowUp(EffectContext ctx, Pending p) {
        List drops;
        ServerLevel level = p.level();
        BlockState state = level.getBlockState(p.pos());
        ServerPlayer breaker = ctx.server().getPlayerList().getPlayer(p.breaker());
        List list = drops = state.isAir() ? List.of() : Block.getDrops((BlockState)state, (ServerLevel)level, (BlockPos)p.pos(), (BlockEntity)level.getBlockEntity(p.pos()), (Entity)breaker, (ItemInstance)p.tool());
        if (!state.isAir()) {
            level.setBlock(p.pos(), Blocks.AIR.defaultBlockState(), 3);
        }
        level.explode(null, (double)p.pos().getX() + 0.5, (double)p.pos().getY() + 0.5, (double)p.pos().getZ() + 0.5, this.power, Level.ExplosionInteraction.TNT);
        for (ItemStack drop : drops) {
            Block.popResource((Level)level, (BlockPos)p.pos(), (ItemStack)drop);
        }
    }

    @Override
    public void remove(EffectContext ctx) {
        this.pending.clear();
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance), Fmt.num((double)this.fuse / 20.0));
    }

    private record Pending(ServerLevel level, BlockPos pos, long fireAt, UUID breaker, ItemStack tool) {
    }
}

