package dev.hungg.effect.types;

import dev.hungg.Wildcards;
import dev.hungg.effect.EffectContext;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

public final class Aura {
   public static final int MAX = 100;
   public static final int MIN = -100;
   public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Wildcards.id("aura"));

   private Aura() {
   }

   private static String key(UUID player) {
      return "wildcards:aura/" + player;
   }

   public static int get(EffectContext ctx, UUID player) {
      return (int)ctx.counter(key(player));
   }

   public static void add(EffectContext ctx, UUID player, int delta) {
      int now = get(ctx, player);
      int next = Math.max(-100, Math.min(100, now + delta));
      if (next != now) {
         ctx.setCounter(key(player), next);
      }
   }

   public static DamageSource damageSource(ServerLevel level, ServerPlayer owner) {
      return level.registryAccess()
         .lookupOrThrow(Registries.DAMAGE_TYPE)
         .get(DAMAGE)
         .map(type -> new DamageSource(type, owner))
         .orElseGet(() -> level.damageSources().playerAttack(owner));
   }
}
