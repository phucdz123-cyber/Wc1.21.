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
 *  net.minecraft.world.level.block.Blocks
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class SlimeLauncherEffect
extends Effect
implements Hooks.Ticking {
    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;
    private final double height;
    private final double speed;
    private final int cooldownTicks;
    private final Set<UUID> held = new HashSet<UUID>();
    private final Map<UUID, Long> readyAt = new HashMap<UUID, Long>();
    private final Map<UUID, Long> flying = new HashMap<UUID, Long>();

    private SlimeLauncherEffect(String key, double height, int cooldownTicks) {
        super(key);
        this.height = height;
        this.speed = SlimeLauncherEffect.speedFor(height);
        this.cooldownTicks = cooldownTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new SlimeLauncherEffect(key, f.number("height", 15.0, 1.0, 60.0), (int)Math.round(f.number("cooldown_seconds", 1.0, 0.0, 60.0) * 20.0));
    }

    public static double speedFor(double height) {
        double low = 0.1;
        double high = 6.0;
        for (int i = 0; i < 40; ++i) {
            double mid = (low + high) / 2.0;
            if (SlimeLauncherEffect.peak(mid) < height) {
                low = mid;
                continue;
            }
            high = mid;
        }
        return (low + high) / 2.0;
    }

    public static double peak(double speed) {
        double y = 0.0;
        double v = speed;
        while (v > 0.0) {
            y += v;
            v = (v - 0.08) * 0.98;
        }
        return y;
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        for (ServerPlayer player : ctx.players()) {
            boolean pressed;
            UUID id = player.getUUID();
            boolean shift = player.getLastClientInput().shift();
            boolean bl = pressed = shift && !this.held.contains(id);
            if (shift) {
                this.held.add(id);
            } else {
                this.held.remove(id);
            }
            Long launched = this.flying.get(id);
            if (launched != null) {
                if (!player.isAlive() || now - launched > 3L && (player.onGround() || player.isInWater() || player.getAbilities().flying)) {
                    this.flying.remove(id);
                } else {
                    player.fallDistance = 0.0;
                }
            }
            if (!pressed || !player.isAlive() || player.isSpectator() || !player.onGround() || player.isPassenger() || !player.level().getBlockState(player.getOnPos()).is((Object)Blocks.SLIME_BLOCK) || this.readyAt.getOrDefault(id, 0L) > now) continue;
            this.launch(player, now);
        }
    }

    private void launch(ServerPlayer player, long now) {
        UUID id = player.getUUID();
        this.readyAt.put(id, now + (long)this.cooldownTicks);
        this.flying.put(id, now);
        player.fallDistance = 0.0;
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, this.speed, v.z);
        player.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)player));
        ServerLevel serverLevel = player.level();
        if (serverLevel instanceof ServerLevel) {
            ServerLevel level = serverLevel;
            level.sendParticles((ParticleOptions)ParticleTypes.ITEM_SLIME, player.getX(), player.getY() + 0.1, player.getZ(), 16, 0.35, 0.05, 0.35, 0.05);
            level.playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.0f, 0.7f);
            level.playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 0.8f);
        }
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        UUID id = player.getUUID();
        this.held.remove(id);
        this.readyAt.remove(id);
        this.flying.remove(id);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.height));
    }
}

