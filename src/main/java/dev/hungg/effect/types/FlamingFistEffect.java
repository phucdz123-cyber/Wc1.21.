/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.ExperienceOrb
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.crafting.RecipeHolder
 *  net.minecraft.world.item.crafting.RecipeInput
 *  net.minecraft.world.item.crafting.RecipeType
 *  net.minecraft.world.item.crafting.SingleRecipeInput
 *  net.minecraft.world.item.crafting.SmeltingRecipe
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.lang.invoke.LambdaMetafactory;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class FlamingFistEffect
extends Effect
implements Hooks.PlayerAttack,
Hooks.Ticking {
    private final int fireSeconds;
    private final int cookTicks;
    private final Map<UUID, Cooking[]> cooking = new HashMap<UUID, Cooking[]>();

    private FlamingFistEffect(String key, JsonFields f) {
        super(key);
        this.fireSeconds = f.integer("fire_seconds", 4, 1, 60);
        this.cookTicks = f.integer("cook_seconds", 10, 1, 120) * 20;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new FlamingFistEffect(key, Params.fields(key, applications.get(0)));
    }

    @Override
    public void onAttack(EffectContext ctx, ServerPlayer player, Entity target) {
        target.igniteForSeconds((float)this.fireSeconds);
    }

    /*
     * Unable to fully structure code
     * Enabled aggressive block sorting
     */
    @Override
    public void tick(EffectContext ctx) {
        var2_2 = ctx.players().iterator();
        while (true) {
            if (!var2_2.hasNext()) {
                return;
            }
            player = var2_2.next();
            if (!player.isAlive() || player.isSpectator() || !((var5_5 = player.level()) instanceof ServerLevel)) {
                this.cooking.remove(player.getUUID());
                continue;
            }
            level = var5_5;
            timers = this.cooking.computeIfAbsent(player.getUUID(), (Function<UUID, Cooking[]>)LambdaMetafactory.metafactory(null, null, null, (Ljava/lang/Object;)Ljava/lang/Object;, lambda$tick$0(java.util.UUID ), (Ljava/util/UUID;)[Ldev/hungg/effect/types/FlamingFistEffect$Cooking;)());
            slot = 0;
            while (true) {
                if (slot >= 2) ** break;
                hand = slot == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                this.tickHand(level, player, hand, timers[slot]);
                ++slot;
            }
            break;
        }
    }

    private void tickHand(ServerLevel level, ServerPlayer player, InteractionHand hand, Cooking state) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || FlamingFistEffect.smelted(level, held).isEmpty()) {
            state.item = null;
            state.ticks = 0;
            return;
        }
        if (state.item != held.getItem()) {
            state.item = held.getItem();
            state.ticks = 0;
        }
        ++state.ticks;
        Vec3 hold = player.position().add(0.0, 1.0, 0.0).add(player.getLookAngle().scale(0.6));
        if (state.ticks % 4 == 0) {
            level.sendParticles((ParticleOptions)ParticleTypes.SMOKE, hold.x, hold.y, hold.z, 1, 0.1, 0.1, 0.1, 0.01);
        }
        if (state.ticks % 20 == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.6f, 1.2f);
        }
        if (state.ticks >= this.cookTicks) {
            state.ticks = 0;
            this.smelt(level, player, hand, held, hold);
        }
    }

    private static ItemStack smelted(ServerLevel level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, (RecipeInput)input, (Level)level);
        return recipe.isEmpty() ? ItemStack.EMPTY : ((SmeltingRecipe)((RecipeHolder)recipe.get()).value()).assemble(input);
    }

    private void smelt(ServerLevel level, ServerPlayer player, InteractionHand hand, ItemStack held, Vec3 at) {
        int part;
        SingleRecipeInput input = new SingleRecipeInput(held);
        Optional recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, (RecipeInput)input, (Level)level);
        if (recipe.isEmpty()) {
            return;
        }
        ItemStack one = ((SmeltingRecipe)((RecipeHolder)recipe.get()).value()).assemble(input);
        if (one.isEmpty()) {
            return;
        }
        int count = held.getCount();
        int total = one.getCount() * count;
        float xp = ((SmeltingRecipe)((RecipeHolder)recipe.get()).value()).experience() * (float)count;
        ItemStack out = one.copyWithCount(Math.min(total, one.getMaxStackSize()));
        player.setItemInHand(hand, out);
        for (int left = total - out.getCount(); left > 0; left -= part) {
            part = Math.min(left, one.getMaxStackSize());
            player.spawnAtLocation(level, one.copyWithCount(part));
        }
        int whole = (int)Math.floor(xp);
        if (player.getRandom().nextFloat() < xp - (float)whole) {
            ++whole;
        }
        if (whole > 0) {
            ExperienceOrb.award((ServerLevel)level, (Vec3)player.position(), (int)whole);
        }
        level.sendParticles((ParticleOptions)ParticleTypes.FLAME, at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1.0f);
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.cooking.remove(player.getUUID());
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.cookTicks / 20.0));
    }

    private static final class Cooking {
        Item item;
        int ticks;

        private Cooking() {
        }
    }
}

