/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.ModInitializer
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.fabricmc.fabric.api.resource.v1.ResourceLoader
 *  net.fabricmc.loader.api.FabricLoader
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.packs.PackType
 *  net.minecraft.server.packs.resources.PreparableReloadListener
 *  net.minecraft.world.level.storage.LevelResource
 *  org.slf4j.Logger
 *  org.slf4j.LoggerFactory
 */
package dev.hungg;

import dev.hungg.achievement.Achievements;
import dev.hungg.command.WildcardsCommand;
import dev.hungg.data.ContentLoader;
import dev.hungg.data.WildcardsData;
import dev.hungg.effect.EffectEvents;
import dev.hungg.effect.SandItems;
import dev.hungg.effect.SwordBlocking;
import dev.hungg.effect.WorldCurse;
import dev.hungg.network.PickNetwork;
import dev.hungg.state.PendingSeed;
import dev.hungg.state.RunState;
import dev.hungg.state.WildcardsWorldState;
import dev.hungg.trigger.Triggers;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Wildcards
implements ModInitializer {
    public static final String MOD_ID = "wildcards";
    public static final Logger LOGGER = LoggerFactory.getLogger((String)"wildcards");

    public void onInitialize() {
        String version = FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
        LOGGER.info("{} {} loaded", (Object)MOD_ID, (Object)version);
        WildcardsData.reloadConfig();
        SandItems.register();
        SwordBlocking.register();
        PickNetwork.register();
        EffectEvents.register();
        Triggers.register();
        WorldCurse.register();
        Achievements.register();
        WildcardsCommand.register();
        ResourceLoader.get((PackType)PackType.SERVER_DATA).registerReloadListener(Wildcards.id("content"), (PreparableReloadListener)new ContentLoader());
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            RunState run = WildcardsWorldState.get(server).run();
            Wildcards.applyPendingSeed(server, run);
            long seed = run.seedOrDerive(server.overworld().getSeed());
            LOGGER.info("Run state: seed={}, picks={}, cards={}, rerolls={}, progress={}", new Object[]{seed, run.pickIndex(), run.applied().size(), run.rerollPool(), run.progress()});
        });
    }

    public static void applyPendingSeed(MinecraftServer server, RunState run) {
        if (run.hasSeed() || run.pickIndex() != 0) {
            return;
        }
        Path root = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Long typed = PendingSeed.takeFor(String.valueOf(root.getFileName()));
        if (typed != null) {
            run.setSeed(typed);
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath((String)MOD_ID, (String)path);
    }
}

