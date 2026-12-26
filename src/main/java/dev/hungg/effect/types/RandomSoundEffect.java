/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSoundPacket
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public final class RandomSoundEffect
extends Effect
implements Hooks.Ticking {
    private final Identifier sound;
    private final int minTicks;
    private final int maxTicks;
    private final float volume;
    private long nextAt = -1L;

    private RandomSoundEffect(String key, Identifier sound, int minTicks, int maxTicks, float volume) {
        super(key);
        this.sound = sound;
        this.minTicks = minTicks;
        this.maxTicks = maxTicks;
        this.volume = volume;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        String raw = f.string("sound");
        Identifier id = Params.id(raw);
        if (id == null) {
            throw new DataException("effect " + key + ": sound: '" + raw + "' is not a valid id");
        }
        int min = f.integer("min_seconds", 30, 1, 100000);
        int max = f.integer("max_seconds", 240, 1, 100000);
        if (max < min) {
            throw new DataException("effect " + key + ": max_seconds must not be smaller than min_seconds");
        }
        return new RandomSoundEffect(key, id, min * 20, max * 20, (float)f.number("volume", 1.0, 0.0, 10.0));
    }

    private long roll() {
        return ThreadLocalRandom.current().nextLong(this.minTicks, (long)this.maxTicks + 1L);
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        if (this.nextAt < 0L) {
            this.nextAt = now + this.roll();
            return;
        }
        if (now < this.nextAt) {
            return;
        }
        this.nextAt = now + this.roll();
        Holder event = Holder.direct((Object)SoundEvent.createVariableRangeEvent((Identifier)this.sound));
        for (ServerPlayer player : ctx.players()) {
            player.connection.send((Packet)new ClientboundSoundPacket(event, SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), this.volume, 1.0f, player.getRandom().nextLong()));
        }
    }
}

