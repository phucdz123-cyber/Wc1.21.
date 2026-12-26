package dev.hungg.effect;

import dev.hungg.state.WildcardsWorldState;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents.AllowSleeping;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents.StartSleeping;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents.StopSleeping;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AfterRespawn;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.Join;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.EndDataPackReload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents.ModifyDrops;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayer.RespawnConfig;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;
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
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> EffectManager.start(server, WildcardsWorldState.get(server).run()));
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> EffectManager.stop());
      ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((EndDataPackReload)(server, resources, success) -> {
         if (success) {
            run(EffectManager::rebuild);
         }
      });
      ServerPlayerEvents.JOIN.register((Join)player -> run(m -> m.onPlayerReady(player)));
      ServerPlayerEvents.AFTER_RESPAWN.register((AfterRespawn)(oldPlayer, newPlayer, alive) -> run(m -> m.onPlayerReady(newPlayer)));
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> run(EffectManager::tick));
      LootTableEvents.MODIFY_DROPS.register((ModifyDrops)(table, context, drops) -> run(m -> m.modifyDrops(context, drops)));
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> run(m -> m.onEntityLoad(entity)));
      UseItemCallback.EVENT.register((UseItemCallback)(player, level, hand) -> {
         EffectManager m = EffectManager.current();
         if (m != null && player instanceof ServerPlayer sp) {
            if (!m.allowUse(sp, sp.getItemInHand(hand))) {
               return InteractionResult.FAIL;
            }

            m.onItemUsed(sp, hand);
         }

         return InteractionResult.PASS;
      });
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> {
         EffectManager m = EffectManager.current();
         if (m != null && player instanceof ServerPlayer sp && !sp.isSpectator()) {
            if (level instanceof ServerLevel sl) {
               m.onBlockTouched(sp, sl, hit.getBlockPos(), hit.getDirection());
            }

            if (!m.hasFlag("no_crafting_table")) {
               return InteractionResult.PASS;
            }

            if (!level.getBlockState(hit.getBlockPos()).is(Blocks.CRAFTING_TABLE)) {
               return InteractionResult.PASS;
            }

            sp.sendSystemMessage(Component.translatable("wildcards.no_crafting_table").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
         } else {
            return InteractionResult.PASS;
         }
      });
      AttackBlockCallback.EVENT.register((AttackBlockCallback)(player, level, hand, pos, direction) -> {
         EffectManager fm = EffectManager.current();
         if (fm != null && player instanceof ServerPlayer && fm.hasFlag("flaming_touch") && level.getBlockState(pos).getBlock() instanceof BaseFireBlock) {
            return InteractionResult.FAIL;
         }

         if (player instanceof ServerPlayer sp && !sp.isSpectator() && level instanceof ServerLevel sl) {
            run(m -> m.onBlockTouched(sp, sl, pos, direction));
         }

         return InteractionResult.PASS;
      });
      PlayerBlockBreakEvents.AFTER.register((After)(level, player, pos, state, blockEntity) -> {
         if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            run(m -> m.onBlockBroken(sp, sl, pos, state));
         }
      });
      UseEntityCallback.EVENT
         .register(
            (UseEntityCallback)(player, level, hand, entity, hit) -> {
               EffectManager m = EffectManager.current();
               return (InteractionResult)(m != null && player instanceof ServerPlayer sp && !sp.isSpectator() && m.useOnEntity(sp, hand, entity)
                  ? InteractionResult.SUCCESS_SERVER
                  : InteractionResult.PASS);
            }
         );
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         if (player instanceof ServerPlayer sp) {
            run(m -> m.onAttack(sp, entity));
         }

         return InteractionResult.PASS;
      });
      PlayerBlockBreakEvents.BEFORE.register((Before)(level, player, pos, state, blockEntity) -> {
         EffectManager m = EffectManager.current();
         return m != null && player instanceof ServerPlayer sp && level instanceof ServerLevel sl ? m.allowBreak(sp, sl, pos, state) : true;
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> run(m -> {
         m.onDeath(entity, source);
         if (source.getEntity() instanceof ServerPlayer killer) {
            m.onKill(killer, entity);
         }
      }));
      ServerLivingEntityEvents.AFTER_DAMAGE.register((AfterDamage)(entity, source, baseDamage, damageTaken, blocked) -> run(m -> {
         if (entity instanceof ServerPlayer victim) {
            m.onPlayerHurt(victim, damageTaken);
         }

         if (source.getEntity() instanceof ServerPlayer attacker) {
            m.onDamageDealt(attacker, entity, source, damageTaken);
         }
      }));
      EntitySleepEvents.ALLOW_SLEEPING.register((AllowSleeping)(player, pos) -> {
         EffectManager m = EffectManager.current();
         return m != null && m.hasFlag("bed_lock") && player instanceof ServerPlayer sleeper ? bedLockProblem(m, sleeper, pos) : null;
      });
      EntitySleepEvents.START_SLEEPING.register((StartSleeping)(entity, pos) -> {
         if (entity instanceof ServerPlayer sp) {
            run(m -> m.onSleep(sp, true));
         }
      });
      EntitySleepEvents.STOP_SLEEPING.register((StopSleeping)(entity, pos) -> {
         if (entity instanceof ServerPlayer sp) {
            run(m -> m.onSleep(sp, false));
         }
      });
   }

   private static BedSleepingProblem bedLockProblem(EffectManager m, ServerPlayer sleeper, BlockPos pos) {
      for (ServerPlayer owner : m.server().getPlayerList().getPlayers()) {
         if (owner != sleeper) {
            RespawnConfig config = owner.getRespawnConfig();
            if (config != null) {
               GlobalPos at = config.respawnData().globalPos();
               if (at.dimension().equals(sleeper.level().dimension()) && at.pos().distManhattan(pos) <= 1) {
                  return new BedSleepingProblem(Component.translatable("wildcards.bed_lock", new Object[]{owner.getName()}));
               }
            }
         }
      }

      return null;
   }
}
