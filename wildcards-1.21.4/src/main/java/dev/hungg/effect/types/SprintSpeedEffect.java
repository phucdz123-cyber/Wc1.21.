package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class SprintSpeedEffect extends Effect implements Hooks.Ticking {
   private final double amount;

   private SprintSpeedEffect(String key, double amount) {
      super(key);
      this.amount = amount;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new SprintSpeedEffect(key, Params.sum(key, applications, "value", -1.0, 10.0));
   }

   private Identifier modifierId() {
      return Identifier.fromNamespaceAndPath("wildcards", "sprint/" + this.key().replace(':', '/'));
   }

   @Override
   public void tick(EffectContext ctx) {
      for (ServerPlayer player : ctx.players()) {
         AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
         if (speed != null) {
            boolean has = speed.getModifier(this.modifierId()) != null;
            if (player.isSprinting() && !has) {
               speed.addTransientModifier(new AttributeModifier(this.modifierId(), this.amount, Operation.ADD_MULTIPLIED_BASE));
            } else if (!player.isSprinting() && has) {
               speed.removeModifier(this.modifierId());
            }
         }
      }
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
      if (speed != null) {
         speed.removeModifier(this.modifierId());
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.amount));
   }
}
