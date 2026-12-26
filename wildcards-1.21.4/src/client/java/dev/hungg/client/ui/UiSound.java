package dev.hungg.client.ui;

import dev.hungg.core.Rarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class UiSound {
   private UiSound() {
   }

   private static void play(SoundEvent sound, float pitch, float volume) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
   }

   public static void flip(int order) {
      play(SoundEvents.BOOK_PAGE_TURN, 0.85F + 0.14F * order, 0.7F);
   }

   public static void reveal(Rarity rarity) {
      switch (rarity) {
         case COMMON:
            play((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.2F, 0.5F);
            break;
         case UNCOMMON:
            play((SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0F, 0.6F);
            break;
         case RARE:
            play((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 1.3F, 0.6F);
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.6F);
            break;
         case EPIC:
            play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4F, 0.35F);
            play(SoundEvents.ENDER_EYE_LAUNCH, 0.8F, 0.6F);
            break;
         case LEGENDARY:
            play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.55F);
            play(SoundEvents.BEACON_ACTIVATE, 1.4F, 0.6F);
            play((SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), 1.2F, 0.4F);
      }
   }

   public static void click() {
      play((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 0.6F);
   }

   public static void chosen() {
      play(SoundEvents.PLAYER_LEVELUP, 1.4F, 0.4F);
   }

   public static void reroll() {
      play(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.1F, 0.7F);
   }
}
