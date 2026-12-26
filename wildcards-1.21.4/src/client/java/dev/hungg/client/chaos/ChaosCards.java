package dev.hungg.client.chaos;

import dev.hungg.Wildcards;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class ChaosCards {
   public static final NervousCursor NERVOUS_CURSOR = new NervousCursor();
   public static final AGuest A_GUEST = new AGuest();
   public static final MislabeledHotbar MISLABELED_HOTBAR = new MislabeledHotbar();
   public static final AustraliaMode AUSTRALIA_MODE = new AustraliaMode();
   public static final EnchantingGrammar ENCHANTING_GRAMMAR = new EnchantingGrammar();
   public static final OutOfSight OUT_OF_SIGHT = new OutOfSight();
   private static final List<ChaosCard> ALL = List.of(
      NERVOUS_CURSOR,
      A_GUEST,
      MISLABELED_HOTBAR,
      AUSTRALIA_MODE,
      new DeceptiveMenu(),
      new DvdScreensaver(),
      new WanderingCrosshair(),
      OUT_OF_SIGHT,
      ENCHANTING_GRAMMAR,
      new NoF3(),
      new Gps(),
      new DangerSense()
   );

   private ChaosCards() {
   }

   public static void register() {
      for (ChaosCard card : ALL) {
         for (Identifier part : card.replaces()) {
            HudElementRegistry.replaceElement(part, original -> (g, delta) -> {
               if (card.active()) {
                  card.render(part, g, delta, original);
               } else {
                  original.extractRenderState(g, delta);
               }
            });
         }

         if (card.hasOverlay()) {
            HudElementRegistry.addLast(Wildcards.id(card.id()), (g, delta) -> {
               if (card.active()) {
                  card.overlay(g);
               }
            });
         }
      }
   }

   public static void tick(Minecraft mc) {
      for (ChaosCard card : ALL) {
         if (card.active()) {
            card.tick(mc);
         } else {
            card.idle();
         }
      }
   }
}
