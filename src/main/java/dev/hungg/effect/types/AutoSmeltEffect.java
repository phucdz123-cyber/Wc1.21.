/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.ExperienceOrb
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.crafting.RecipeHolder
 *  net.minecraft.world.item.crafting.RecipeInput
 *  net.minecraft.world.item.crafting.RecipeType
 *  net.minecraft.world.item.crafting.SingleRecipeInput
 *  net.minecraft.world.item.crafting.SmeltingRecipe
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.storage.loot.LootContext
 *  net.minecraft.world.level.storage.loot.parameters.LootContextParams
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class AutoSmeltEffect
extends Effect
implements Hooks.Loot {
    private AutoSmeltEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new AutoSmeltEffect(key);
    }

    static boolean isOre(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey((Object)state.getBlock()).getPath();
        return path.endsWith("_ore") || path.equals("ancient_debris");
    }

    @Override
    public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
        if (drops.isEmpty() || !(loot.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer)) {
            return;
        }
        BlockState state = (BlockState)loot.getOptional(LootContextParams.BLOCK_STATE);
        Vec3 origin = (Vec3)loot.getOptional(LootContextParams.ORIGIN);
        if (state == null || origin == null || !AutoSmeltEffect.isOre(state)) {
            return;
        }
        ServerLevel level = loot.getLevel();
        float xp = 0.0f;
        for (int i = 0; i < drops.size(); ++i) {
            ItemStack result;
            ItemStack drop = drops.get(i);
            SingleRecipeInput input = new SingleRecipeInput(drop);
            Optional recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, (RecipeInput)input, (Level)level);
            if (recipe.isEmpty() || (result = ((SmeltingRecipe)((RecipeHolder)recipe.get()).value()).assemble(input)).isEmpty()) continue;
            result.setCount(result.getCount() * drop.getCount());
            drops.set(i, result);
            xp += ((SmeltingRecipe)((RecipeHolder)recipe.get()).value()).experience() * (float)drop.getCount();
        }
        int whole = (int)Math.floor(xp);
        if (loot.getRandom().nextFloat() < xp - (float)whole) {
            ++whole;
        }
        if (whole > 0) {
            ExperienceOrb.award((ServerLevel)level, (Vec3)origin, (int)whole);
        }
    }
}

