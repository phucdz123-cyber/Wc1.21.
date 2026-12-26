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
 *  net.minecraft.world.entity.ai.attributes.Attributes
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class DoubleJumpEffect
extends Effect
implements Hooks.Ticking {
    private final double power;
    private final Set<UUID> used = new HashSet<UUID>();
    private final Set<UUID> held = new HashSet<UUID>();
    private final Set<UUID> armed = new HashSet<UUID>();

    private DoubleJumpEffect(String key, double power) {
        super(key);
        this.power = power;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new DoubleJumpEffect(key, f.number("power", 1.0, 0.1, 3.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            boolean pressedNow;
            UUID id = player.getUUID();
            boolean jump = player.getLastClientInput().jump();
            boolean bl = pressedNow = jump && !this.held.contains(id);
            if (jump) {
                this.held.add(id);
            } else {
                this.held.remove(id);
            }
            if (!player.isAlive() || player.isSpectator() || player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying) {
                this.used.remove(id);
                this.armed.remove(id);
                continue;
            }
            if (!jump) {
                this.armed.add(id);
            }
            if (!pressedNow || !this.armed.contains(id) || !this.used.add(id)) continue;
            this.boost(player);
        }
    }

    private void boost(ServerPlayer player) {
        Vec3 now = player.getDeltaMovement();
        player.setDeltaMovement(now.x, player.getAttributeValue(Attributes.JUMP_STRENGTH) * this.power, now.z);
        player.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)player));
        ServerLevel serverLevel = player.level();
        if (serverLevel instanceof ServerLevel) {
            ServerLevel level = serverLevel;
            level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 8, 0.25, 0.05, 0.25, 0.02);
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.6f, 1.6f);
        }
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.used.remove(player.getUUID());
        this.held.remove(player.getUUID());
        this.armed.remove(player.getUUID());
    }
}

