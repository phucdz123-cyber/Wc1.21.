package dev.hungg.client.chaos;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class OutOfSight extends ChaosCard {
   private static final int SWITCH_TICKS = 1200;
   private int ticks;
   private boolean hideHealth = true;

   OutOfSight() {
      super("out_of_sight");
   }

   @Override
   protected void tick(Minecraft mc) {
      if (++this.ticks >= 1200) {
         this.ticks = 0;
         this.hideHealth = !this.hideHealth;
      }
   }

   @Override
   protected void idle() {
      this.ticks = 0;
      this.hideHealth = true;
   }

   @Override
   protected List<Identifier> replaces() {
      return List.of(VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR);
   }

   @Override
   protected void render(Identifier part, GuiGraphicsExtractor g, DeltaTracker delta, HudElement original) {
      boolean hidden = part.equals(this.hideHealth ? VanillaHudElements.HEALTH_BAR : VanillaHudElements.FOOD_BAR);
      if (!hidden) {
         original.extractRenderState(g, delta);
      }
   }

   public boolean healthHidden() {
      return this.hideHealth;
   }

   public void forceSwitch() {
      this.ticks = 0;
      this.hideHealth = !this.hideHealth;
   }
}
