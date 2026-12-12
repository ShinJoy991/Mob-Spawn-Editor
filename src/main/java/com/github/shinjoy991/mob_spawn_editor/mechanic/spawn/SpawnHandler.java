package com.github.shinjoy991.mob_spawn_editor.mechanic.spawn;

import com.github.shinjoy991.mob_spawn_editor.mechanic.access.AccessConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

@Mod.EventBusSubscriber(modid = "mob_spawn_editor")
public class SpawnHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static volatile boolean debug;
    public static final LongAdder CALLS = new LongAdder();
    public static final LongAdder FAST_PATH = new LongAdder();
    public static final LongAdder CHANGED = new LongAdder();
    public static final LongAdder NANOS = new LongAdder();
    public static final LongAdder CHANGED_NANOS = new LongAdder();
    public static final AtomicLong MAX_NANOS = new AtomicLong();
    private static final long SLOW_NANOS = 2_000_000L;
    private static final AtomicInteger SLOW_LOGGED = new AtomicInteger();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        long start = debug ? System.nanoTime() : 0L;
        SpawnRules.Plan plan = SpawnRules.plan(event.getLevel().getBiome(event.getPos()), event.getMobCategory());
        long planTime = debug ? System.nanoTime() - start : 0L;
        boolean changed = false;
        if (!plan.isEmpty()) {
            for (SpawnerData data : new ArrayList<>(event.getSpawnerDataList())) {
                SpawnerData replacement = plan.replacement(data);
                if (replacement != null) {
                    event.removeSpawnerData(data);
                    event.addSpawnerData(replacement);
                    changed = true;
                }
            }
        }
        if (!debug || start == 0L) return;
        long time = System.nanoTime() - start;
        CALLS.increment();
        NANOS.add(time);
        MAX_NANOS.accumulateAndGet(time, Math::max);
        if (time > SLOW_NANOS && SLOW_LOGGED.incrementAndGet() <= 20) LOGGER.warn("[MSE] slow spawn call {}us (plan {}us, apply {}us) biome={} category={} entries={} changed={}", time / 1000, planTime / 1000, (time - planTime) / 1000, event.getLevel().getBiome(event.getPos()).unwrapKey().map(key -> key.location().toString()).orElse("?"), event.getMobCategory().getName(), event.getSpawnerDataList().size(), changed);
        if (changed) {
            CHANGED.increment();
            CHANGED_NANOS.add(time);
        } else if (plan.isEmpty()) {
            FAST_PATH.increment();
        }
    }

    public static void resetStats() {
        CALLS.reset();
        FAST_PATH.reset();
        CHANGED.reset();
        NANOS.reset();
        CHANGED_NANOS.reset();
        MAX_NANOS.set(0);
        SLOW_LOGGED.set(0);
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        for (String message : SpawnRules.load()) LOGGER.info("[MSE] {}", message);
        AccessConfig.load();
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        SpawnRules.clearPlans();
    }
}
