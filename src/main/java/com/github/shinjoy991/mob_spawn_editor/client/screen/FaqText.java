package com.github.shinjoy991.mob_spawn_editor.client.screen;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class FaqText {
    private static final List<String[]> ALL = List.of(
            new String[]{"What is a spawn weight?", "When the game picks a mob to spawn, it chooses from the list of that biome and category. A mob's weight is its share of that list. Weight 100 in a total of 400 means one pick in four."},
            new String[]{"What does % of pool mean?", "A mob's weight divided by the total of its category in this biome. It is not the chance of seeing the mob, because the spawn cap and the light, block and height rules also decide whether a spawn happens."},
            new String[]{"What is the spawn cap?", "Each category (monster, creature, ambient and so on) has a limit on how many of its mobs can exist near the players. In vanilla the monster limit is about 70 for a full area, creatures 10, ambient 15, and other mods can change them. When the limit is full, no more of that category spawns."},
            new String[]{"Why does a lower weight not reduce the number of mobs?", "Weights change the mix, not the amount. If zombies become rarer, the other mobs of the same category fill the same limit. Reducing the total needs a change of the cap, which this mod does not do."},
            new String[]{"What does weight 0 do?", "The mob is never picked by natural spawning in that scope. It does not stop spawners, spawn eggs, commands, breeding, raids or mods that spawn mobs with their own code."},
            new String[]{"Why are some mobs missing from the list?", "Only mobs in a biome's natural spawn list appear. Mobs that come from structures, spawners or a mod's own code are not in it. Structure spawn lists are not shown yet."},
            new String[]{"What are Base, Now and Rule?", "Base is the biome's value without this mod. Now is the value with your rules and your unsaved edits. Rule shows which saved rule decides this mob in this biome."},
            new String[]{"What do * and ~ mean?", "* means the weight differs from base and is saved. ~ means an unsaved edit, press Save."},
            new String[]{"How do I open the screen?", "Press N (change it in Controls under Mob Spawn Editor) or run /msec gui. The server must have the mod and you need permission, see the questions below."},
            new String[]{"How do I change one mob?", "In the Weights view pick a biome and a mob, move the slider or type a number and press Enter, then press Save. Nothing is sent to the server before Save. Undo and Redo work until you save, and Discard drops all unsaved edits."},
            new String[]{"What do Ban here, Ban all and Reset do?", "Ban here sets the weight to 0 in this biome. Ban all stages a rule with weight 0 for this mob in every biome of its category, and the button becomes Unban all once it is saved. Reset removes this biome's own rule for the mob. A rule for the same mob in one biome still beats Ban all, so you can allow it in one biome. Ban all also beats batch rules, because a rule for one mob beats a rule for a whole mod (see the priority questions)."},
            new String[]{"What does a factor like x0.5 multiply?", "The base weight of the mob, not its current value. It replaces the earlier rule of the same scope. Results are rounded to a whole number with a minimum of 1."},
            new String[]{"What is the Batch tab?", "It applies one factor to every mob of a mod, in this biome or in all biomes. Preview shows the real result, Apply saves it, and Remove first previews deleting the rule, then Apply confirms."},
            new String[]{"How does the Mods view work?", "Pick a biome and a category, then click a mod. Type the share of the pool you want for it and press Enter. The screen computes a factor from the base weights and previews the closest reachable share. Apply saves a rule for that mod. Mobs that have their own rule keep it, and a mod that has the whole pool cannot change."},
            new String[]{"What does the Rules view do?", "It lists every saved rule. Double-click a row or press Details to change its type and value or to delete it. A rule is identified by its scope, category and mob, so those cannot be edited there."},
            new String[]{"Which rule wins when several match?", "Only one rule decides each mob and rules never add up. A rule for a specific mob beats a rule for a whole mod, which beats an all-mobs rule. If that ties, the narrower scope wins (biome, then tag, then all biomes), and if still tied the later rule in the file wins."},
            new String[]{"What is the full priority order?", "From strongest to weakest: 1. one mob in one biome, 2. one mob in a biome tag, 3. one mob in all biomes (this includes Ban all), 4. a whole mod in one biome, 5. a whole mod in a tag, 6. a whole mod in all biomes, 7. all mobs in one biome, 8. all mobs in a tag, 9. all mobs in all biomes. Only the strongest matching rule is used. Equal strength: the later rule in the file wins. A rule applies to the category it names, or to every category with *."},
            new String[]{"Where are the rules saved?", "In config/mob_spawn_editor/spawn_overrides.json of this instance, shared by all worlds. You can edit it by hand and run /mse reload. In singleplayer the Rules view has an Open folder button."},
            new String[]{"What does the rules file look like?", "A list of rules inside {\"format\": 1, \"rules\": [...]}. Each rule has a scope (* for all biomes, a biome id, or a tag like #minecraft:is_forest), a category (* or monster, creature, ambient, axolotls, underground_water_creature, water_creature, water_ambient), a mob (* for all, @modid for a whole mod, or modid:mob) and either weight or multiplier. Run /mse reload after editing."},
            new String[]{"How do I set one mob in every biome?", "Use Ban all for weight 0. For other values write a rule with scope * in the file, because the screen edits one biome at a time. Tags like #minecraft:is_forest also work in the file but are not listed in the screen yet."},
            new String[]{"How do I undo a batch rule?", "In the Batch tab or the Mods view press Remove, check the preview and press Apply. Or delete the rule in the Rules view."},
            new String[]{"Who can open this screen?", "Players with the required permission level (default 2, operators) and the editors listed in the Access view. In singleplayer the world owner can open it unless singleplayerOwnerAccess is set to false in access.json. The server checks every request."},
            new String[]{"How do I let pack makers edit without making them operators?", "Open the Access view as an owner (permission level 4) and add them as editors, or change the required permission level. Both are saved in access.json next to the rules file. Only level 4 or the console can change access."},
            new String[]{"Do players need the mod?", "No. Players without the mod can join and play normally. Only the people who edit need it, and the server needs it."},
            new String[]{"How do I ship my settings with a modpack?", "Copy config/mob_spawn_editor/spawn_overrides.json, and access.json if you want, into the pack's config folder. Players get the rules automatically. The file is read when a world or server starts and by /mse reload."},
            new String[]{"How do I edit a dedicated server?", "Join as an operator or editor with the mod installed and press N, or edit the file on the server and run /mse reload. The Open folder button only works in singleplayer."},
            new String[]{"Is it safe to remove the mod?", "Yes. It adds no blocks, items or entities and changes no world data. Without it, spawns go back to normal. Mobs that already exist are never touched, only the choice of mob for new natural spawns changes."},
            new String[]{"What if another mod changes spawns too?", "Mods that change spawn lists while the game runs can make the real result differ from the base shown here. Our changes are applied after them, and absolute weights are the safest choice."},
            new String[]{"What commands exist?", "/mse help lists them. /mse reload reloads the rules file and access.json. /mse debug on or off records timing and logs slow calls, and /mse debug stats [reset] shows it. /msec gui opens the screen from chat."},
            new String[]{"What do the debug numbers mean?", "calls is how often the game asked for a spawn list, noRules those with no matching rule, changed those this mod modified. avg and avgChanged are the average time per call in microseconds and max is the slowest call. While debug is on, a call above 2 ms writes a [MSE] slow spawn call line to the log."},
            new String[]{"Does it slow the game?", "In a stress test with constant spawning it used about 1 percent of a tick. Debug is off by default and then costs nothing."},
            new String[]{"How do I report a problem?", "Run /mse debug on, reproduce it, run /mse debug stats, and send latest.log, your spawn_overrides.json and the numbers together with the mod list."}
    );

    private static final List<String[]> NO_MATCH = Collections.singletonList(new String[]{"No question matches your search", "Try another word, for example weight, rule, cap, ban or reload."});
    private static String query = "";
    private static String cachedQuery;
    private static List<String[]> cached = ALL;

    public static final List<String[]> ENTRIES = new AbstractList<>() {
        @Override
        public String[] get(int index) {
            return current().get(index);
        }

        @Override
        public int size() {
            return current().size();
        }
    };

    public static void setQuery(String value) {
        query = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static List<String[]> current() {
        if (query.equals(cachedQuery)) return cached;
        List<String[]> result = new ArrayList<>();
        if (query.isEmpty()) {
            result = ALL;
        } else {
            String[] words = query.split("\\s+");
            for (String[] entry : ALL) {
                String text = (entry[0] + " " + entry[1]).toLowerCase(Locale.ROOT);
                boolean all = true;
                for (String word : words) {
                    if (!text.contains(word)) all = false;
                }
                if (all) result.add(entry);
            }
            if (result.isEmpty()) result = NO_MATCH;
        }
        cached = result;
        cachedQuery = query;
        return result;
    }

    private FaqText() {}
}
