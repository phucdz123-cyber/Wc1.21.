/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Holder
 *  net.minecraft.core.Position
 *  net.minecraft.core.particles.BlockParticleOption
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket
 *  net.minecraft.network.protocol.game.ClientboundSoundPacket
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.item.FallingBlockEntity
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import dev.hungg.Wildcards;
import dev.hungg.mixin.FallingBlockEntityAccessor;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Position;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class SandVisuals {
    private SandVisuals() {
    }

    private static BlockParticleOption sand() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
    }

    static Vec3 mouth(ServerPlayer player) {
        return player.getEyePosition().add(0.0, -0.22, 0.0).add(player.getLookAngle().scale(0.3));
    }

    static void spewShell(ServerLevel level, Vec3 mouth, Vec3 look, double angleDegrees, double distance, boolean last) {
        int i;
        Vec3 side = Math.abs(look.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 up = side.cross(look).normalize();
        double half = Math.toRadians(angleDegrees / 2.0);
        int points = Math.max(8, (int)(4.0 * distance * distance));
        for (i = 0; i < points; ++i) {
            double t = ((double)i + 0.5) / (double)points;
            double angle = Math.acos(1.0 - t * (1.0 - Math.cos(half)));
            Vec3 dir = SandVisuals.direction(look, side, up, angle, (double)i * 2.399963);
            Vec3 at = mouth.add(dir.scale(distance));
            level.sendParticles((ParticleOptions)SandVisuals.sand(), at.x, at.y, at.z, 0, dir.x, dir.y, dir.z, 0.05);
        }
        if (last) {
            for (i = 0; i < 28; ++i) {
                Vec3 dir = SandVisuals.direction(look, side, up, half, (double)i * Math.PI * 2.0 / 28.0);
                Vec3 at = mouth.add(dir.scale(distance));
                level.sendParticles((ParticleOptions)SandVisuals.sand(), at.x, at.y, at.z, 0, dir.x, dir.y, dir.z, 0.03);
            }
        }
    }

    private static Vec3 direction(Vec3 look, Vec3 side, Vec3 up, double angle, double around) {
        return look.scale(Math.cos(angle)).add(side.scale(Math.sin(angle) * Math.cos(around))).add(up.scale(Math.sin(angle) * Math.sin(around)));
    }

    static void spewStart(ServerLevel level, ServerPlayer player, Vec3 mouth, Vec3 look) {
        level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, mouth.x + look.x * 0.2, mouth.y, mouth.z + look.z * 0.2, 6, 0.2, 0.15, 0.2, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.0f, 0.6f);
        level.playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    static void bulletFired(ServerLevel level, ServerPlayer player) {
        level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.7f, 1.8f);
    }

    static void bulletStep(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        double length = line.length();
        Vec3 dir = length < 1.0E-4 ? Vec3.ZERO : line.scale(1.0 / length);
        for (double d = 0.0; d <= length; d += 0.5) {
            Vec3 at = from.add(dir.scale(d));
            level.sendParticles((ParticleOptions)SandVisuals.sand(), at.x, at.y, at.z, 0, 0.0, 0.0, 0.0, 0.0);
        }
    }

    static void bulletImpact(ServerLevel level, Vec3 at, boolean hit) {
        level.sendParticles((ParticleOptions)SandVisuals.sand(), at.x, at.y, at.z, hit ? 14 : 6, 0.12, 0.12, 0.12, 0.08);
        level.playSound(null, BlockPos.containing((Position)at), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 0.8f, hit ? 1.4f : 1.0f);
    }

    static void charge(ServerLevel level, ServerPlayer player, int ticksIntoCharge, int totalTicks) {
        double progress = totalTicks <= 0 ? 1.0 : Math.min(1.0, (double)ticksIntoCharge / (double)totalTicks);
        double radius = 2.8 - progress * 1.6;
        double spin = (double)ticksIntoCharge * 0.5;
        int streams = totalTicks > 20 ? 6 : 3;
        for (int i = 0; i < streams; ++i) {
            double angle = spin + (double)i * Math.PI * 2.0 / (double)streams;
            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;
            double y = player.getY() + 0.2 + (double)(i % 3) * 0.6;
            level.sendParticles((ParticleOptions)SandVisuals.sand(), x, y, z, 0, (player.getX() - x) * 0.2, (player.getY() + 1.0 - y) * 0.2, (player.getZ() - z) * 0.2, 1.0);
        }
        if (ticksIntoCharge % 8 == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.SAND_STEP, SoundSource.PLAYERS, 1.0f, 0.5f + (float)progress);
        }
    }

    static void storm(ServerLevel level, Vec3 center, double radius, boolean loud) {
        level.sendParticles((ParticleOptions)SandVisuals.sand(), center.x, center.y + 1.0, center.z, 260, radius * 0.4, 1.0, radius * 0.4, 0.35);
        for (double ring = 1.5; ring <= radius; ring += 1.5) {
            int points = (int)(ring * 8.0);
            for (int i = 0; i < points; ++i) {
                double angle = (double)i * Math.PI * 2.0 / (double)points;
                double dx = Math.cos(angle);
                double dz = Math.sin(angle);
                level.sendParticles((ParticleOptions)SandVisuals.sand(), center.x + dx * ring, center.y + 0.3, center.z + dz * ring, 0, dx, 0.25, dz, 0.5);
            }
        }
        level.sendParticles((ParticleOptions)ParticleTypes.POOF, center.x, center.y + 0.5, center.z, 30, radius * 0.3, 0.3, radius * 0.3, 0.08);
        level.playSound(null, BlockPos.containing((Position)center), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, loud ? 1.2f : 0.7f, 0.6f);
        level.playSound(null, BlockPos.containing((Position)center), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.5f, 0.5f);
        SandVisuals.flyingSand(level, center, radius);
    }

    static void flyingSand(ServerLevel level, Vec3 center, double radius) {
        SandVisuals.flyingBlocks(level, center, radius, Blocks.SAND.defaultBlockState(), 36);
    }

    static void flyingBlocks(ServerLevel level, Vec3 center, double radius, BlockState state, int count) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < count; ++i) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double out = (0.15 + random.nextDouble() * 0.35) * (radius / 6.0);
            FallingBlockEntity block = FallingBlockEntityAccessor.wildcards$create((Level)level, center.x, center.y + 0.5, center.z, state);
            block.dropItem = false;
            ((FallingBlockEntityAccessor)block).wildcards$setCancelDrop(true);
            block.setDeltaMovement(Math.cos(angle) * out, 0.55 + random.nextDouble() * 0.5, Math.sin(angle) * out);
            level.addFreshEntity((Entity)block);
        }
    }

    static void pharaohSound(ServerLevel level, Vec3 at) {
        Holder sound = Holder.direct((Object)SoundEvent.createVariableRangeEvent((Identifier)Wildcards.id("pharaohs_curse")));
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(at) > 2304.0) continue;
            player.connection.send((Packet)new ClientboundSoundPacket(sound, SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), 1.0f, 1.0f, player.getRandom().nextLong()));
        }
    }

    static void launch(Entity entity, Vec3 from, double up, double outward) {
        Vec3 away = entity.position().subtract(from);
        Vec3 flat = new Vec3(away.x, 0.0, away.z);
        Vec3 dir = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
        Vec3 now = entity.getDeltaMovement();
        entity.setDeltaMovement(now.x + dir.x * outward, Math.max(now.y, 0.0) + up, now.z + dir.z * outward);
        if (entity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)entity;
            player.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)player));
        }
    }

    static void push(Entity entity, Vec3 from, double strength) {
        Vec3 away = entity.position().subtract(from);
        Vec3 flat = new Vec3(away.x, 0.0, away.z);
        Vec3 dir = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
        entity.push(dir.x * strength, 0.3, dir.z * strength);
        if (entity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)entity;
            player.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)player));
        }
    }
}

