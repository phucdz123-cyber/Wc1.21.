package dev.hungg.client.ui;

import dev.hungg.client.ClientSand;
import dev.hungg.client.SandKeys;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class SandHud {
   private static final int[] ORDER = new int[]{2, 0, 1};

   private SandHud() {
   }

   public static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      if (ClientSand.active() && mc.player != null) {
         int sand = ClientSand.sand();
         int y = g.guiHeight() - 20;
         int x = g.guiWidth() / 2 + 91 + 8 + (mc.options.mainHand().get() == HumanoidArm.LEFT ? 30 : 0);
         String number = Integer.toString(sand);
         int numberWidth = Math.max(mc.font.width("0000"), mc.font.width(number));
         int abilitiesX = x + 16 + 3 + numberWidth + 6;
         int endX = abilitiesX + 48 + 8;
         g.fill(x - 3, y - 3, endX + 3, y + 19, 1711276032);
         g.item(new ItemStack(Items.SAND), x, y);
         g.text(mc.font, number, x + 19, y + 4, tierColor(sand), true);
         int charging = ClientSand.charging();

         for (int slot = 0; slot < 3; slot++) {
            int ability = ORDER[slot];
            int ix = abilitiesX + slot * 20;
            boolean isCharging = charging == ability;
            if (isCharging) {
               float pulse = 0.5F + 0.5F * (float)Math.sin(Util.getMillis() / 90.0);
               g.fill(ix - 2, y - 2, ix + 18, y + 18, (int)(140.0F + 100.0F * pulse) << 24 | 16760896);
            }

            icon(g, ability, ix, y);
            boolean enough = sand >= ClientSand.cost(ability);
            if (!enough && !isCharging) {
               g.fill(ix, y, ix + 16, y + 16, -1609560048);
            }

            if (isCharging) {
               g.centeredText(mc.font, Component.literal(Integer.toString(ClientSand.chargeSeconds())), ix + 8, y + 4, -1);
            } else if (ClientSand.cooldownShare(ability) > 0.0F) {
               int covered = (int)Math.ceil(16.0F * ClientSand.cooldownShare(ability));
               g.fill(ix, y + 16 - covered, ix + 16, y + 16, -1341124592);
               g.centeredText(mc.font, Component.literal(Integer.toString(ClientSand.cooldownSeconds(ability))), ix + 8, y + 4, -1);
            }

            keyLabel(g, mc, SandKeys.ALL[ability], ix, y);
         }
      }
   }

   private static int tierColor(int sand) {
      if (sand >= 150) {
         return -43691;
      } else if (sand > 100) {
         return -21965;
      } else {
         return sand > 50 ? -7851 : -1;
      }
   }

   private static void icon(GuiGraphicsExtractor g, int ability, int x, int y) {
      switch (ability) {
         case 0:
            float scale = 0.385F;
            float stepX = 13.76F * scale;
            float stepY = 5.2F;
            ItemStack sand = new ItemStack(Items.SAND);

            for (int row = 0; row < 3; row++) {
               int blocks = 3 - row;
               float left = (3 - blocks) * stepX / 2.0F - 0.43F;

               for (int i = 0; i < blocks; i++) {
                  smallItem(g, sand, x + left + i * stepX, y + row * stepY - 0.28F, scale);
               }
            }
            break;
         case 1:
            g.item(new ItemStack(Items.SANDSTONE), x, y);
            smallItem(g, new ItemStack(Items.SKELETON_SKULL), x + 4, y + 4, 0.5F);
            break;
         default:
            smallItem(g, new ItemStack(Items.SAND), x + 4, y + 4, 0.5F);
      }
   }

   private static void smallItem(GuiGraphicsExtractor g, ItemStack stack, float x, float y, float scale) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);
      g.item(stack, 0, 0);
      g.pose().popMatrix();
   }

   private static void keyLabel(GuiGraphicsExtractor g, Minecraft mc, KeyMapping key, int x, int y) {
      g.pose().pushMatrix();
      g.pose().translate(x + 9, y + 9);
      g.pose().scale(0.7F, 0.7F);
      g.text(mc.font, key.getTranslatedKeyMessage(), 0, 0, -1, true);
      g.pose().popMatrix();
   }
}
