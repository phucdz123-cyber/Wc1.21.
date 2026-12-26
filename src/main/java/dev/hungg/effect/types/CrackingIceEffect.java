/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.GlobalPos
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.level.block.Blocks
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
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CrackingIceEffect
extends Effect
implements Hooks.Ticking {
    private final int iceTicks;
    private final int packedTicks;
    private final Map<GlobalPos, Crack> cracks = new HashMap<GlobalPos, Crack>();

    private static int crackId(BlockPos pos) {
        return Integer.MIN_VALUE + (pos.hashCode() & 0x3FFFFFFF);
    }

    private CrackingIceEffect(String key, int iceTicks, int packedTicks) {
        super(key);
        this.iceTicks = iceTicks;
        this.packedTicks = packedTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new CrackingIceEffect(key, (int)Math.round(f.number("ice_seconds", 1.0, 0.05, 60.0) * 20.0), (int)Math.round(f.number("packed_seconds", 3.0, 0.05, 60.0) * 20.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        for (ServerPlayer player : ctx.players()) {
            BlockPos pos;
            ServerLevel level;
            BlockState state;
            int ticks;
            ServerLevel serverLevel;
            if (!player.isAlive() || player.isSpectator() || !player.onGround() || !((serverLevel = player.level()) instanceof ServerLevel) || (ticks = (state = (level = serverLevel).getBlockState(pos = player.getOnPos())).is((Object)Blocks.ICE) ? this.iceTicks : (state.is((Object)Blocks.PACKED_ICE) ? this.packedTicks : 0)) == 0 || this.cracks.putIfAbsent(GlobalPos.of((ResourceKey)level.dimension(), (BlockPos)pos.immutable()), new Crack(now, now + (long)ticks)) != null) continue;
            level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.6f, 1.6f);
        }
        if (this.cracks.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<GlobalPos, Crack>> it = this.cracks.entrySet().iterator();
        while (it.hasNext()) {
            boolean stillIce;
            Map.Entry<GlobalPos, Crack> entry = it.next();
            Crack crack = entry.getValue();
            ServerLevel level = ctx.server().getLevel(entry.getKey().dimension());
            BlockPos pos = entry.getKey().pos();
            if (level == null) {
                it.remove();
                continue;
            }
            BlockState state = level.getBlockState(pos);
            boolean bl = stillIce = state.is((Object)Blocks.ICE) || state.is((Object)Blocks.PACKED_ICE);
            if (!stillIce || now >= crack.due) {
                it.remove();
                level.destroyBlockProgress(CrackingIceEffect.crackId(pos), pos, -1);
                if (!stillIce) continue;
                level.destroyBlock(pos, false);
                continue;
            }
            int stage = (int)Math.min(9L, (now - crack.start) * 10L / (crack.due - crack.start));
            if (stage == crack.stage) continue;
            crack.stage = stage;
            level.destroyBlockProgress(CrackingIceEffect.crackId(pos), pos, stage);
            if (stage != 5) continue;
            level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.8f, 1.2f);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.iceTicks / 20.0), Fmt.num((double)this.packedTicks / 20.0));
    }

    private static final class Crack {
        final long start;
        final long due;
        int stage = -1;

        Crack(long start, long due) {
            this.start = start;
            this.due = due;
        }
    }
}

