/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.config.SystemAdjust;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;

public final class SystemModifierEffect
extends Effect
implements Hooks.System {
    private final Kind kind;
    private final double value;

    private SystemModifierEffect(String key, Kind kind, double value) {
        super(key);
        this.kind = kind;
        this.value = value;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        Kind kind = f.enumValue("kind", Kind.class);
        return new SystemModifierEffect(key, kind, Params.sum(key, applications, "value", -1000.0, 1000.0));
    }

    @Override
    public SystemAdjust adjust() {
        return switch (this.kind.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> new SystemAdjust(this.value, 0, 0.0, 0, 0);
            case 1 -> new SystemAdjust(0.0, (int)Math.round(this.value), 0.0, 0, 0);
            case 2 -> new SystemAdjust(0.0, 0, this.value, 0, 0);
            case 3 -> new SystemAdjust(0.0, 0, 0.0, (int)Math.round(this.value), 0);
            case 4 -> new SystemAdjust(0.0, 0, 0.0, 0, (int)Math.round(this.value));
            case 5 -> SystemAdjust.NONE;
        };
    }

    @Override
    public void apply(EffectContext ctx) {
        long wanted;
        if (this.kind != Kind.REROLL_GRANT) {
            return;
        }
        long given = ctx.counter(this.key() + "/granted");
        if (given != (wanted = Math.round(this.value))) {
            ctx.addRerolls((int)(wanted - given));
            ctx.setCounter(this.key() + "/granted", wanted);
        }
    }

    @Override
    public List<String> describeArgs() {
        return switch (this.kind.ordinal()) {
            case 0, 2 -> List.of(Fmt.percent(this.value));
            default -> List.of(Fmt.num(Math.abs(this.value)));
        };
    }

    public static enum Kind {
        RARITY,
        PITY,
        INTERVAL,
        REROLL_CAP,
        VOTE_TIME,
        REROLL_GRANT;

    }
}

