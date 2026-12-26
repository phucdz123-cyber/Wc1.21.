package dev.hungg.client;

import dev.hungg.Wildcards;
import dev.hungg.client.chaos.ChaosCards;
import dev.hungg.client.ui.ActiveCardsScreen;
import dev.hungg.client.ui.PickScreen;
import dev.hungg.client.ui.SandHud;
import dev.hungg.effect.EffectHooks;
import dev.hungg.network.PickStatePayload;
import dev.hungg.network.RevealPayload;
import dev.hungg.network.RunSyncPayload;
import dev.hungg.network.SandStatePayload;
import dev.hungg.network.ScreenStatePayload;
import dev.hungg.network.VoteStatePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseFireBlock;

public class WildcardsClient implements ClientModInitializer {
   private static boolean reportedBlocked;

   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(PickStatePayload.TYPE, (payload, ctx) -> ClientRun.onPickState(ctx.client(), payload));
      ClientPlayNetworking.registerGlobalReceiver(RunSyncPayload.TYPE, (payload, ctx) -> ClientRun.onSync(payload));
      ClientPlayNetworking.registerGlobalReceiver(VoteStatePayload.TYPE, (payload, ctx) -> ClientRun.onVotes(payload));
      ClientPlayNetworking.registerGlobalReceiver(RevealPayload.TYPE, (payload, ctx) -> ClientRun.onReveal(payload));
      ClientPlayNetworking.registerGlobalReceiver(SandStatePayload.TYPE, (payload, ctx) -> ClientSand.set(payload));
      HudElementRegistry.addLast(Wildcards.id("sand_hud"), SandHud::draw);
      ClientPlayConnectionEvents.JOIN.register((Join)(handler, sender, client) -> {
         ClientRun.reset();
         ClientSand.reset();
         reportedBlocked = false;
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         ClientRun.reset();
         ClientSand.reset();
      });
      AttackBlockCallback.EVENT
         .register(
            (AttackBlockCallback)(player, level, hand, pos, direction) -> (InteractionResult)(FistFire.active()
                  && level.getBlockState(pos).getBlock() instanceof BaseFireBlock
               ? InteractionResult.FAIL
               : InteractionResult.PASS)
         );
      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(entityType, renderer, helper, context) -> {
         if (renderer instanceof AvatarRenderer<?> avatar) {
            RenderLayerParent<AvatarRenderState, PlayerModel> parent = avatar;
            helper.register(new FistFireLayer(parent));
         }
      });
      SandKeys.register();
      ClientTickEvents.START_CLIENT_TICK.register(SandKeys::tick);
      ClientTickEvents.END_CLIENT_TICK.register(WildcardsClient::tick);
      WorldSeedField.register();
      ChaosCards.register();
      EffectHooks.clientSandEdible = () -> ClientRun.has("wildcards:pharaohs_curse");
      EffectHooks.clientParry = () -> ClientRun.has("wildcards:parry");
      EffectHooks.clientGlider = () -> ClientRun.has("wildcards:glider");
      EffectHooks.clientInfiniteStock = () -> ClientRun.has("wildcards:infinite_stock");
      EffectHooks.clientSpearChargeBlock = user -> user instanceof Player && ClientRun.has("wildcards:longinus");
      ScreenEvents.AFTER_INIT
         .register(
            (AfterInit)(client, screen, width, height) -> {
               if (screen instanceof PauseScreen && client.level != null) {
                  Screens.getWidgets(screen)
                     .add(
                        Button.builder(Component.translatable("wildcards.active.button"), b -> client.gui.setScreen(new ActiveCardsScreen(screen)))
                           .bounds(8, 8, 100, 20)
                           .build()
                     );
               }
            }
         );
      Wildcards.LOGGER.info("{} client initialized", "wildcards");
   }

   private static void tick(Minecraft client) {
      AutoJumpLock.tick(client);
      if (client.level != null && client.player != null) {
         ChaosCards.tick(client);
         Screen screen = client.gui.screen();
         if (screen == null && ClientRun.pick() != null) {
            client.gui.setScreen(new PickScreen());
         } else {
            boolean blocked = screen != null && !(screen instanceof PickScreen);
            if (blocked != reportedBlocked) {
               reportedBlocked = blocked;
               ClientPlayNetworking.send(new ScreenStatePayload(blocked));
            }
         }
      }
   }
}
