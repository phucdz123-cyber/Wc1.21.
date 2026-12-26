package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.Wildcards;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class CurseOf36Effect extends Effect implements Hooks.Ticking {
   public static final ResourceKey<DamageType> CURSE = ResourceKey.create(Registries.DAMAGE_TYPE, Wildcards.id("curse_of_36"));
   private static final int SOUND_LAYERS = 2;
   private final int count;
   private final int delayTicks;
   private final Map<UUID, Long> doomed = new HashMap<>();
   private Holder<SoundEvent> boom;

   private CurseOf36Effect(String key, int count, int delayTicks) {
      super(key);
      this.count = count;
      this.delayTicks = delayTicks;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new CurseOf36Effect(key, f.integer("count", 36, 2, 99), (int)Math.round(f.number("delay_seconds", 2.0, 0.25, 60.0) * 20.0));
   }

   static boolean hasStackOf(ServerPlayer player, int count) {
      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (inventory.getItem(i).getCount() == count && !inventory.getItem(i).isEmpty()) {
            return true;
         }
      }

      ItemStack offhand = player.getOffhandItem();
      if (!offhand.isEmpty() && offhand.getCount() == count) {
         return true;
      }

      ItemStack carried = player.containerMenu.getCarried();
      return !carried.isEmpty() && carried.getCount() == count;
   }

   public static DamageSource curseSource(ServerLevel level) {
      return level.registryAccess()
         .lookupOrThrow(Registries.DAMAGE_TYPE)
         .get(CURSE)
         .<DamageSource>map(DamageSource::new)
         .orElseGet(() -> level.damageSources().genericKill());
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();
      if (now % 4L == 0L) {
         for (ServerPlayer player : ctx.players()) {
            UUID id = player.getUUID();
            if (player.isAlive() && !player.isCreative() && !player.isSpectator()) {
               Long dies = this.doomed.get(id);
               if (dies == null) {
                  if (hasStackOf(player, this.count)) {
                     this.curse(player, now);
                  }
               } else if (now >= dies) {
                  this.doomed.remove(id);
                  this.kill(player);
               }
            } else {
               this.doomed.remove(id);
            }
         }
      }
   }

   private void curse(ServerPlayer player, long now) {
      this.doomed.put(player.getUUID(), now + this.delayTicks);
      player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, this.delayTicks + 20, 0, false, false, false));
      if (this.boom == null) {
         this.boom = Holder.direct(SoundEvent.createVariableRangeEvent(Wildcards.id("vine_boom")));
      }

      for (int layer = 0; layer < 2; layer++) {
         player.connection
            .send(
               new ClientboundSoundPacket(this.boom, SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), 1.0F, 1.0F, player.getRandom().nextLong())
            );
      }

      player.connection.send(new ClientboundSetTitlesAnimationPacket(0, Math.max(10, this.delayTicks), 5));
      player.connection.send(new ClientboundSetSubtitleTextPacket(Component.empty()));
      player.connection
         .send(
            new ClientboundSetTitleTextPacket(
               Component.literal("CURSE OF " + this.count).withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD})
            )
         );
   }

   private void kill(ServerPlayer player) {
      ServerLevel level = player.level();
      player.hurtServer(level, curseSource(level), 1000.0F);
      if (player.isAlive()) {
         player.kill(level);
      }
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      this.doomed.remove(player.getUUID());
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.count));
   }
}
