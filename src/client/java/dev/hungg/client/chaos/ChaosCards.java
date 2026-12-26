/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
 *  net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
 *  net.minecraft.client.Minecraft
 *  net.minecraft.resources.Identifier
 */
package dev.hungg.client.chaos;

import dev.hungg.Wildcards;
import dev.hungg.client.chaos.AGuest;
import dev.hungg.client.chaos.AustraliaMode;
import dev.hungg.client.chaos.ChaosCard;
import dev.hungg.client.chaos.DangerSense;
import dev.hungg.client.chaos.DeceptiveMenu;
import dev.hungg.client.chaos.DvdScreensaver;
import dev.hungg.client.chaos.EnchantingGrammar;
import dev.hungg.client.chaos.Gps;
import dev.hungg.client.chaos.MislabeledHotbar;
import dev.hungg.client.chaos.NervousCursor;
import dev.hungg.client.chaos.NoF3;
import dev.hungg.client.chaos.OutOfSight;
import dev.hungg.client.chaos.WanderingCrosshair;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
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
    private static final List<ChaosCard> ALL = List.of(NERVOUS_CURSOR, A_GUEST, MISLABELED_HOTBAR, AUSTRALIA_MODE, new DeceptiveMenu(), new DvdScreensaver(), new WanderingCrosshair(), OUT_OF_SIGHT, ENCHANTING_GRAMMAR, new NoF3(), new Gps(), new DangerSense());

    private ChaosCards() {
    }

    public static void register() {
        for (ChaosCard card : ALL) {
            for (Identifier part : card.replaces()) {
                HudElementRegistry.replaceElement((Identifier)part, original -> (g, delta) -> {
                    if (card.active()) {
                        card.render(part, g, delta, (HudElement)original);
                    } else {
                        original.extractRenderState(g, delta);
                    }
                });
            }
            if (!card.hasOverlay()) continue;
            HudElementRegistry.addLast((Identifier)Wildcards.id(card.id()), (g, delta) -> {
                if (card.active()) {
                    card.overlay(g);
                }
            });
        }
    }

    public static void tick(Minecraft mc) {
        for (ChaosCard card : ALL) {
            if (card.active()) {
                card.tick(mc);
                continue;
            }
            card.idle();
        }
    }
}

