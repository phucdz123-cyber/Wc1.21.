package dev.hungg.client.chaos;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class Gps extends ChaosCard {
   Gps() {
      super("gps");
   }

   @Override
   protected boolean hasOverlay() {
      return true;
   }

   @Override
   protected void overlay(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null) {
         BlockPos pos = mc.player.blockPosition();
         Component biome = mc.level
            .getBiome(pos)
            .unwrapKey()
            .map(key -> Component.translatable(key.identifier().toLanguageKey("biome")))
            .orElse(Component.literal("?"));
         Component[] lines = new Component[]{
            Component.translatable("wildcards.gps.coords", new Object[]{pos.getX(), pos.getY(), pos.getZ()}),
            Component.translatable("wildcards.gps.facing", new Object[]{Component.translatable("wildcards.gps.dir." + mc.player.getDirection().getName())}),
            Component.translatable("wildcards.gps.biome", new Object[]{biome})
         };
         int width = 0;

         for (Component line : lines) {
            width = Math.max(width, mc.font.width(line));
         }

         g.fill(2, 2, width + 8, 6 + lines.length * 10, 1610612736);

         for (int i = 0; i < lines.length; i++) {
            g.text(mc.font, lines[i], 5, 5 + i * 10, -1, true);
         }
      }
   }
}
