/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonParseException
 *  com.google.gson.JsonParser
 *  net.minecraft.resources.FileToIdConverter
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.packs.resources.Resource
 *  net.minecraft.server.packs.resources.ResourceManager
 *  net.minecraft.server.packs.resources.SimplePreparableReloadListener
 *  net.minecraft.util.profiling.ProfilerFiller
 */
package dev.hungg.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.hungg.Wildcards;
import dev.hungg.data.ContentParser;
import dev.hungg.data.ContentRegistry;
import dev.hungg.data.DataProblems;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.ModifierDefinition;
import dev.hungg.data.WildcardsData;
import dev.hungg.effect.EffectTypes;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class ContentLoader
extends SimplePreparableReloadListener<ContentRegistry> {
    private static final FileToIdConverter MODIFIERS = FileToIdConverter.json((String)"wildcards/modifiers");
    private static final FileToIdConverter COMBOS = FileToIdConverter.json((String)"wildcards/legendary_combos");

    protected ContentRegistry prepare(ResourceManager manager, ProfilerFiller profiler) {
        DataProblems problems = new DataProblems();
        ContentParser parser = new ContentParser(EffectTypes.names(), problems);
        List<ModifierDefinition> modifiers = ContentLoader.readAll(manager, MODIFIERS, problems, parser::modifiers).stream().filter(m -> ContentLoader.validModifier(m, problems)).toList();
        List<LegendaryCombo> combos = ContentLoader.readAll(manager, COMBOS, problems, parser::combos).stream().filter(c -> ContentLoader.validCombo(c, problems)).toList();
        ContentRegistry registry = ContentRegistry.build(modifiers, combos, problems);
        problems.logTo(Wildcards.LOGGER);
        Wildcards.LOGGER.info("Loaded {} ({} problems skipped)", (Object)registry.summary(), (Object)problems.errors().size());
        return registry;
    }

    protected void apply(ContentRegistry registry, ResourceManager manager, ProfilerFiller profiler) {
        WildcardsData.setContent(registry);
    }

    private static boolean validModifier(ModifierDefinition m, DataProblems problems) {
        for (ModifierDefinition.Tier tier : m.tiers()) {
            String error = ContentLoader.checkEffect(tier.effect());
            if (error == null) continue;
            problems.error(m.source() + " (" + m.id() + "): effect: " + error + "; modifier skipped");
            return false;
        }
        return true;
    }

    private static boolean validCombo(LegendaryCombo c, DataProblems problems) {
        for (EffectSpec spec : List.of(c.buff(), c.debuff())) {
            String error = ContentLoader.checkEffect(spec);
            if (error == null) continue;
            problems.error(c.source() + " (" + c.id() + "): effect: " + error + "; combo skipped");
            return false;
        }
        return true;
    }

    private static String checkEffect(EffectSpec spec) {
        String error = EffectTypes.validate(spec);
        return error != null ? error : EffectTypes.validateInGame(spec);
    }

    private static <T> List<T> readAll(ResourceManager manager, FileToIdConverter lister, DataProblems problems, Parse<T> parse) {
        ArrayList<T> out = new ArrayList<T>();
        TreeMap files = new TreeMap(lister.listMatchingResources(manager));
        for (Map.Entry file : files.entrySet()) {
            Identifier location = (Identifier)file.getKey();
            String source = String.valueOf(location) + " [" + ((Resource)file.getValue()).sourcePackId() + "]";
            try {
                BufferedReader reader = ((Resource)file.getValue()).openAsReader();
                try {
                    out.addAll(parse.parse(JsonParser.parseReader((Reader)reader), source, location.getNamespace()));
                }
                finally {
                    if (reader == null) continue;
                    ((Reader)reader).close();
                }
            }
            catch (JsonParseException | IOException e) {
                problems.error(source + ": could not read file: " + e.getMessage());
            }
        }
        return out;
    }

    private static interface Parse<T> {
        public List<T> parse(JsonElement var1, String var2, String var3);
    }
}

