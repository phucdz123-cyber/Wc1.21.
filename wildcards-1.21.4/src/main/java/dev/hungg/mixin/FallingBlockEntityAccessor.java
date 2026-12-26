package dev.hungg.mixin;

import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FallingBlockEntity.class)
public interface FallingBlockEntityAccessor {
   @Invoker("<init>")
   static FallingBlockEntity wildcards$create(Level level, double x, double y, double z, BlockState state) {
      throw new AssertionError();
   }

   @Accessor("cancelDrop")
   void wildcards$setCancelDrop(boolean var1);
}
