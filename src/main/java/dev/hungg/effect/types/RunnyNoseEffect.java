/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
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
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class RunnyNoseEffect
extends Effect
implements Hooks.Ticking {
    private final double chance;
    private final double strength;
    private final float pitch;

    private RunnyNoseEffect(String key, double chance, double strength, float pitch) {
        super(key);
        this.chance = chance;
        this.strength = strength;
        this.pitch = pitch;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new RunnyNoseEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.05, 0.0, 1.0)), f.number("strength", 0.45, 0.0, 5.0), (float)f.number("pitch", 0.5, 0.1, 4.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 20L != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator() || ThreadLocalRandom.current().nextDouble() >= this.chance) continue;
            this.sneeze(player);
        }
    }

    private void sneeze(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.PANDA_SNEEZE, SoundSource.PLAYERS, 1.0f, this.pitch);
        ServerLevel serverLevel = player.level();
        if (serverLevel instanceof ServerLevel) {
            ServerLevel level = serverLevel;
            Vec3 face = player.getEyePosition().add(player.getLookAngle().scale(0.4));
            Vec3 spray = player.getLookAngle().scale(0.15);
            level.sendParticles((ParticleOptions)ParticleTypes.SNEEZE, face.x, face.y - 0.1, face.z, 0, spray.x, spray.y, spray.z, 1.0);
            level.sendParticles((ParticleOptions)ParticleTypes.SNEEZE, face.x, face.y - 0.1, face.z, 8, 0.15, 0.1, 0.15, 0.03);
        }
        if (player.isPassenger() || player.getAbilities().flying) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 back = new Vec3(-look.x, 0.0, -look.z);
        back = back.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 0.0) : back.normalize().scale(this.strength);
        player.setDeltaMovement(player.getDeltaMovement().add(back.x, 0.12, back.z));
        player.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)player));
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance));
    }
}

