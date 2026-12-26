package dev.hungg.trigger;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class RunCompletion {
   private RunCompletion() {
   }

   public static void celebrate(ServerPlayer player) {
      player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 100, 40));
      player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("wildcards.complete.subtitle").withStyle(ChatFormatting.YELLOW)));
      player.connection
         .send(
            new ClientboundSetTitleTextPacket(
               Component.translatable("wildcards.complete.title").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
            )
         );
      ServerLevel level = player.level();
      BlockPos pos = player.blockPosition();
      level.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
      level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
      level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.0F, 0.9F);
      level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.0F, 1.3F);
   }
}
