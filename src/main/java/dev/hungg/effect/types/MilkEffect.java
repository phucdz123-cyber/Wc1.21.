/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.animal.cow.AbstractCow
 *  net.minecraft.world.entity.animal.goat.Goat
 *  net.minecraft.world.entity.decoration.ArmorStand
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.ItemUtils
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public final class MilkEffect
extends Effect
implements Hooks.UseEntity {
    private MilkEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new MilkEffect(key);
    }

    @Override
    public boolean useOnEntity(EffectContext ctx, ServerPlayer player, InteractionHand hand, Entity target) {
        LivingEntity living;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is((Object)Items.BUCKET) || !(target instanceof LivingEntity) || !(living = (LivingEntity)target).isAlive() || living instanceof ArmorStand) {
            return false;
        }
        if (living instanceof AbstractCow || living instanceof Goat) {
            return false;
        }
        player.setItemInHand(hand, ItemUtils.createFilledResult((ItemStack)held, (Player)player, (ItemStack)new ItemStack((ItemLike)Items.MILK_BUCKET)));
        player.level().playSound(null, living.blockPosition(), SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1.0f, 1.0f);
        return true;
    }
}

