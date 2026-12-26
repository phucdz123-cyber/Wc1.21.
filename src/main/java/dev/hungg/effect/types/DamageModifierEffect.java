/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.tags.TagKey
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageType
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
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
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class DamageModifierEffect
extends Effect
implements Hooks.Damage {
    private final double delta;
    private final Scope scope;
    private final String tag;
    private TagKey<DamageType> tagKey;

    private DamageModifierEffect(String key, double delta, Scope scope, String tag) {
        super(key);
        this.delta = delta;
        this.scope = scope;
        this.tag = tag;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields first = Params.fields(key, applications.get(0));
        Scope scope = first.enumValue("scope", Scope.class, Scope.INVOLVING_PLAYER);
        String tag = first.string("damage_tag", null);
        if (tag != null && Params.id(tag) == null) {
            throw new DataException("effect " + key + ": damage_tag: '" + tag + "' is not a valid id");
        }
        return new DamageModifierEffect(key, Params.sum(key, applications, "value", -1.0, 100.0), scope, tag);
    }

    public double multiplier() {
        return Math.max(0.0, Math.min(100.0, 1.0 + this.delta));
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        if (this.tag != null) {
            if (this.tagKey == null) {
                this.tagKey = TagKey.create((ResourceKey)Registries.DAMAGE_TYPE, (Identifier)Identifier.parse((String)this.tag));
            }
            if (!source.is(this.tagKey)) {
                return amount;
            }
        }
        boolean victimIsPlayer = victim instanceof Player;
        boolean attackerIsPlayer = source.getEntity() instanceof Player;
        boolean applies = switch (this.scope.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> victimIsPlayer;
            case 1 -> attackerIsPlayer;
            case 2 -> victimIsPlayer || attackerIsPlayer;
        };
        return applies ? (float)((double)amount * this.multiplier()) : amount;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.delta));
    }

    public static enum Scope {
        VICTIM_PLAYER,
        ATTACKER_PLAYER,
        INVOLVING_PLAYER;

    }
}

