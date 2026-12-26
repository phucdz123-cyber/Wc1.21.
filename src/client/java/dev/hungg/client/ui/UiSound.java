/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 */
package dev.hungg.client.ui;

import dev.hungg.core.Rarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class UiSound {
    private UiSound() {
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)sound, (float)pitch, (float)volume));
    }

    public static void flip(int order) {
        UiSound.play(SoundEvents.BOOK_PAGE_TURN, 0.85f + 0.14f * (float)order, 0.7f);
    }

    public static void reveal(Rarity rarity) {
        switch (rarity) {
            case COMMON: {
                UiSound.play((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.2f, 0.5f);
                break;
            }
            case UNCOMMON: {
                UiSound.play((SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0f, 0.6f);
                break;
            }
            case RARE: {
                UiSound.play((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 1.3f, 0.6f);
                UiSound.play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 0.6f);
                break;
            }
            case EPIC: {
                UiSound.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4f, 0.35f);
                UiSound.play(SoundEvents.ENDER_EYE_LAUNCH, 0.8f, 0.6f);
                break;
            }
            case LEGENDARY: {
                UiSound.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.55f);
                UiSound.play(SoundEvents.BEACON_ACTIVATE, 1.4f, 0.6f);
                UiSound.play((SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), 1.2f, 0.4f);
            }
        }
    }

    public static void click() {
        UiSound.play((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.0f, 0.6f);
    }

    public static void chosen() {
        UiSound.play(SoundEvents.PLAYER_LEVELUP, 1.4f, 0.4f);
    }

    public static void reroll() {
        UiSound.play(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.1f, 0.7f);
    }
}

