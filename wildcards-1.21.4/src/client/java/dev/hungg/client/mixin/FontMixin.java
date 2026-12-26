package dev.hungg.client.mixin;

import dev.hungg.client.UiChaos;
import dev.hungg.client.chaos.ChaosCards;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Font.class)
public abstract class FontMixin {
   @ModifyVariable(method = "getGlyphSource", at = @At("HEAD"), argsOnly = true)
   private FontDescription wildcards$galactic(FontDescription description) {
      return ChaosCards.ENCHANTING_GRAMMAR.scrambled() && FontDescription.DEFAULT.equals(description) && !UiChaos.exempt() ? UiChaos.GALACTIC : description;
   }
}
