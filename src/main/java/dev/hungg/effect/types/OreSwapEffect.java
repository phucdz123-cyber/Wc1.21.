/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Vec3i
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.level.block.Block
 */
package dev.hungg.effect.types;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

public final class OreSwapEffect
extends Effect
implements Hooks.Ticking {
    private final Map<String, String> replacements;
    private final int radius;
    private final int interval;
    private Map<Block, Block> resolved;

    private OreSwapEffect(String key, Map<String, String> replacements, int radius, int interval) {
        super(key);
        this.replacements = replacements;
        this.radius = radius;
        this.interval = interval;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonObject params = applications.get(0);
        JsonFields f = Params.fields(key, params);
        JsonElement raw = params.get("replacements");
        if (raw == null || !raw.isJsonObject() || raw.getAsJsonObject().isEmpty()) {
            throw new DataException("effect " + key + ": replacements: expected an object of block ids");
        }
        HashMap<String, String> map = new HashMap<String, String>();
        for (Map.Entry entry : raw.getAsJsonObject().entrySet()) {
            if (!((JsonElement)entry.getValue()).isJsonPrimitive() || Params.id((String)entry.getKey()) == null || Params.id(((JsonElement)entry.getValue()).getAsString()) == null) {
                throw new DataException("effect " + key + ": replacements: '" + (String)entry.getKey() + "' must map to a valid block id");
            }
            map.put((String)entry.getKey(), ((JsonElement)entry.getValue()).getAsString());
        }
        return new OreSwapEffect(key, map, f.integer("radius", 16, 1, 32), f.integer("interval_ticks", 20, 1, 1200));
    }

    public static String checkInGame(JsonObject params) {
        if (!params.has("replacements") || !params.get("replacements").isJsonObject()) {
            return null;
        }
        for (Map.Entry entry : params.getAsJsonObject("replacements").entrySet()) {
            for (String id : new String[]{(String)entry.getKey(), ((JsonElement)entry.getValue()).isJsonPrimitive() ? ((JsonElement)entry.getValue()).getAsString() : ""}) {
                Identifier parsed = Params.id(id);
                if (parsed != null && !BuiltInRegistries.BLOCK.get(parsed).isEmpty()) continue;
                return "replacements: unknown block '" + id + "'";
            }
        }
        return null;
    }

    private Map<Block, Block> blocks() {
        if (this.resolved == null) {
            HashMap<Block, Block> map = new HashMap<Block, Block>();
            this.replacements.forEach((from, to) -> map.put((Block)BuiltInRegistries.BLOCK.getValue(Identifier.parse((String)from)), (Block)BuiltInRegistries.BLOCK.getValue(Identifier.parse((String)to))));
            this.resolved = map;
        }
        return this.resolved;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % (long)this.interval != 0L) {
            return;
        }
        Map<Block, Block> swaps = this.blocks();
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            ServerLevel level = player.level();
            BlockPos c = player.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed((BlockPos)c.offset(-this.radius, -this.radius, -this.radius), (BlockPos)c.offset(this.radius, this.radius, this.radius))) {
                Block to;
                if (pos.distSqr((Vec3i)c) > (double)this.radius * (double)this.radius || !level.hasChunkAt(pos) || (to = swaps.get(level.getBlockState(pos).getBlock())) == null) continue;
                level.setBlock(pos.immutable(), to.defaultBlockState(), 3);
            }
        }
    }
}

