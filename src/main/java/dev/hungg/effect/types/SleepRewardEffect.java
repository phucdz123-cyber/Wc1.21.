/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.effect.MobEffectInstance
 */
package dev.hungg.effect.types;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

public final class SleepRewardEffect
extends Effect
implements Hooks.Sleep {
    private final List<Reward> rewards;
    private final int duration;
    private final int from;
    private final int to;
    private final int wakeBefore;
    private final Map<UUID, Long> bedTime = new HashMap<UUID, Long>();

    private SleepRewardEffect(String key, List<Reward> rewards, int duration, int from, int to, int wakeBefore) {
        super(key);
        this.rewards = rewards;
        this.duration = duration;
        this.from = from;
        this.to = to;
        this.wakeBefore = wakeBefore;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonObject params = applications.get(0);
        JsonFields f = Params.fields(key, params);
        JsonElement raw = params.get("effects");
        if (raw == null || !raw.isJsonArray() || raw.getAsJsonArray().isEmpty()) {
            throw new DataException("effect " + key + ": effects: expected a list of effects");
        }
        ArrayList<Reward> rewards = new ArrayList<Reward>();
        JsonArray array = raw.getAsJsonArray();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) {
                throw new DataException("effect " + key + ": effects: every entry must be an object");
            }
            JsonFields e = Params.fields(key, element.getAsJsonObject());
            String id = e.string("effect");
            if (Params.id(id) == null) {
                throw new DataException("effect " + key + ": effects: '" + id + "' is not a valid id");
            }
            rewards.add(new Reward(id, e.integer("amplifier", 0, 0, 255)));
        }
        return new SleepRewardEffect(key, rewards, f.integer("duration_ticks", 2400, 20, 1000000), f.integer("from_tick", 12000, 0, 23999), f.integer("to_tick", 18000, 1, 24000), f.integer("wake_before_tick", 3000, 1, 24000));
    }

    @Override
    public void onStartSleeping(EffectContext ctx, ServerPlayer player) {
        this.bedTime.put(player.getUUID(), ctx.timeOfDay());
    }

    @Override
    public void onStopSleeping(EffectContext ctx, ServerPlayer player) {
        Long start = this.bedTime.remove(player.getUUID());
        long now = ctx.timeOfDay();
        if (start == null || start < (long)this.from || start >= (long)this.to || now < 0L || now >= (long)this.wakeBefore) {
            return;
        }
        for (Reward r : this.rewards) {
            player.addEffect(new MobEffectInstance(Params.mobEffect(r.effect()), this.duration, r.amplifier()));
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.duration / 1200.0));
    }

    private record Reward(String effect, int amplifier) {
    }
}

