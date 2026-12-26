/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSoundPacket
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class SqueakyStepsEffect
extends Effect
implements Hooks.Ticking {
    private final double step;
    private final float minPitch;
    private final float maxPitch;
    private final float volume;
    private final double range;
    private final Map<UUID, Vec3> lastPos = new HashMap<UUID, Vec3>();
    private final Map<UUID, Double> walked = new HashMap<UUID, Double>();
    private Holder<SoundEvent> sound;

    private SqueakyStepsEffect(String key, double step, float minPitch, float maxPitch, float volume, double range) {
        super(key);
        this.step = step;
        this.minPitch = minPitch;
        this.maxPitch = maxPitch;
        this.volume = volume;
        this.range = range;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        float min = (float)f.number("min_pitch", 0.7, 0.1, 4.0);
        float max = (float)f.number("max_pitch", 1.5, 0.1, 4.0);
        return new SqueakyStepsEffect(key, f.number("step", 2.0, 0.2, 10.0), Math.min(min, max), Math.max(min, max), (float)f.number("volume", 0.9, 0.0, 4.0), f.number("range", 24.0, 2.0, 128.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            double total;
            double moved;
            Vec3 pos;
            UUID id = player.getUUID();
            Vec3 before = this.lastPos.put(id, pos = player.position());
            if (before == null || (moved = Math.hypot(pos.x - before.x, pos.z - before.z)) > 2.5 || !player.isAlive() || player.isSpectator() || !player.onGround() || player.isPassenger() || player.isInWater() || player.isCrouching() || !((total = this.walked.merge(id, moved, Double::sum).doubleValue()) >= this.step)) continue;
            this.walked.put(id, total - this.step);
            this.squeak(player);
        }
    }

    private void squeak(ServerPlayer walker) {
        ServerLevel serverLevel = walker.level();
        if (!(serverLevel instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = serverLevel;
        if (this.sound == null) {
            this.sound = Holder.direct((Object)SoundEvent.createVariableRangeEvent((Identifier)Identifier.fromNamespaceAndPath((String)"wildcards", (String)"squeaky")));
        }
        float pitch = this.minPitch + walker.getRandom().nextFloat() * (this.maxPitch - this.minPitch);
        for (ServerPlayer listener : level.players()) {
            float loud;
            double distance = listener.distanceTo((Entity)walker);
            if (distance > this.range) continue;
            float f = loud = listener == walker ? this.volume : (float)((double)this.volume * (1.0 - distance / this.range));
            if (loud < 0.05f) continue;
            listener.connection.send((Packet)new ClientboundSoundPacket(this.sound, SoundSource.PLAYERS, walker.getX(), walker.getY(), walker.getZ(), loud, pitch, walker.getRandom().nextLong()));
        }
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.lastPos.remove(player.getUUID());
        this.walked.remove(player.getUUID());
    }
}

