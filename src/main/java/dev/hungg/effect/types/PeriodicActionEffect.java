/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Holder
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.effect.MobEffect
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.entity.LightningBolt
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.item.PrimedTnt
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PeriodicActionEffect
extends Effect
implements Hooks.Ticking {
    public static final String TANTRUM_TAG = "wildcards_tantrum";
    private final Action action;
    private final int interval;
    private final int fuse;
    private final double amount;
    private final String mob;
    private final String effect;
    private final int duration;
    private final int amplifier;
    private Holder<MobEffect> holder;
    private EntityType<?> mobType;

    private PeriodicActionEffect(String key, Action action, int interval, int fuse, double amount, String mob, String effect, int duration, int amplifier) {
        super(key);
        this.action = action;
        this.interval = interval;
        this.fuse = fuse;
        this.amount = amount;
        this.mob = mob;
        this.effect = effect;
        this.duration = duration;
        this.amplifier = amplifier;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        Action action = f.enumValue("action", Action.class);
        int base = f.integer("interval_ticks", 200, 20, 20000000);
        int floor = f.integer("min_interval_ticks", 40, 1, 20000000);
        int fuse = f.integer("fuse_ticks", 80, 1, 1200);
        double amount = f.number("amount", PeriodicActionEffect.defaultAmount(action), 0.0, 10000.0);
        String mob = f.string("mob", "minecraft:zombie");
        String effect = f.string("effect", "minecraft:slowness");
        if (action == Action.SPAWN_MOB && Params.id(mob) == null) {
            throw new DataException("effect " + key + ": mob: '" + mob + "' is not a valid id");
        }
        if (action == Action.POTION && Params.id(effect) == null) {
            throw new DataException("effect " + key + ": effect: '" + effect + "' is not a valid id");
        }
        int duration = f.integer("duration_ticks", 100, 1, 1000000);
        int amplifier = f.integer("amplifier", 0, 0, 255);
        int halvings = stacking == Stacking.INTENSIFY ? Math.min(applications.size() - 1, 30) : 0;
        return new PeriodicActionEffect(key, action, Math.max(floor, base >> halvings), fuse, amount, mob, effect, duration, amplifier);
    }

    private static double defaultAmount(Action action) {
        return switch (action.ordinal()) {
            case 2 -> 1.0;
            case 7 -> 2.0;
            case 8 -> 2.0;
            case 9 -> 5.0;
            case 5 -> 1.2;
            case 4 -> 6.0;
            default -> 1.0;
        };
    }

    public static String checkInGame(JsonObject params) {
        Identifier id;
        String error;
        String string = error = params.has("effect") ? Params.checkMobEffect(params, "effect") : null;
        if (error != null) {
            return error;
        }
        if (params.has("mob") && params.get("mob").isJsonPrimitive() && (id = Params.id(params.get("mob").getAsString())) != null && BuiltInRegistries.ENTITY_TYPE.get(id).isEmpty()) {
            return "mob: unknown entity type '" + String.valueOf(id) + "'";
        }
        return null;
    }

    public int intervalTicks() {
        return this.interval;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % (long)this.interval != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            this.act(player);
        }
    }

    private void act(ServerPlayer player) {
        ServerLevel level = player.level();
        switch (this.action.ordinal()) {
            case 0: {
                PrimedTnt tnt = new PrimedTnt((Level)level, player.getX(), player.getY(), player.getZ(), null);
                tnt.setFuse(this.fuse);
                tnt.addTag(TANTRUM_TAG);
                level.addFreshEntity((Entity)tnt);
                break;
            }
            case 1: {
                LightningBolt bolt = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create((Level)level, EntitySpawnReason.TRIGGERED);
                if (bolt == null) break;
                bolt.setPos(player.getX(), player.getY(), player.getZ());
                level.addFreshEntity((Entity)bolt);
                break;
            }
            case 2: {
                if (this.mobType == null) {
                    this.mobType = (EntityType)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse((String)this.mob));
                }
                int count = (int)Math.min(5.0, Math.max(1.0, this.amount));
                for (int i = 0; i < count; ++i) {
                    double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
                    BlockPos at = BlockPos.containing((double)(player.getX() + Math.cos(angle) * 5.0), (double)player.getY(), (double)(player.getZ() + Math.sin(angle) * 5.0));
                    this.mobType.spawn(level, at, EntitySpawnReason.TRIGGERED);
                }
                break;
            }
            case 3: {
                Inventory inventory = player.getInventory();
                ArrayList<Integer> filled = new ArrayList<Integer>();
                for (int i = 0; i < inventory.getContainerSize(); ++i) {
                    if (inventory.getItem(i).isEmpty()) continue;
                    filled.add(i);
                }
                if (filled.isEmpty()) break;
                int slot = (Integer)filled.get(player.getRandom().nextInt(filled.size()));
                ItemStack dropped = inventory.getItem(slot).copy();
                inventory.setItem(slot, ItemStack.EMPTY);
                ItemEntity item = player.spawnAtLocation(level, dropped);
                if (item == null) break;
                item.setPickUpDelay(100);
                break;
            }
            case 4: {
                double radius = Math.max(1.0, this.amount);
                double dx = (player.getRandom().nextDouble() * 2.0 - 1.0) * radius;
                double dz = (player.getRandom().nextDouble() * 2.0 - 1.0) * radius;
                player.randomTeleport(player.getX() + dx, player.getY(), player.getZ() + dz, true, state -> false);
                break;
            }
            case 5: {
                double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
                player.push(new Vec3(Math.cos(angle) * this.amount, 0.35, Math.sin(angle) * this.amount));
                player.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)player));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
                break;
            }
            case 6: {
                if (this.holder == null) {
                    this.holder = Params.mobEffect(this.effect);
                }
                player.addEffect(new MobEffectInstance(this.holder, this.duration, this.amplifier));
                break;
            }
            case 7: {
                player.heal((float)this.amount);
                break;
            }
            case 8: {
                player.getFoodData().eat((int)Math.round(this.amount), 0.5f);
                break;
            }
            case 9: {
                player.giveExperiencePoints((int)Math.round(this.amount));
            }
        }
    }

    @Override
    public List<String> describeArgs() {
        String seconds = Fmt.num((double)this.interval / 20.0);
        return switch (this.action.ordinal()) {
            case 7 -> List.of(seconds, Fmt.num(this.amount));
            case 4, 5, 8, 9 -> List.of(seconds, Fmt.num(this.amount));
            case 2 -> List.of(seconds, Fmt.num(Math.min(5.0, Math.max(1.0, this.amount))));
            case 6 -> List.of(seconds, Fmt.num((double)this.duration / 20.0));
            default -> List.of(seconds);
        };
    }

    public static enum Action {
        TNT,
        LIGHTNING,
        SPAWN_MOB,
        DROP_ITEM,
        TELEPORT,
        PUSH,
        POTION,
        HEAL,
        FEED,
        XP;

    }
}

