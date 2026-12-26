/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.tags.BlockItemTags
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageTypes
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.ai.attributes.Attribute
 *  net.minecraft.world.entity.ai.attributes.AttributeInstance
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation
 *  net.minecraft.world.entity.ai.attributes.Attributes
 *  net.minecraft.world.item.ItemStack
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.Wildcards;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

public final class DoorPvpEffect
extends Effect
implements Hooks.Ticking,
Hooks.Combat {
    private static final Identifier DAMAGE_ID = Wildcards.id("door_pvp_damage");
    private static final Identifier SPEED_ID = Wildcards.id("door_pvp_speed");
    private final double damage;
    private final double attackSpeed;
    private final Set<UUID> armed = new HashSet<UUID>();

    private DoorPvpEffect(String key, double damage, double attackSpeed) {
        super(key);
        this.damage = damage;
        this.attackSpeed = attackSpeed;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new DoorPvpEffect(key, f.number("damage", 6.0, 1.0, 100.0), f.number("attack_speed", 1.2, 0.1, 20.0));
    }

    private static boolean isDoor(ItemStack stack) {
        return stack.is(BlockItemTags.DOORS.item());
    }

    @Override
    public void tick(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            boolean holding = player.isAlive() && DoorPvpEffect.isDoor(player.getMainHandItem());
            if (holding == this.armed.contains(player.getUUID())) continue;
            if (holding) {
                DoorPvpEffect.set(player, (Holder<Attribute>)Attributes.ATTACK_DAMAGE, DAMAGE_ID, this.damage);
                DoorPvpEffect.set(player, (Holder<Attribute>)Attributes.ATTACK_SPEED, SPEED_ID, this.attackSpeed);
                this.armed.add(player.getUUID());
                continue;
            }
            this.clear(player);
        }
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double wanted) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        instance.addTransientModifier(new AttributeModifier(id, wanted - instance.getBaseValue(), AttributeModifier.Operation.ADD_VALUE));
    }

    private void clear(ServerPlayer player) {
        AttributeInstance speed;
        this.armed.remove(player.getUUID());
        AttributeInstance dmg = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.removeModifier(DAMAGE_ID);
        }
        if ((speed = player.getAttribute(Attributes.ATTACK_SPEED)) != null) {
            speed.removeModifier(SPEED_ID);
        }
    }

    @Override
    public void onDamageDealt(EffectContext ctx, ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
        ServerLevel serverLevel;
        ItemStack held = attacker.getMainHandItem();
        if (!(source.is(DamageTypes.PLAYER_ATTACK) && DoorPvpEffect.isDoor(held) && (serverLevel = attacker.level()) instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = serverLevel;
        SoundEvent sound = held.is(ItemTags.WOODEN_DOORS) ? SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR : SoundEvents.ZOMBIE_ATTACK_IRON_DOOR;
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), sound, SoundSource.PLAYERS, 1.0f, 0.9f + level.getRandom().nextFloat() * 0.2f);
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.clear(player);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.damage), Fmt.num(this.attackSpeed));
    }
}

