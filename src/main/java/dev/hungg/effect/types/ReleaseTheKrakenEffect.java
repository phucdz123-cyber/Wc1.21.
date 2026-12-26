/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.tags.BiomeTags
 *  net.minecraft.tags.FluidTags
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.entity.animal.fish.AbstractFish
 *  net.minecraft.world.entity.monster.ElderGuardian
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.entity.EntityTypeTest
 *  net.minecraft.world.level.storage.loot.LootContext
 *  net.minecraft.world.level.storage.loot.parameters.LootContextParams
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class ReleaseTheKrakenEffect
extends Effect
implements Hooks.EntityLoad,
Hooks.Ticking,
Hooks.Loot {
    public static final String ELDER_TAG = "wildcards_kraken";
    private static final double NEARBY_RANGE_SQR = 1024.0;
    private static final int WORK_PER_TICK = 32;
    private static final int MAX_QUEUE = 512;
    private final int maxNearby;
    private final ArrayDeque<AbstractFish> pending = new ArrayDeque();
    private final Set<ElderGuardian> elders = new HashSet<ElderGuardian>();

    private ReleaseTheKrakenEffect(String key, int maxNearby) {
        super(key);
        this.maxNearby = maxNearby;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new ReleaseTheKrakenEffect(key, f.integer("max_nearby", 6, 1, 100));
    }

    @Override
    public void onEntityLoad(EffectContext ctx, Entity entity) {
        if (entity instanceof ElderGuardian) {
            ElderGuardian elder = (ElderGuardian)entity;
            if (elder.entityTags().contains(ELDER_TAG)) {
                this.elders.add(elder);
            }
            return;
        }
        if (entity instanceof AbstractFish) {
            AbstractFish fish = (AbstractFish)entity;
            if (!(this.pending.size() >= 512 || fish.fromBucket() || fish.hasCustomName() || fish.isPersistenceRequired())) {
                this.pending.add(fish);
            }
        }
    }

    @Override
    public void tick(EffectContext ctx) {
        AbstractFish fish;
        for (int work = 0; work < 32 && (fish = this.pending.poll()) != null; ++work) {
            this.replace(fish);
        }
        if (ctx.gameTime() % 200L == 0L) {
            this.elders.removeIf(Entity::isRemoved);
        }
    }

    private void replace(AbstractFish fish) {
        ElderGuardian elder;
        Level level;
        if (fish.isRemoved() || !fish.isAlive() || !((level = fish.level()) instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        BlockPos pos = fish.blockPosition();
        if (!level2.hasChunkAt(pos) || !level2.getBiome(pos).is(BiomeTags.IS_OCEAN)) {
            return;
        }
        int near = 0;
        for (ElderGuardian e : this.elders) {
            if (e.isRemoved() || e.level() != level2 || !(e.distanceToSqr((Entity)fish) < 1024.0)) continue;
            ++near;
        }
        ElderGuardian elderGuardian = elder = near >= this.maxNearby ? null : (ElderGuardian)EntityTypes.ELDER_GUARDIAN.create((Level)level2, EntitySpawnReason.EVENT);
        if (elder != null) {
            elder.snapTo(fish.getX(), fish.getY(), fish.getZ(), fish.getYRot(), 0.0f);
            boolean roomy = level2.noCollision((Entity)elder) && level2.getFluidState(BlockPos.containing((double)elder.getX(), (double)(elder.getY() + 1.0), (double)elder.getZ())).is(FluidTags.WATER);
            elder.addTag(ELDER_TAG);
            if (roomy) {
                this.elders.add(elder);
                if (!level2.addFreshEntity((Entity)elder)) {
                    this.elders.remove(elder);
                }
            }
        }
        fish.discard();
    }

    @Override
    public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
        Entity victim = (Entity)loot.getOptional(LootContextParams.THIS_ENTITY);
        if (victim != null && victim.entityTags().contains(ELDER_TAG)) {
            drops.removeIf(stack -> stack.is((Object)Items.WET_SPONGE));
        }
    }

    @Override
    public void remove(EffectContext ctx) {
        this.pending.clear();
        this.elders.clear();
        for (ServerLevel level : ctx.server().getAllLevels()) {
            for (ElderGuardian elder : level.getEntities((EntityTypeTest)EntityTypes.ELDER_GUARDIAN, e -> e.entityTags().contains(ELDER_TAG))) {
                elder.discard();
            }
        }
    }
}

