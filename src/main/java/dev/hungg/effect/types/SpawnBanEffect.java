/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.world.entity.Entity
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public final class SpawnBanEffect
extends Effect
implements Hooks.EntityLoad {
    private final Identifier banned;

    private SpawnBanEffect(String key, Identifier banned) {
        super(key);
        this.banned = banned;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        String raw = Params.fields(key, applications.get(0)).string("entity_type");
        Identifier id = Params.id(raw);
        if (id == null) {
            throw new DataException("effect " + key + ": entity_type: '" + raw + "' is not a valid id");
        }
        return new SpawnBanEffect(key, id);
    }

    public static String checkInGame(JsonObject params) {
        if (!params.has("entity_type") || !params.get("entity_type").isJsonPrimitive()) {
            return null;
        }
        Identifier id = Params.id(params.get("entity_type").getAsString());
        if (id != null && BuiltInRegistries.ENTITY_TYPE.get(id).isEmpty()) {
            return "entity_type: unknown entity type '" + String.valueOf(id) + "'";
        }
        return null;
    }

    @Override
    public void onEntityLoad(EffectContext ctx, Entity entity) {
        if (this.banned.equals((Object)BuiltInRegistries.ENTITY_TYPE.getKey((Object)entity.getType()))) {
            entity.discard();
        }
    }
}

