package dev.hungg.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.hungg.Wildcards;
import dev.hungg.effect.EffectTypes;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class ContentLoader extends SimplePreparableReloadListener<ContentRegistry> {
   private static final FileToIdConverter MODIFIERS = FileToIdConverter.json("wildcards/modifiers");
   private static final FileToIdConverter COMBOS = FileToIdConverter.json("wildcards/legendary_combos");

   protected ContentRegistry prepare(ResourceManager manager, ProfilerFiller profiler) {
      DataProblems problems = new DataProblems();
      ContentParser parser = new ContentParser(EffectTypes.names(), problems);
      List<ModifierDefinition> modifiers = readAll(manager, MODIFIERS, problems, parser::modifiers).stream().filter(m -> validModifier(m, problems)).toList();
      List<LegendaryCombo> combos = readAll(manager, COMBOS, problems, parser::combos).stream().filter(c -> validCombo(c, problems)).toList();
      ContentRegistry registry = ContentRegistry.build(modifiers, combos, problems);
      problems.logTo(Wildcards.LOGGER);
      Wildcards.LOGGER.info("Loaded {} ({} problems skipped)", registry.summary(), problems.errors().size());
      return registry;
   }

   protected void apply(ContentRegistry registry, ResourceManager manager, ProfilerFiller profiler) {
      WildcardsData.setContent(registry);
   }

   private static boolean validModifier(ModifierDefinition m, DataProblems problems) {
      for (ModifierDefinition.Tier tier : m.tiers()) {
         String error = checkEffect(tier.effect());
         if (error != null) {
            problems.error(m.source() + " (" + m.id() + "): effect: " + error + "; modifier skipped");
            return false;
         }
      }

      return true;
   }

   private static boolean validCombo(LegendaryCombo c, DataProblems problems) {
      for (EffectSpec spec : List.of(c.buff(), c.debuff())) {
         String error = checkEffect(spec);
         if (error != null) {
            problems.error(c.source() + " (" + c.id() + "): effect: " + error + "; combo skipped");
            return false;
         }
      }

      return true;
   }

   private static String checkEffect(EffectSpec spec) {
      String error = EffectTypes.validate(spec);
      return error != null ? error : EffectTypes.validateInGame(spec);
   }

   private static <T> List<T> readAll(ResourceManager manager, FileToIdConverter lister, DataProblems problems, ContentLoader.Parse<T> parse) {
      List<T> out = new ArrayList<>();
      Map<Identifier, Resource> files = new TreeMap<>(lister.listMatchingResources(manager));

      for (Entry<Identifier, Resource> file : files.entrySet()) {
         Identifier location = file.getKey();
         String source = location + " [" + file.getValue().sourcePackId() + "]";

         try (Reader reader = file.getValue().openAsReader()) {
            out.addAll(parse.parse(JsonParser.parseReader(reader), source, location.getNamespace()));
         } catch (IOException | JsonParseException e) {
            problems.error(source + ": could not read file: " + e.getMessage());
         }
      }

      return out;
   }

   private interface Parse<T> {
      List<T> parse(JsonElement var1, String var2, String var3);
   }
}
