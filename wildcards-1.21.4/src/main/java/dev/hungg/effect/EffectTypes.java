package dev.hungg.effect;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.Stacking;
import dev.hungg.effect.types.AttributeEffect;
import dev.hungg.effect.types.AuraEffect;
import dev.hungg.effect.types.AuraPenaltyEffect;
import dev.hungg.effect.types.AutoSmeltEffect;
import dev.hungg.effect.types.BackstabEffect;
import dev.hungg.effect.types.BanhMiEffect;
import dev.hungg.effect.types.BarterBoostEffect;
import dev.hungg.effect.types.BedLockEffect;
import dev.hungg.effect.types.BigHeadEffect;
import dev.hungg.effect.types.BlockExplodeEffect;
import dev.hungg.effect.types.BloodMoonEffect;
import dev.hungg.effect.types.BottomlessQuiverEffect;
import dev.hungg.effect.types.CameraShakeEffect;
import dev.hungg.effect.types.CompositeEffect;
import dev.hungg.effect.types.ConditionalMobEffect;
import dev.hungg.effect.types.CrackingIceEffect;
import dev.hungg.effect.types.CreeperFireworksEffect;
import dev.hungg.effect.types.CrystalHitsEffect;
import dev.hungg.effect.types.CurseOf36Effect;
import dev.hungg.effect.types.DamageModifierEffect;
import dev.hungg.effect.types.DiamondChickenEffect;
import dev.hungg.effect.types.DiversityDietEffect;
import dev.hungg.effect.types.DoorPvpEffect;
import dev.hungg.effect.types.DoubleJumpEffect;
import dev.hungg.effect.types.DropLossEffect;
import dev.hungg.effect.types.DropOnHitEffect;
import dev.hungg.effect.types.DurabilityModifierEffect;
import dev.hungg.effect.types.EfficientExcavatorEffect;
import dev.hungg.effect.types.EmeraldSplashEffect;
import dev.hungg.effect.types.EntityAttributeEffect;
import dev.hungg.effect.types.ExplosiveArrowsEffect;
import dev.hungg.effect.types.FlagEffect;
import dev.hungg.effect.types.FlamingFistEffect;
import dev.hungg.effect.types.FlamingTouchEffect;
import dev.hungg.effect.types.FoodModifierEffect;
import dev.hungg.effect.types.FrenchModeEffect;
import dev.hungg.effect.types.GenerousServingEffect;
import dev.hungg.effect.types.GoombaStompEffect;
import dev.hungg.effect.types.GreenThumbEffect;
import dev.hungg.effect.types.HealthQualityEffect;
import dev.hungg.effect.types.HellspawnFireEffect;
import dev.hungg.effect.types.HellspawnWaterEffect;
import dev.hungg.effect.types.HitCostEffect;
import dev.hungg.effect.types.HungerModifierEffect;
import dev.hungg.effect.types.IllagerTruceEffect;
import dev.hungg.effect.types.ItemRestrictionEffect;
import dev.hungg.effect.types.KeepInventoryEffect;
import dev.hungg.effect.types.KillStreakDamageEffect;
import dev.hungg.effect.types.LeafCreepersEffect;
import dev.hungg.effect.types.LifestealEffect;
import dev.hungg.effect.types.LootModifierEffect;
import dev.hungg.effect.types.LowHealthEffect;
import dev.hungg.effect.types.MilkEffect;
import dev.hungg.effect.types.MobResistanceEffect;
import dev.hungg.effect.types.MorningSunEffect;
import dev.hungg.effect.types.NoSpearChargeEffect;
import dev.hungg.effect.types.OnlySandEffect;
import dev.hungg.effect.types.OreSwapEffect;
import dev.hungg.effect.types.ParryEffect;
import dev.hungg.effect.types.PassiveLootEffect;
import dev.hungg.effect.types.PassiveRageEffect;
import dev.hungg.effect.types.PeriodicActionEffect;
import dev.hungg.effect.types.PharaohSandEffect;
import dev.hungg.effect.types.PickupRangeEffect;
import dev.hungg.effect.types.PlotArmorEffect;
import dev.hungg.effect.types.PlotTwistEffect;
import dev.hungg.effect.types.PortableEnderChestEffect;
import dev.hungg.effect.types.ProjectileSpreadEffect;
import dev.hungg.effect.types.RandomSoundEffect;
import dev.hungg.effect.types.RandomizedRunEffect;
import dev.hungg.effect.types.ReleaseTheKrakenEffect;
import dev.hungg.effect.types.RunnyNoseEffect;
import dev.hungg.effect.types.SheepExplosionEffect;
import dev.hungg.effect.types.SilkTouchEffect;
import dev.hungg.effect.types.SimonSaysEffect;
import dev.hungg.effect.types.SleepRewardEffect;
import dev.hungg.effect.types.SlimeLauncherEffect;
import dev.hungg.effect.types.SlimeTruceEffect;
import dev.hungg.effect.types.SlowCookerEffect;
import dev.hungg.effect.types.SpawnBanEffect;
import dev.hungg.effect.types.SpearChargeEffect;
import dev.hungg.effect.types.SprintSpeedEffect;
import dev.hungg.effect.types.SqueakyStepsEffect;
import dev.hungg.effect.types.StillDamageEffect;
import dev.hungg.effect.types.StunChanceEffect;
import dev.hungg.effect.types.SunlightBurnEffect;
import dev.hungg.effect.types.SystemModifierEffect;
import dev.hungg.effect.types.TaxEnforcerEffect;
import dev.hungg.effect.types.TerraFirmaEffect;
import dev.hungg.effect.types.TheHorseEffect;
import dev.hungg.effect.types.TimberEffect;
import dev.hungg.effect.types.TimeTravelEffect;
import dev.hungg.effect.types.TimedPostEffect;
import dev.hungg.effect.types.TntTennisEffect;
import dev.hungg.effect.types.WaterDamageBoostEffect;
import dev.hungg.effect.types.WetSocksEffect;
import dev.hungg.effect.types.WitherPowerEffect;
import dev.hungg.effect.types.WorldRuleEffect;
import dev.hungg.effect.types.ZombieMakeoverEffect;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class EffectTypes {
   private static final Map<String, EffectType> TYPES = new ConcurrentHashMap<>();
   private static final Map<String, Function<JsonObject, String>> GAME_CHECKS = new ConcurrentHashMap<>();

   private EffectTypes() {
   }

   public static void register(String name, EffectType type) {
      TYPES.put(name, type);
   }

   public static void register(String name, EffectType type, Function<JsonObject, String> gameCheck) {
      register(name, type);
      registerGameCheck(name, gameCheck);
   }

   public static void registerGameCheck(String name, Function<JsonObject, String> check) {
      GAME_CHECKS.put(name, check);
   }

   public static Set<String> names() {
      return Collections.unmodifiableSet(TYPES.keySet());
   }

   public static Effect create(String key, String type, Stacking stacking, List<JsonObject> applications) {
      EffectType factory = TYPES.get(type);
      if (factory == null) {
         throw new DataException("effect " + key + ": unknown effect type '" + type + "' (known: " + new TreeMap<>(TYPES).keySet() + ")");
      } else {
         return factory.create(key, stacking, applications);
      }
   }

   public static Effect create(Resolved resolved) {
      return create(resolved.key(), resolved.type(), resolved.stacking(), resolved.applications());
   }

   public static List<String> describe(EffectSpec spec) {
      try {
         return create("describe", spec.type(), Stacking.ADDITIVE, List.of(spec.params())).describeArgs();
      } catch (RuntimeException e) {
         return List.of();
      }
   }

   public static String validate(EffectSpec spec) {
      try {
         create("validate", spec.type(), Stacking.ADDITIVE, List.of(spec.params()));
         return null;
      } catch (DataException e) {
         return e.getMessage();
      } catch (RuntimeException e) {
         return "invalid parameters for '" + spec.type() + "': " + e;
      }
   }

   public static String validateInGame(EffectSpec spec) {
      Function<JsonObject, String> check = GAME_CHECKS.get(spec.type());
      if (check == null) {
         return null;
      }

      try {
         return check.apply(spec.params());
      } catch (RuntimeException e) {
         return "invalid parameters for '" + spec.type() + "': " + e;
      }
   }

   static {
      register("attribute", AttributeEffect::create, AttributeEffect::checkInGame);
      register("composite", CompositeEffect::create, CompositeEffect::checkInGame);
      register("entity_attribute", EntityAttributeEffect::create, EntityAttributeEffect::checkInGame);
      register("sprint_speed", SprintSpeedEffect::create);
      register("hunger_modifier", HungerModifierEffect::create);
      register("food_modifier", FoodModifierEffect::create);
      register("generous_serving", GenerousServingEffect::create);
      register("bottomless_quiver", BottomlessQuiverEffect::create);
      register("slow_cooker", SlowCookerEffect::create);
      register("wet_socks", WetSocksEffect::create);
      register("wither_power", WitherPowerEffect::create);
      register("creeper_fireworks", CreeperFireworksEffect::create);
      register("tntennis", TntTennisEffect::create);
      register("banh_mi", BanhMiEffect::create);
      register("tax_enforcer", TaxEnforcerEffect::create);
      register("time_travel", TimeTravelEffect::create);
      register("durability_modifier", DurabilityModifierEffect::create);
      register("item_restriction", ItemRestrictionEffect::create);
      register("damage_modifier", DamageModifierEffect::create);
      register("lifesteal", LifestealEffect::create);
      register("water_damage_boost", WaterDamageBoostEffect::create);
      register("kill_streak_damage", KillStreakDamageEffect::create);
      register("hit_cost", HitCostEffect::create);
      register("drop_on_hit", DropOnHitEffect::create);
      register("mob_resistance", MobResistanceEffect::create);
      register("still_damage", StillDamageEffect::create);
      register("low_health_effect", LowHealthEffect::create, LowHealthEffect::checkInGame);
      register("sunlight_burn", SunlightBurnEffect::create);
      register("aura", AuraEffect::create);
      register("aura_penalty", AuraPenaltyEffect::create);
      register("hellspawn_fire", HellspawnFireEffect::create);
      register("hellspawn_water", HellspawnWaterEffect::create);
      register("explosive_arrows", ExplosiveArrowsEffect::create);
      register("plot_armor", PlotArmorEffect::create);
      register("emerald_splash", EmeraldSplashEffect::create);
      register("double_jump", DoubleJumpEffect::create);
      register("timber", TimberEffect::create);
      register("efficient_excavator", EfficientExcavatorEffect::create);
      register("pickup_range", PickupRangeEffect::create);
      register("portable_ender_chest", PortableEnderChestEffect::create);
      register("diversity_diet", DiversityDietEffect::create);
      register("squeaky_steps", SqueakyStepsEffect::create);
      register("backstab", BackstabEffect::create);
      register("parry", ParryEffect::create);
      register("goomba_stomp", GoombaStompEffect::create);
      register("camera_shake", CameraShakeEffect::create);
      register("stun_chance", StunChanceEffect::create);
      register("big_head", BigHeadEffect::create);
      register("green_thumb", GreenThumbEffect::create);
      register("diamond_chicken", DiamondChickenEffect::create);
      register("runny_nose", RunnyNoseEffect::create);
      register("milk", MilkEffect::create);
      register("slime_truce", SlimeTruceEffect::create);
      register("plot_twist", PlotTwistEffect::create);
      register("cracking_ice", CrackingIceEffect::create);
      register("simon_says", SimonSaysEffect::create);
      register("spear_charge", SpearChargeEffect::create);
      register("no_spear_charge", NoSpearChargeEffect::create);
      register("loot_modifier", LootModifierEffect::create);
      register("drop_loss", DropLossEffect::create);
      register("randomized_run", RandomizedRunEffect::create);
      register("passive_loot", PassiveLootEffect::create);
      register("auto_smelt", AutoSmeltEffect::create);
      register("silk_touch", SilkTouchEffect::create);
      register("barter_boost", BarterBoostEffect::create);
      register("ore_swap", OreSwapEffect::create, OreSwapEffect::checkInGame);
      register("world_rule", WorldRuleEffect::create);
      register("conditional_mob_effect", ConditionalMobEffect::create, ConditionalMobEffect::checkInGame);
      register("spawn_ban", SpawnBanEffect::create, SpawnBanEffect::checkInGame);
      register("passive_rage", PassiveRageEffect::create);
      register("zombie_makeover", ZombieMakeoverEffect::create);
      register("illager_truce", IllagerTruceEffect::create);
      register("leaf_creepers", LeafCreepersEffect::create);
      register("blood_moon", BloodMoonEffect::create);
      register("sheep_explosion", SheepExplosionEffect::create);
      register("flaming_fist", FlamingFistEffect::create);
      register("flaming_touch", FlamingTouchEffect::create);
      register("sun_effect", MorningSunEffect::create, MorningSunEffect::checkInGame);
      register("sleep_reward", SleepRewardEffect::create);
      register("bed_lock", BedLockEffect::create);
      register("block_explode", BlockExplodeEffect::create);
      register("projectile_spread", ProjectileSpreadEffect::create);
      register("crystal_hits", CrystalHitsEffect::create);
      register("periodic_action", PeriodicActionEffect::create, PeriodicActionEffect::checkInGame);
      register("random_sound", RandomSoundEffect::create);
      register("timed_post_effect", TimedPostEffect::create);
      register("health_quality", HealthQualityEffect::create);
      register("cursed_stack", CurseOf36Effect::create);
      register("pharaoh_sand", PharaohSandEffect::create);
      register("only_sand", OnlySandEffect::create);
      register("the_horse", TheHorseEffect::create);
      register("terra_firma", TerraFirmaEffect::create);
      register("french_mode", FrenchModeEffect::create);
      register("door_pvp", DoorPvpEffect::create);
      register("slime_launcher", SlimeLauncherEffect::create);
      register("release_the_kraken", ReleaseTheKrakenEffect::create);
      register("system_modifier", SystemModifierEffect::create);
      register("keep_inventory", KeepInventoryEffect::create);
      register("flag", FlagEffect::create);
   }
}
