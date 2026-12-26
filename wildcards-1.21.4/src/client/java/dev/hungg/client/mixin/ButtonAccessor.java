package dev.hungg.client.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Button.class)
public interface ButtonAccessor {
   @Accessor("onPress")
   OnPress wildcards$onPress();

   @Accessor("onPress")
   @Mutable
   void wildcards$setOnPress(OnPress var1);
}
