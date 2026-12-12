package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRules;
import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRule;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraftforge.registries.ForgeRegistries;


public final class PageBuilder {
    public static final int PAGE_SIZE = 16;

    private PageBuilder() {}

    private static String ruleText(SpawnRule rule) {
        if (rule == null) return "";
        String value = rule.weight != null ? "=" + rule.weight : "x" + String.format(Locale.ROOT, "%.3f", rule.multiplier).replaceAll("0+$", "").replaceAll("\\.$", "");
        return rule.scope + "|" + rule.category + "|" + rule.mob + "|" + value;
    }

    public static void send(ServerPlayer sender, String requestedCategory, int requestedPage, String biomeQuery, String mobQuery, SpawnRule previewRule) {
        Registry<Biome> registry = sender.server.registryAccess().registryOrThrow(Registries.BIOME);
        String biomeFilter = biomeQuery.toLowerCase(Locale.ROOT);
        String mobFilter = mobQuery.toLowerCase(Locale.ROOT);
        List<MobCategory> categories;
        if (requestedCategory.equals("all")) {
            categories = Arrays.stream(MobCategory.values()).filter(category -> category != MobCategory.MISC).toList();
        } else {
            MobCategory category = SpawnRules.findCategory(requestedCategory);
            if (category == null) {
                MswNetwork.sendResult(sender, false, "Unknown category " + requestedCategory);
                return;
            }
            categories = List.of(category);
        }
        List<Holder<Biome>> matching = registry.holders()
                .filter(holder -> categories.stream().anyMatch(category -> !holder.value().getMobSettings().getMobs(category).unwrap().isEmpty()))
                .filter(holder -> {
                    String biomeId = holder.unwrapKey().orElseThrow().location().toString();
                    if (!biomeId.toLowerCase(Locale.ROOT).contains(biomeFilter)) return false;
                    if (mobFilter.isEmpty()) return true;
                    return categories.stream().anyMatch(category -> holder.value().getMobSettings().getMobs(category).unwrap().stream().anyMatch(data -> {
                        var mobId = ForgeRegistries.ENTITY_TYPES.getKey(data.type);
                        return mobId != null && mobId.toString().toLowerCase(Locale.ROOT).contains(mobFilter);
                    }));
                })
                .sorted(Comparator.comparing(holder -> holder.unwrapKey().orElseThrow().location().toString()))
                .map(holder -> (Holder<Biome>) holder)
                .toList();
        int totalPages = Math.max(1, (matching.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, matching.size());
        List<PagePacket.BiomeData> biomes = new ArrayList<>(Math.max(0, end - start));
        for (int i = start; i < end; i++) {
            Holder<Biome> holder = matching.get(i);
            List<PagePacket.MobData> mobs = new ArrayList<>();
            for (MobCategory category : categories) {
                SpawnRules.Plan effectivePlan = SpawnRules.plan(holder, category);
                SpawnRules.Plan previewPlan = previewRule == null ? null : previewRule.multiplier == null ? SpawnRules.planWithout(holder, category, previewRule) : SpawnRules.planWith(holder, category, previewRule);
                for (SpawnerData data : holder.value().getMobSettings().getMobs(category).unwrap()) {
                    int base = data.getWeight().asInt();
                    SpawnerData replacement = effectivePlan.replacement(data);
                    int effective = replacement == null ? base : replacement.getWeight().asInt();
                    SpawnerData previewReplacement = previewPlan == null ? null : previewPlan.replacement(data);
                    int preview = previewPlan == null ? effective : previewReplacement == null ? base : previewReplacement.getWeight().asInt();
                    var mobId = ForgeRegistries.ENTITY_TYPES.getKey(data.type);
                    if (mobId != null) mobs.add(new PagePacket.MobData(mobId.toString(), category.getName().toLowerCase(Locale.ROOT), base, effective, preview, data.minCount, data.maxCount, ruleText(effectivePlan.ruleFor(data))));
                }
            }
            biomes.add(new PagePacket.BiomeData(holder.unwrapKey().orElseThrow().location().toString(), mobs));
        }
        MswNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sender), new PagePacket(requestedCategory, page, totalPages, biomes));
    }
}
