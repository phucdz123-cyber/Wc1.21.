/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.loader.api.FabricLoader
 */
package dev.hungg.data;

import dev.hungg.Wildcards;
import dev.hungg.config.ConfigIo;
import dev.hungg.config.WildcardsConfig;
import dev.hungg.data.ContentRegistry;
import dev.hungg.data.DataProblems;
import java.nio.file.Path;
import java.util.function.UnaryOperator;
import net.fabricmc.loader.api.FabricLoader;

public final class WildcardsData {
    private static volatile WildcardsConfig config = WildcardsConfig.defaults();
    private static volatile ContentRegistry content = ContentRegistry.empty();

    private WildcardsData() {
    }

    public static WildcardsConfig config() {
        return config;
    }

    public static ContentRegistry content() {
        return content;
    }

    public static String update(UnaryOperator<WildcardsConfig> change) {
        WildcardsConfig changed;
        config = changed = (WildcardsConfig)change.apply(config);
        return ConfigIo.save(WildcardsData.configFile(), changed);
    }

    public static void setConfig(WildcardsConfig newConfig) {
        config = newConfig;
    }

    static void setContent(ContentRegistry registry) {
        content = registry;
    }

    public static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("wildcards.json");
    }

    public static DataProblems reloadConfig() {
        DataProblems problems = new DataProblems();
        config = ConfigIo.loadOrCreate(WildcardsData.configFile(), problems);
        problems.logTo(Wildcards.LOGGER);
        return problems;
    }
}

