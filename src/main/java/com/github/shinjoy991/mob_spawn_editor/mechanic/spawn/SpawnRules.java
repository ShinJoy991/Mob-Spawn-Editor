package com.github.shinjoy991.mob_spawn_editor.mechanic.spawn;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SpawnRules {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("mob_spawn_editor").resolve("spawn_overrides.json");
    private static final Map<PlanKey, Plan> PLANS = new ConcurrentHashMap<>();
    private static volatile List<SpawnRule> rules = List.of();

    private record PlanKey(ResourceLocation biome, MobCategory category) {}

    private static class RuleFile {
        int format = 1;
        List<SpawnRule> rules = new ArrayList<>();
    }

    public static List<SpawnRule> getRules() {
        return rules;
    }

    public static MobCategory findCategory(String name) {
        for (MobCategory category : MobCategory.values()) {
            if (category.getName().equalsIgnoreCase(name)) return category;
        }
        return null;
    }

    public static List<String> load() {
        List<String> messages = new ArrayList<>();
        if (!Files.exists(FILE)) {
            rules = List.of();
            clearPlans();
            save();
            messages.add("Created empty " + FILE);
            return messages;
        }
        List<SpawnRule> loaded = new ArrayList<>();
        try {
            RuleFile file = GSON.fromJson(Files.readString(FILE), RuleFile.class);
            if (file != null && file.format > 1) messages.add("Rules file format " + file.format + " is newer than this version of the mod understands");
            if (file != null && file.rules != null) {
                for (int i = 0; i < file.rules.size(); i++) {
                    String error = validate(file.rules.get(i));
                    if (error == null) loaded.add(file.rules.get(i));
                    else messages.add("Rule #" + (i + 1) + " skipped: " + error);
                }
            }
        } catch (IOException | RuntimeException e) {
            messages.add("Failed to read " + FILE + ", keeping old rules: " + e);
            return messages;
        }
        rules = List.copyOf(loaded);
        clearPlans();
        messages.add(0, "Loaded " + loaded.size() + " rules from " + FILE);
        return messages;
    }

    public static String validate(SpawnRule r) {
        if (r == null) return "empty entry";
        if (r.scope == null || r.category == null || r.mob == null) return "scope, category and mob must be set";
        if ((r.multiplier == null) == (r.weight == null)) return "set exactly one of multiplier or weight";
        if (r.multiplier != null && (r.multiplier.isNaN() || r.multiplier.isInfinite() || r.multiplier < 0)) return "multiplier must be >= 0";
        if (r.weight != null && r.weight < 0) return "weight must be >= 0";
        if (!r.category.equals("*") && findCategory(r.category) == null) return "unknown category " + r.category;
        if (!r.scope.equals("*") && ResourceLocation.tryParse(r.scope.startsWith("#") ? r.scope.substring(1) : r.scope) == null) return "bad scope " + r.scope;
        if (r.mob.startsWith("@")) {
            if (r.mob.length() < 2) return "bad mob " + r.mob;
        } else if (!r.mob.equals("*")) {
            ResourceLocation id = ResourceLocation.tryParse(r.mob);
            if (id == null || !ForgeRegistries.ENTITY_TYPES.containsKey(id)) return "unknown mob " + r.mob;
        }
        return null;
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            RuleFile file = new RuleFile();
            file.rules = new ArrayList<>(rules);
            Files.writeString(FILE, GSON.toJson(file));
        } catch (IOException e) {
            LOGGER.error("[MSE] Failed to save {}", FILE, e);
        }
    }

    public static void putRule(SpawnRule rule) {
        List<SpawnRule> list = new ArrayList<>(rules);
        list.removeIf(r -> r.scope.equals(rule.scope) && r.category.equals(rule.category) && r.mob.equals(rule.mob));
        list.add(rule);
        rules = List.copyOf(list);
        clearPlans();
        save();
    }

    public static boolean removeRule(String scope, String category, String mob) {
        List<SpawnRule> list = new ArrayList<>(rules);
        boolean removed = list.removeIf(r -> r.scope.equals(scope) && r.category.equals(category) && r.mob.equals(mob));
        if (removed) {
            rules = List.copyOf(list);
            clearPlans();
            save();
        }
        return removed;
    }

    public static void clearPlans() {
        PLANS.clear();
    }

    public static Plan plan(Holder<Biome> biome, MobCategory category) {
        if (rules.isEmpty()) return Plan.EMPTY;
        Optional<ResourceKey<Biome>> key = biome.unwrapKey();
        if (key.isEmpty()) return Plan.EMPTY;
        ResourceLocation biomeId = key.get().location();
        return PLANS.computeIfAbsent(new PlanKey(biomeId, category), k -> buildPlan(rules, biome, biomeId, category));
    }

    private static Plan buildPlan(List<SpawnRule> all, Holder<Biome> biome, ResourceLocation biomeId, MobCategory category) {
        List<int[]> ranked = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            SpawnRule r = all.get(i);
            if (!r.category.equals("*") && !r.category.equalsIgnoreCase(category.getName())) continue;
            int scopeRank;
            if (r.scope.equals("*")) {
                scopeRank = 0;
            } else if (r.scope.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(r.scope.substring(1));
                if (tag == null || !biome.is(TagKey.create(Registries.BIOME, tag))) continue;
                scopeRank = 1;
            } else {
                if (!r.scope.equals(biomeId.toString())) continue;
                scopeRank = 2;
            }
            int mobRank = r.mob.equals("*") ? 0 : r.mob.startsWith("@") ? 1 : 2;
            ranked.add(new int[]{i, mobRank * 3 + scopeRank});
        }
        ranked.sort((a, b) -> a[1] != b[1] ? Integer.compare(b[1], a[1]) : Integer.compare(b[0], a[0]));
        List<SpawnRule> applicable = new ArrayList<>();
        for (int[] entry : ranked) applicable.add(all.get(entry[0]));
        return applicable.isEmpty() ? Plan.EMPTY : new Plan(applicable);
    }

    public static Plan planWith(Holder<Biome> biome, MobCategory category, SpawnRule extra) {
        Optional<ResourceKey<Biome>> key = biome.unwrapKey();
        if (key.isEmpty()) return Plan.EMPTY;
        List<SpawnRule> all = new ArrayList<>(rules);
        all.removeIf(r -> r.scope.equals(extra.scope) && r.category.equals(extra.category) && r.mob.equals(extra.mob));
        all.add(extra);
        return buildPlan(all, biome, key.get().location(), category);
    }

    public static Plan planWithout(Holder<Biome> biome, MobCategory category, SpawnRule target) {
        Optional<ResourceKey<Biome>> key = biome.unwrapKey();
        if (key.isEmpty()) return Plan.EMPTY;
        List<SpawnRule> all = new ArrayList<>(rules);
        all.removeIf(r -> r.scope.equals(target.scope) && r.category.equals(target.category) && r.mob.equals(target.mob));
        return buildPlan(all, biome, key.get().location(), category);
    }

    public static int newWeight(SpawnRule rule, int weight) {
        if (rule.weight != null) return rule.weight;
        return weight == 0 || rule.multiplier == 0 ? 0 : Math.max(1, (int) Math.round(weight * rule.multiplier));
    }

    public static class Plan {
        public static final Plan EMPTY = new Plan(List.of());
        private final List<SpawnRule> applicable;
        private final Map<SpawnerData, SpawnerData> cache = new ConcurrentHashMap<>();

        Plan(List<SpawnRule> applicable) {
            this.applicable = applicable;
        }

        public boolean isEmpty() {
            return applicable.isEmpty();
        }

        public SpawnRule ruleFor(SpawnerData data) {
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(data.type);
            if (id == null) return null;
            for (SpawnRule r : applicable) {
                if (r.mob.equals("*")) return r;
                if (r.mob.startsWith("@") ? id.getNamespace().equals(r.mob.substring(1)) : id.toString().equals(r.mob)) return r;
            }
            return null;
        }

        public SpawnerData replacement(SpawnerData data) {
            SpawnerData result = cache.computeIfAbsent(data, this::compute);
            return result == data ? null : result;
        }

        private SpawnerData compute(SpawnerData data) {
            SpawnRule rule = ruleFor(data);
            if (rule == null) return data;
            int weight = data.getWeight().asInt();
            int newWeight = newWeight(rule, weight);
            return newWeight == weight ? data : new SpawnerData(data.type, newWeight, data.minCount, data.maxCount);
        }
    }
}
