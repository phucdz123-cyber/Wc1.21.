/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.effect;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectType;
import dev.hungg.effect.Resolved;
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
    private static final Map<String, EffectType> TYPES = new ConcurrentHashMap<String, EffectType>();
    private static final Map<String, Function<JsonObject, String>> GAME_CHECKS = new ConcurrentHashMap<String, Function<JsonObject, String>>();

    private EffectTypes() {
    }

    public static void register(String name, EffectType type) {
        TYPES.put(name, type);
    }

    public static void register(String name, EffectType type, Function<JsonObject, String> gameCheck) {
        EffectTypes.register(name, type);
        EffectTypes.registerGameCheck(name, gameCheck);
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
            throw new DataException("effect " + key + ": unknown effect type '" + type + "' (known: " + String.valueOf(new TreeMap<String, EffectType>(TYPES).keySet()) + ")");
        }
        return factory.create(key, stacking, applications);
    }

    public static Effect create(Resolved resolved) {
        return EffectTypes.create(resolved.key(), resolved.type(), resolved.stacking(), resolved.applications());
    }

    public static List<String> describe(EffectSpec spec) {
        try {
            return EffectTypes.create("describe", spec.type(), Stacking.ADDITIVE, List.of(spec.params())).describeArgs();
        }
        catch (RuntimeException e) {
            return List.of();
        }
    }

    public static String validate(EffectSpec spec) {
        try {
            EffectTypes.create("validate", spec.type(), Stacking.ADDITIVE, List.of(spec.params()));
            return null;
        }
        catch (DataException e) {
            return e.getMessage();
        }
        catch (RuntimeException e) {
            return "invalid parameters for '" + spec.type() + "': " + String.valueOf(e);
        }
    }

    public static String validateInGame(EffectSpec spec) {
        Function<JsonObject, String> check = GAME_CHECKS.get(spec.type());
        if (check == null) {
            return null;
        }
        try {
            return check.apply(spec.params());
        }
        catch (RuntimeException e) {
            return "invalid parameters for '" + spec.type() + "': " + String.valueOf(e);
        }
    }

    static {
        EffectTypes.register("attribute", AttributeEffect::create, AttributeEffect::checkInGame);
        EffectTypes.register("composite", CompositeEffect::create, CompositeEffect::checkInGame);
        EffectTypes.register("entity_attribute", EntityAttributeEffect::create, EntityAttributeEffect::checkInGame);
        EffectTypes.register("sprint_speed", SprintSpeedEffect::create);
        EffectTypes.register("hunger_modifier", HungerModifierEffect::create);
        EffectTypes.register("food_modifier", FoodModifierEffect::create);
        EffectTypes.register("generous_serving", GenerousServingEffect::create);
        EffectTypes.register("bottomless_quiver", BottomlessQuiverEffect::create);
        EffectTypes.register("slow_cooker", SlowCookerEffect::create);
        EffectTypes.register("wet_socks", WetSocksEffect::create);
        EffectTypes.register("wither_power", WitherPowerEffect::create);
        EffectTypes.register("creeper_fireworks", CreeperFireworksEffect::create);
        EffectTypes.register("tntennis", TntTennisEffect::create);
        EffectTypes.register("banh_mi", BanhMiEffect::create);
        EffectTypes.register("tax_enforcer", TaxEnforcerEffect::create);
        EffectTypes.register("time_travel", TimeTravelEffect::create);
        EffectTypes.register("durability_modifier", DurabilityModifierEffect::create);
        EffectTypes.register("item_restriction", ItemRestrictionEffect::create);
        EffectTypes.register("damage_modifier", DamageModifierEffect::create);
        EffectTypes.register("lifesteal", LifestealEffect::create);
        EffectTypes.register("water_damage_boost", WaterDamageBoostEffect::create);
        EffectTypes.register("kill_streak_damage", KillStreakDamageEffect::create);
        EffectTypes.register("hit_cost", HitCostEffect::create);
        EffectTypes.register("drop_on_hit", DropOnHitEffect::create);
        EffectTypes.register("mob_resistance", MobResistanceEffect::create);
        EffectTypes.register("still_damage", StillDamageEffect::create);
        EffectTypes.register("low_health_effect", LowHealthEffect::create, LowHealthEffect::checkInGame);
        EffectTypes.register("sunlight_burn", SunlightBurnEffect::create);
        EffectTypes.register("aura", AuraEffect::create);
        EffectTypes.register("aura_penalty", AuraPenaltyEffect::create);
        EffectTypes.register("hellspawn_fire", HellspawnFireEffect::create);
        EffectTypes.register("hellspawn_water", HellspawnWaterEffect::create);
        EffectTypes.register("explosive_arrows", ExplosiveArrowsEffect::create);
        EffectTypes.register("plot_armor", PlotArmorEffect::create);
        EffectTypes.register("emerald_splash", EmeraldSplashEffect::create);
        EffectTypes.register("double_jump", DoubleJumpEffect::create);
        EffectTypes.register("timber", TimberEffect::create);
        EffectTypes.register("efficient_excavator", EfficientExcavatorEffect::create);
        EffectTypes.register("pickup_range", PickupRangeEffect::create);
        EffectTypes.register("portable_ender_chest", PortableEnderChestEffect::create);
        EffectTypes.register("diversity_diet", DiversityDietEffect::create);
        EffectTypes.register("squeaky_steps", SqueakyStepsEffect::create);
        EffectTypes.register("backstab", BackstabEffect::create);
        EffectTypes.register("parry", ParryEffect::create);
        EffectTypes.register("goomba_stomp", GoombaStompEffect::create);
        EffectTypes.register("camera_shake", CameraShakeEffect::create);
        EffectTypes.register("stun_chance", StunChanceEffect::create);
        EffectTypes.register("big_head", BigHeadEffect::create);
        EffectTypes.register("green_thumb", GreenThumbEffect::create);
        EffectTypes.register("diamond_chicken", DiamondChickenEffect::create);
        EffectTypes.register("runny_nose", RunnyNoseEffect::create);
        EffectTypes.register("milk", MilkEffect::create);
        EffectTypes.register("slime_truce", SlimeTruceEffect::create);
        EffectTypes.register("plot_twist", PlotTwistEffect::create);
        EffectTypes.register("cracking_ice", CrackingIceEffect::create);
        EffectTypes.register("simon_says", SimonSaysEffect::create);
        EffectTypes.register("spear_charge", SpearChargeEffect::create);
        EffectTypes.register("no_spear_charge", NoSpearChargeEffect::create);
        EffectTypes.register("loot_modifier", LootModifierEffect::create);
        EffectTypes.register("drop_loss", DropLossEffect::create);
        EffectTypes.register("randomized_run", RandomizedRunEffect::create);
        EffectTypes.register("passive_loot", PassiveLootEffect::create);
        EffectTypes.register("auto_smelt", AutoSmeltEffect::create);
        EffectTypes.register("silk_touch", SilkTouchEffect::create);
        EffectTypes.register("barter_boost", BarterBoostEffect::create);
        EffectTypes.register("ore_swap", OreSwapEffect::create, OreSwapEffect::checkInGame);
        EffectTypes.register("world_rule", WorldRuleEffect::create);
        EffectTypes.register("conditional_mob_effect", ConditionalMobEffect::create, ConditionalMobEffect::checkInGame);
        EffectTypes.register("spawn_ban", SpawnBanEffect::create, SpawnBanEffect::checkInGame);
        EffectTypes.register("passive_rage", PassiveRageEffect::create);
        EffectTypes.register("zombie_makeover", ZombieMakeoverEffect::create);
        EffectTypes.register("illager_truce", IllagerTruceEffect::create);
        EffectTypes.register("leaf_creepers", LeafCreepersEffect::create);
        EffectTypes.register("blood_moon", BloodMoonEffect::create);
        EffectTypes.register("sheep_explosion", SheepExplosionEffect::create);
        EffectTypes.register("flaming_fist", FlamingFistEffect::create);
        EffectTypes.register("flaming_touch", FlamingTouchEffect::create);
        EffectTypes.register("sun_effect", MorningSunEffect::create, MorningSunEffect::checkInGame);
        EffectTypes.register("sleep_reward", SleepRewardEffect::create);
        EffectTypes.register("bed_lock", BedLockEffect::create);
        EffectTypes.register("block_explode", BlockExplodeEffect::create);
        EffectTypes.register("projectile_spread", ProjectileSpreadEffect::create);
        EffectTypes.register("crystal_hits", CrystalHitsEffect::create);
        EffectTypes.register("periodic_action", PeriodicActionEffect::create, PeriodicActionEffect::checkInGame);
        EffectTypes.register("random_sound", RandomSoundEffect::create);
        EffectTypes.register("timed_post_effect", TimedPostEffect::create);
        EffectTypes.register("health_quality", HealthQualityEffect::create);
        EffectTypes.register("cursed_stack", CurseOf36Effect::create);
        EffectTypes.register("pharaoh_sand", PharaohSandEffect::create);
        EffectTypes.register("only_sand", OnlySandEffect::create);
        EffectTypes.register("the_horse", TheHorseEffect::create);
        EffectTypes.register("terra_firma", TerraFirmaEffect::create);
        EffectTypes.register("french_mode", FrenchModeEffect::create);
        EffectTypes.register("door_pvp", DoorPvpEffect::create);
        EffectTypes.register("slime_launcher", SlimeLauncherEffect::create);
        EffectTypes.register("release_the_kraken", ReleaseTheKrakenEffect::create);
        EffectTypes.register("system_modifier", SystemModifierEffect::create);
        EffectTypes.register("keep_inventory", KeepInventoryEffect::create);
        EffectTypes.register("flag", FlagEffect::create);
    }
}

