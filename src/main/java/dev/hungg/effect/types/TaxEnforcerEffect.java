/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.world.entity.npc.villager.Villager
 *  net.minecraft.world.entity.npc.villager.VillagerProfession
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.entity.EntityTypeTest
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.entity.EntityTypeTest;

public final class TaxEnforcerEffect
extends Effect
implements Hooks.Ticking {
    private static final int SCAN_EVERY = 20;
    private final int count;
    private final int intervalTicks;

    private TaxEnforcerEffect(String key, int count, int intervalTicks) {
        super(key);
        this.count = count;
        this.intervalTicks = intervalTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new TaxEnforcerEffect(key, (int)Math.round(Params.sum(key, applications, "count", 1.0, 1.0, 64.0)), f.integer("interval_seconds", 60, 1, 3600) * 20);
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        if (now % 20L != 0L) {
            return;
        }
        for (ServerLevel level : ctx.server().getAllLevels()) {
            TaxEnforcerEffect.collect(level, now, this.intervalTicks, this.count);
        }
    }

    public static int collect(ServerLevel level, long now, int intervalTicks, int count) {
        int paid = 0;
        for (Villager villager : level.getEntities(EntityTypeTest.forClass(Villager.class), v -> true)) {
            if (!villager.isAlive() || villager.isBaby() || !TaxEnforcerEffect.hasJob(villager) || Math.floorMod(now + (long)villager.getUUID().hashCode(), (long)intervalTicks) >= 20L) continue;
            villager.spawnAtLocation(level, new ItemStack((ItemLike)Items.EMERALD, count));
            ++paid;
        }
        return paid;
    }

    private static boolean hasJob(Villager villager) {
        Holder profession = villager.getVillagerData().profession();
        return !profession.is(VillagerProfession.NONE) && !profession.is(VillagerProfession.NITWIT);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.count), Fmt.num((double)this.intervalTicks / 20.0));
    }
}

