/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.KeyMapping
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.network.chat.Component
 *  net.minecraft.util.Util
 *  net.minecraft.world.entity.HumanoidArm
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 */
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
import net.minecraft.world.level.ItemLike;

public final class SandHud {
    private static final int[] ORDER = new int[]{2, 0, 1};

    private SandHud() {
    }

    public static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientSand.active() || mc.player == null) {
            return;
        }
        int sand = ClientSand.sand();
        int y = g.guiHeight() - 20;
        int x = g.guiWidth() / 2 + 91 + 8 + (mc.options.mainHand().get() == HumanoidArm.LEFT ? 30 : 0);
        String number = Integer.toString(sand);
        int numberWidth = Math.max(mc.font.width("0000"), mc.font.width(number));
        int abilitiesX = x + 16 + 3 + numberWidth + 6;
        int endX = abilitiesX + 48 + 8;
        g.fill(x - 3, y - 3, endX + 3, y + 19, 0x66000000);
        g.item(new ItemStack((ItemLike)Items.SAND), x, y);
        g.text(mc.font, number, x + 19, y + 4, SandHud.tierColor(sand), true);
        int charging = ClientSand.charging();
        for (int slot = 0; slot < 3; ++slot) {
            boolean enough;
            boolean isCharging;
            int ability = ORDER[slot];
            int ix = abilitiesX + slot * 20;
            boolean bl = isCharging = charging == ability;
            if (isCharging) {
                float pulse = 0.5f + 0.5f * (float)Math.sin((double)Util.getMillis() / 90.0);
                g.fill(ix - 2, y - 2, ix + 18, y + 18, (int)(140.0f + 100.0f * pulse) << 24 | 0xFFC040);
            }
            SandHud.icon(g, ability, ix, y);
            boolean bl2 = enough = sand >= ClientSand.cost(ability);
            if (!enough && !isCharging) {
                g.fill(ix, y, ix + 16, y + 16, -1609560048);
            }
            if (isCharging) {
                g.centeredText(mc.font, (Component)Component.literal((String)Integer.toString(ClientSand.chargeSeconds())), ix + 8, y + 4, -1);
            } else if (ClientSand.cooldownShare(ability) > 0.0f) {
                int covered = (int)Math.ceil(16.0f * ClientSand.cooldownShare(ability));
                g.fill(ix, y + 16 - covered, ix + 16, y + 16, -1341124592);
                g.centeredText(mc.font, (Component)Component.literal((String)Integer.toString(ClientSand.cooldownSeconds(ability))), ix + 8, y + 4, -1);
            }
            SandHud.keyLabel(g, mc, SandKeys.ALL[ability], ix, y);
        }
    }

    private static int tierColor(int sand) {
        if (sand >= 150) {
            return -43691;
        }
        if (sand > 100) {
            return -21965;
        }
        if (sand > 50) {
            return -7851;
        }
        return -1;
    }

    private static void icon(GuiGraphicsExtractor g, int ability, int x, int y) {
        switch (ability) {
            case 0: {
                float scale = 0.385f;
                float stepX = 13.76f * scale;
                float stepY = 5.2f;
                ItemStack sand = new ItemStack((ItemLike)Items.SAND);
                for (int row = 0; row < 3; ++row) {
                    int blocks = 3 - row;
                    float left = (float)(3 - blocks) * stepX / 2.0f - 0.43f;
                    for (int i = 0; i < blocks; ++i) {
                        SandHud.smallItem(g, sand, (float)x + left + (float)i * stepX, (float)y + (float)row * stepY - 0.28f, scale);
                    }
                }
                break;
            }
            case 1: {
                g.item(new ItemStack((ItemLike)Items.SANDSTONE), x, y);
                SandHud.smallItem(g, new ItemStack((ItemLike)Items.SKELETON_SKULL), x + 4, y + 4, 0.5f);
                break;
            }
            default: {
                SandHud.smallItem(g, new ItemStack((ItemLike)Items.SAND), x + 4, y + 4, 0.5f);
            }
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
        g.pose().translate((float)(x + 9), (float)(y + 9));
        g.pose().scale(0.7f, 0.7f);
        g.text(mc.font, key.getTranslatedKeyMessage(), 0, 0, -1, true);
        g.pose().popMatrix();
    }
}

