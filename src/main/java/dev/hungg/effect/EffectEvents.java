/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents
 *  net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
 *  net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
 *  net.fabricmc.fabric.api.event.player.AttackBlockCallback
 *  net.fabricmc.fabric.api.event.player.AttackEntityCallback
 *  net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents
 *  net.fabricmc.fabric.api.event.player.UseBlockCallback
 *  net.fabricmc.fabric.api.event.player.UseEntityCallback
 *  net.fabricmc.fabric.api.event.player.UseItemCallback
 *  net.fabricmc.fabric.api.loot.v3.LootTableEvents
 *  net.minecraft.ChatFormatting
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.GlobalPos
 *  net.minecraft.core.Vec3i
 *  net.minecraft.network.chat.Component
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.server.level.ServerPlayer$RespawnConfig
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player$BedSleepingProblem
 *  net.minecraft.world.level.block.BaseFireBlock
 *  net.minecraft.world.level.block.Blocks
 */
package dev.hungg.effect;

import dev.hungg.effect.EffectManager;
import dev.hungg.state.WildcardsWorldState;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;

public final class EffectEvents {
    private EffectEvents() {
    }

    private static void run(Consumer<EffectManager> call) {
        EffectManager m = EffectManager.current();
        if (m != null) {
            call.accept(m);
        }
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> EffectManager.start(server, WildcardsWorldState.get(server).run()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> EffectManager.stop());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) {
                EffectEvents.run(EffectManager::rebuild);
            }
        });
        ServerPlayerEvents.JOIN.register(player -> EffectEvents.run(m -> m.onPlayerReady(player)));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> EffectEvents.run(m -> m.onPlayerReady(newPlayer)));
        ServerTickEvents.END_SERVER_TICK.register(server -> EffectEvents.run(EffectManager::tick));
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> EffectEvents.run(m -> m.modifyDrops(context, drops)));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> EffectEvents.run(m -> m.onEntityLoad(entity)));
        UseItemCallback.EVENT.register((player, level, hand) -> {
            EffectManager m = EffectManager.current();
            if (m != null && player instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)player;
                if (!m.allowUse(sp, sp.getItemInHand(hand))) {
                    return InteractionResult.FAIL;
                }
                m.onItemUsed(sp, hand);
            }
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ServerPlayer sp;
            EffectManager m = EffectManager.current();
            if (m == null || !(player instanceof ServerPlayer) || (sp = (ServerPlayer)player).isSpectator()) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel) {
                ServerLevel sl = (ServerLevel)level;
                m.onBlockTouched(sp, sl, hit.getBlockPos(), hit.getDirection());
            }
            if (!m.hasFlag("no_crafting_table")) {
                return InteractionResult.PASS;
            }
            if (!level.getBlockState(hit.getBlockPos()).is((Object)Blocks.CRAFTING_TABLE)) {
                return InteractionResult.PASS;
            }
            sp.sendSystemMessage((Component)Component.translatable((String)"wildcards.no_crafting_table").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            ServerPlayer sp;
            EffectManager fm = EffectManager.current();
            if (fm != null && player instanceof ServerPlayer && fm.hasFlag("flaming_touch") && level.getBlockState(pos).getBlock() instanceof BaseFireBlock) {
                return InteractionResult.FAIL;
            }
            if (player instanceof ServerPlayer && !(sp = (ServerPlayer)player).isSpectator() && level instanceof ServerLevel) {
                ServerLevel sl = (ServerLevel)level;
                EffectEvents.run(m -> m.onBlockTouched(sp, sl, pos, direction));
            }
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)player;
                if (level instanceof ServerLevel) {
                    ServerLevel sl = (ServerLevel)level;
                    EffectEvents.run(m -> m.onBlockBroken(sp, sl, pos, state));
                }
            }
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            ServerPlayer sp;
            EffectManager m = EffectManager.current();
            if (m != null && player instanceof ServerPlayer && !(sp = (ServerPlayer)player).isSpectator() && m.useOnEntity(sp, hand, entity)) {
                return InteractionResult.SUCCESS_SERVER;
            }
            return InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (player instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)player;
                EffectEvents.run(m -> m.onAttack(sp, entity));
            }
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            ServerPlayer sp;
            EffectManager m;
            block3: {
                block2: {
                    m = EffectManager.current();
                    if (m == null || !(player instanceof ServerPlayer)) break block2;
                    sp = (ServerPlayer)player;
                    if (level instanceof ServerLevel) break block3;
                }
                return true;
            }
            ServerLevel sl = (ServerLevel)level;
            return m.allowBreak(sp, sl, pos, state);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> EffectEvents.run(m -> {
            m.onDeath(entity, source);
            Entity patt0$temp = source.getEntity();
            if (patt0$temp instanceof ServerPlayer) {
                ServerPlayer killer = (ServerPlayer)patt0$temp;
                m.onKill(killer, entity);
            }
        }));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> EffectEvents.run(m -> {
            Entity patt0$temp;
            if (entity instanceof ServerPlayer) {
                ServerPlayer victim = (ServerPlayer)entity;
                m.onPlayerHurt(victim, damageTaken);
            }
            if ((patt0$temp = source.getEntity()) instanceof ServerPlayer) {
                ServerPlayer attacker = (ServerPlayer)patt0$temp;
                m.onDamageDealt(attacker, entity, source, damageTaken);
            }
        }));
        EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) -> {
            EffectManager m = EffectManager.current();
            if (m == null || !m.hasFlag("bed_lock") || !(player instanceof ServerPlayer)) {
                return null;
            }
            ServerPlayer sleeper = (ServerPlayer)player;
            return EffectEvents.bedLockProblem(m, sleeper, pos);
        });
        EntitySleepEvents.START_SLEEPING.register((entity, pos) -> {
            if (entity instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)entity;
                EffectEvents.run(m -> m.onSleep(sp, true));
            }
        });
        EntitySleepEvents.STOP_SLEEPING.register((entity, pos) -> {
            if (entity instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)entity;
                EffectEvents.run(m -> m.onSleep(sp, false));
            }
        });
    }

    private static Player.BedSleepingProblem bedLockProblem(EffectManager m, ServerPlayer sleeper, BlockPos pos) {
        for (ServerPlayer owner : m.server().getPlayerList().getPlayers()) {
            GlobalPos at;
            ServerPlayer.RespawnConfig config;
            if (owner == sleeper || (config = owner.getRespawnConfig()) == null || !(at = config.respawnData().globalPos()).dimension().equals(sleeper.level().dimension()) || at.pos().distManhattan((Vec3i)pos) > 1) continue;
            return new Player.BedSleepingProblem((Component)Component.translatable((String)"wildcards.bed_lock", (Object[])new Object[]{owner.getName()}));
        }
        return null;
    }
}

