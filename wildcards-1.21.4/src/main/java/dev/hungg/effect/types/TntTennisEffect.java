package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;

public final class TntTennisEffect extends Effect implements Hooks.PlayerAttack {
   private static final double MIN_POWER = 0.15;
   private static final double EXTRA_POWER = 0.225;
   private static final double LIFT = 0.0875;

   private TntTennisEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new TntTennisEffect(key);
   }

   @Override
   public void onAttack(EffectContext ctx, ServerPlayer player, Entity target) {
      if (target instanceof PrimedTnt tnt && tnt.isAlive()) {
         double power = 0.15 + 0.225 * player.getAttackStrengthScale(0.5F);
         Vec3 look = player.getLookAngle();
         Vec3 flat = new Vec3(look.x, 0.0, look.z);
         if (flat.lengthSqr() < 1.0E-4) {
            flat = new Vec3(0.0, 0.0, 1.0);
         }

         flat = flat.normalize();
         tnt.setDeltaMovement(flat.scale(power).add(0.0, 0.0875 + Math.max(0.0, look.y) * 0.125, 0.0));
         tnt.needsSync = true;
         player.level().playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 1.0F);
      }
   }
}
