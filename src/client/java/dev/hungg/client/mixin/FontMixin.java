/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.Font
 *  net.minecraft.network.chat.FontDescription
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 */
package dev.hungg.client.mixin;

import dev.hungg.client.UiChaos;
import dev.hungg.client.chaos.ChaosCards;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value={Font.class})
public abstract class FontMixin {
    @ModifyVariable(method={"getGlyphSource"}, at={@At(value="HEAD")}, argsOnly=true)
    private FontDescription wildcards$galactic(FontDescription description) {
        if (ChaosCards.ENCHANTING_GRAMMAR.scrambled() && FontDescription.DEFAULT.equals((Object)description) && !UiChaos.exempt()) {
            return UiChaos.GALACTIC;
        }
        return description;
    }
}

