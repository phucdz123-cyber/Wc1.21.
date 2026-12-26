package dev.hungg.effect;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.ModifyCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.component.BlocksAttacks.DamageReduction;
import net.minecraft.world.item.component.BlocksAttacks.ItemDamageFunction;

public final class SwordBlocking {
   private SwordBlocking() {
   }

   public static void register() {
      DefaultItemComponentEvents.MODIFY
         .register(
            (ModifyCallback)context -> context.modify(
               List.of(
                  Items.WOODEN_SWORD, Items.STONE_SWORD, Items.COPPER_SWORD, Items.IRON_SWORD, Items.GOLDEN_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD
               ),
               (builder, lookup, item) -> builder.set(
                     DataComponents.BLOCKS_ATTACKS,
                     new BlocksAttacks(
                        0.0F,
                        0.0F,
                        List.of(new DamageReduction(90.0F, Optional.empty(), 0.0F, 0.25F)),
                        new ItemDamageFunction(Float.MAX_VALUE, 0.0F, 0.0F),
                        Optional.of(lookup.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                        Optional.of(SoundEvents.SHIELD_BLOCK),
                        Optional.empty()
                     )
                  )
                  .set(DataComponents.USE_EFFECTS, UseEffects.DEFAULT)
            )
         );
   }
}
