/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.world.clock.ClockTimeMarkers
 *  net.minecraft.world.level.saveddata.WeatherData
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.level.saveddata.WeatherData;

public final class WorldRuleEffect
extends Effect
implements Hooks.Ticking {
    private static final int KEEP_TICKS = 12000;
    private final Weather weather;
    private final Time time;

    private WorldRuleEffect(String key, Weather weather, Time time) {
        super(key);
        this.weather = weather;
        this.time = time;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        String rule;
        JsonFields f = Params.fields(key, applications.get(0));
        return switch (rule = f.string("rule", "weather")) {
            case "weather" -> new WorldRuleEffect(key, f.enumValue("value", Weather.class), null);
            case "time" -> new WorldRuleEffect(key, null, f.enumValue("value", Time.class));
            default -> throw new DataException("effect " + key + ": rule: only 'weather' and 'time' are supported, got '" + rule + "'");
        };
    }

    @Override
    public void apply(EffectContext ctx) {
        this.enforce(ctx);
    }

    @Override
    public void remove(EffectContext ctx) {
        if (this.time != null) {
            this.setClockPaused(ctx, false);
        }
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 20L == 0L) {
            this.enforce(ctx);
        }
    }

    private void enforce(EffectContext ctx) {
        if (this.time != null) {
            this.enforceTime(ctx);
        } else {
            this.enforceWeather(ctx);
        }
    }

    private void enforceTime(EffectContext ctx) {
        Optional clock = ctx.server().overworld().dimensionType().defaultClock();
        if (clock.isEmpty()) {
            return;
        }
        ResourceKey marker = this.time == Time.NIGHT ? ClockTimeMarkers.MIDNIGHT : ClockTimeMarkers.NOON;
        ctx.server().clockManager().moveToTimeMarker((Holder)clock.get(), marker);
        ctx.server().clockManager().setPaused((Holder)clock.get(), true);
    }

    private void setClockPaused(EffectContext ctx, boolean paused) {
        Optional clock = ctx.server().overworld().dimensionType().defaultClock();
        clock.ifPresent(c -> ctx.server().clockManager().setPaused(c, paused));
    }

    private void enforceWeather(EffectContext ctx) {
        WeatherData data = ctx.server().getWeatherData();
        switch (this.weather.ordinal()) {
            case 0: {
                data.setRaining(false);
                data.setThundering(false);
                data.setClearWeatherTime(12000);
                break;
            }
            case 1: {
                data.setRaining(true);
                data.setThundering(false);
                data.setClearWeatherTime(0);
                data.setRainTime(Math.max(data.getRainTime(), 12000));
                break;
            }
            case 2: {
                data.setRaining(true);
                data.setThundering(true);
                data.setClearWeatherTime(0);
                data.setRainTime(Math.max(data.getRainTime(), 12000));
                data.setThunderTime(Math.max(data.getThunderTime(), 12000));
            }
        }
    }

    public static enum Weather {
        CLEAR,
        RAIN,
        THUNDER;

    }

    public static enum Time {
        DAY,
        NIGHT;

    }
}

