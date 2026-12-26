/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.ai.attributes.Attribute
 *  net.minecraft.world.entity.ai.attributes.AttributeInstance
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation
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
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public final class AttributeEffect
extends Effect
implements Hooks.AttributeOwner {
    private final String attribute;
    private final Op op;
    private final double amount;
    private final boolean percentDisplay;
    private Holder<Attribute> holder;

    private AttributeEffect(String key, String attribute, Op op, double amount, boolean percentDisplay) {
        super(key);
        this.attribute = attribute;
        this.op = op;
        this.amount = amount;
        this.percentDisplay = percentDisplay;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields first = Params.fields(key, applications.get(0));
        String attribute = first.string("attribute");
        Op op = first.enumValue("operation", Op.class, Op.ADD_VALUE);
        double total = Params.sum(key, applications, "value", -1000.0, 1000.0);
        String display = first.string("display", "auto");
        if (!(display.equals("auto") || display.equals("percent") || display.equals("number"))) {
            throw new DataException("effect " + key + ": display: expected one of auto, percent, number, got '" + display + "'");
        }
        boolean percent = display.equals("percent") || display.equals("auto") && op != Op.ADD_VALUE;
        return new AttributeEffect(key, attribute, op, total, percent);
    }

    public static String checkInGame(JsonObject params) {
        return Params.checkAttribute(params, "attribute");
    }

    @Override
    public Identifier modifierId() {
        return Identifier.fromNamespaceAndPath((String)"wildcards", (String)("effect/" + this.key().replace(':', '/')));
    }

    private Holder<Attribute> holder() {
        if (this.holder == null) {
            this.holder = Params.attribute(this.attribute);
        }
        return this.holder;
    }

    @Override
    public void applyToPlayer(EffectContext ctx, ServerPlayer player) {
        AttributeInstance instance = player.getAttribute(this.holder());
        if (instance == null) {
            return;
        }
        if (this.amount == 0.0) {
            instance.removeModifier(this.modifierId());
        } else {
            instance.addOrReplacePermanentModifier(new AttributeModifier(this.modifierId(), this.amount, this.op.operation));
        }
        AttributeEffect.clampHealth(player);
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        AttributeInstance instance = player.getAttribute(this.holder());
        if (instance != null) {
            instance.removeModifier(this.modifierId());
        }
        AttributeEffect.clampHealth(player);
    }

    private static void clampHealth(ServerPlayer player) {
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(this.percentDisplay ? Fmt.percent(this.amount) : Fmt.num(Math.abs(this.amount)));
    }

    public static enum Op {
        ADD_VALUE(AttributeModifier.Operation.ADD_VALUE),
        ADD_MULTIPLIED_BASE(AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        ADD_MULTIPLIED_TOTAL(AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        final AttributeModifier.Operation operation;

        private Op(AttributeModifier.Operation operation) {
            this.operation = operation;
        }
    }
}

