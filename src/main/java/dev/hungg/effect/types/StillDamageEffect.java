/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageType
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

public final class StillDamageEffect
extends Effect
implements Hooks.Ticking {
    public static final ResourceKey<DamageType> TRUE_DAMAGE = ResourceKey.create((ResourceKey)Registries.DAMAGE_TYPE, (Identifier)Wildcards.id("true_damage"));
    private static final double STILL_DISTANCE_SQ = 1.0E-4;
    private final int graceTicks;
    private final double amount;
    private final Map<UUID, Track> tracks = new HashMap<UUID, Track>();

    private StillDamageEffect(String key, int graceTicks, double amount) {
        super(key);
        this.graceTicks = graceTicks;
        this.amount = amount;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        int seconds = f.integer("seconds", 3, 1, 600);
        return new StillDamageEffect(key, seconds * 20, Params.sum(key, applications, "amount", 1.0, 0.0, 100.0));
    }

    public static DamageSource trueDamage(ServerLevel level) {
        return level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).get(TRUE_DAMAGE).map(DamageSource::new).orElseGet(() -> level.damageSources().generic());
    }

    @Override
    public void tick(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative() || player.isSleeping()) {
                this.tracks.remove(player.getUUID());
                continue;
            }
            Track t = this.tracks.computeIfAbsent(player.getUUID(), id -> new Track(player));
            if (player.distanceToSqr(t.x, t.y, t.z) > 1.0E-4) {
                t.set(player);
                continue;
            }
            ++t.still;
            if (t.still < this.graceTicks || (t.still - this.graceTicks) % 20 != 0) continue;
            ServerLevel level = player.level();
            player.hurtServer(level, StillDamageEffect.trueDamage(level), (float)this.amount);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.graceTicks / 20.0), Fmt.num(this.amount));
    }

    private static final class Track {
        double x;
        double y;
        double z;
        int still;

        Track(ServerPlayer p) {
            this.set(p);
        }

        void set(ServerPlayer p) {
            this.x = p.getX();
            this.y = p.getY();
            this.z = p.getZ();
            this.still = 0;
        }
    }
}

