/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.effect.MobEffect
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.level.Level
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;

public final class ConditionalMobEffect
extends Effect
implements Hooks.Ticking {
    private static final int DURATION = 260;
    private static final Set<String> WHEN = Set.of("in_water", "on_fire", "raining", "night", "day", "sneaking", "sprinting", "nether", "end", "overworld", "underground", "hungry", "full_belly");
    private static final Set<String> INSTANT = Set.of("sneaking", "sprinting");
    private final String effect;
    private final int amplifier;
    private final Double belowY;
    private final Double aboveY;
    private final String when;
    private final Set<UUID> given = new HashSet<UUID>();
    private Holder<MobEffect> holder;

    private ConditionalMobEffect(String key, String effect, int amplifier, Double belowY, Double aboveY, String when) {
        super(key);
        this.effect = effect;
        this.amplifier = amplifier;
        this.belowY = belowY;
        this.aboveY = aboveY;
        this.when = when;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        Double below = f.has("below_y") ? Double.valueOf(f.number("below_y", -100000.0, 100000.0)) : null;
        Double above = f.has("above_y") ? Double.valueOf(f.number("above_y", -100000.0, 100000.0)) : null;
        String when = f.string("when", null);
        if (when != null && !WHEN.contains(when)) {
            throw new DataException("effect " + key + ": when: expected one of " + String.valueOf(new TreeSet<String>(WHEN)) + ", got '" + when + "'");
        }
        return new ConditionalMobEffect(key, f.string("effect", "minecraft:night_vision"), f.integer("amplifier", 0, 0, 255), below, above, when);
    }

    public static String checkInGame(JsonObject params) {
        return params.has("effect") ? Params.checkMobEffect(params, "effect") : null;
    }

    private boolean holds(ServerPlayer player) {
        double y = player.getY();
        if (this.belowY != null && y >= this.belowY) {
            return false;
        }
        if (this.aboveY != null && y <= this.aboveY) {
            return false;
        }
        if (this.when == null) {
            return true;
        }
        ServerLevel level = player.level();
        return switch (this.when) {
            case "in_water" -> player.isInWater();
            case "on_fire" -> player.isOnFire();
            case "raining" -> level.isRainingAt(player.blockPosition());
            case "night" -> {
                if (!level.isBrightOutside()) {
                    yield true;
                }
                yield false;
            }
            case "day" -> level.isBrightOutside();
            case "sneaking" -> player.isShiftKeyDown();
            case "sprinting" -> player.isSprinting();
            case "nether" -> {
                if (level.dimension() == Level.NETHER) {
                    yield true;
                }
                yield false;
            }
            case "end" -> {
                if (level.dimension() == Level.END) {
                    yield true;
                }
                yield false;
            }
            case "overworld" -> {
                if (level.dimension() == Level.OVERWORLD) {
                    yield true;
                }
                yield false;
            }
            case "underground" -> {
                if (!level.canSeeSky(player.blockPosition())) {
                    yield true;
                }
                yield false;
            }
            case "hungry" -> {
                if (player.getFoodData().getFoodLevel() <= 6) {
                    yield true;
                }
                yield false;
            }
            case "full_belly" -> {
                if (player.getFoodData().getFoodLevel() >= 20) {
                    yield true;
                }
                yield false;
            }
            default -> true;
        };
    }

    private Holder<MobEffect> holder() {
        if (this.holder == null) {
            this.holder = Params.mobEffect(this.effect);
        }
        return this.holder;
    }

    @Override
    public void tick(EffectContext ctx) {
        boolean instant;
        boolean bl = instant = this.when != null && INSTANT.contains(this.when);
        if (!instant && ctx.gameTime() % 10L != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && this.holds(player)) {
                MobEffectInstance current = player.getEffect(this.holder());
                if (current == null || current.getDuration() < 130) {
                    player.addEffect(new MobEffectInstance(this.holder(), 260, this.amplifier, true, false));
                }
                this.given.add(player.getUUID());
                continue;
            }
            if (!this.given.remove(player.getUUID())) continue;
            player.removeEffect(this.holder());
        }
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        if (this.given.remove(player.getUUID())) {
            player.removeEffect(this.holder());
        }
    }

    @Override
    public List<String> describeArgs() {
        Double y = this.belowY != null ? this.belowY : this.aboveY;
        return y == null ? List.of() : List.of(Fmt.num(y));
    }
}

