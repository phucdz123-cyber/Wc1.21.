package dev.hungg.effect;

import dev.hungg.effect.types.StillDamageEffect;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.phys.Vec3;

public final class FrogTongue {
   public static final String FLAG = "frog_tongue";
   private static final float BITE_DAMAGE = 10.0F;
   private static final int REST_TICKS = 60;
   private static final double PULL_SPEED = 0.75;
   private static final Map<UUID, Long> RESTING = new HashMap<>();

   private FrogTongue() {
   }

   public static boolean active() {
      EffectManager manager = EffectManager.current();
      return manager != null && manager.hasFlag("frog_tongue");
   }

   public static boolean resting(Frog frog) {
      if (RESTING.isEmpty()) {
         return false;
      }

      Long until = RESTING.get(frog.getUUID());
      return until != null && until > frog.level().getGameTime();
   }

   public static void bite(ServerLevel level, Frog frog, ServerPlayer player) {
      level.playSound(null, frog, SoundEvents.FROG_EAT, SoundSource.NEUTRAL, 2.0F, 1.0F);
      if (player.isAlive()) {
         player.hurtServer(level, StillDamageEffect.trueDamage(level), 10.0F);
      }

      long now = level.getGameTime();
      RESTING.values().removeIf(until -> until <= now);
      RESTING.put(frog.getUUID(), now + 60L);
   }

   public static void pull(Frog frog, ServerPlayer player) {
      Vec3 toFrog = player.position().vectorTo(frog.position());
      if (!(toFrog.lengthSqr() < 1.0E-4)) {
         player.setDeltaMovement(toFrog.normalize().scale(0.75));
         player.connection.send(new ClientboundSetEntityMotionPacket(player));
      }
   }
}
