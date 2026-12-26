package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;

public final class PortableEnderChestEffect extends Effect implements Hooks.EmptyHandUse {
   private PortableEnderChestEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new PortableEnderChestEffect(key);
   }

   @Override
   public boolean emptyHandUse(EffectContext ctx, ServerPlayer player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()) {
         return false;
      } else if (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty() && player.containerMenu == player.inventoryMenu) {
         PlayerEnderChestContainer chest = player.getEnderChestInventory();
         player.openMenu(
            new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, chest), Component.translatable("container.enderchest"))
         );
         player.awardStat(Stats.OPEN_ENDERCHEST);
         player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_CHEST_OPEN, SoundSource.PLAYERS, 0.6F, 1.0F);
         return true;
      } else {
         return false;
      }
   }
}
