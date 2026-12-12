package com.github.shinjoy991.mob_spawn_editor.command;

import com.github.shinjoy991.mob_spawn_editor.mechanic.access.AccessConfig;
import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnHandler;
import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = "mob_spawn_editor")
public class MswCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mse").requires(s -> s.hasPermission(AccessConfig.requiredPermissionLevel()) || s.getEntity() instanceof ServerPlayer player && AccessConfig.canEdit(player))
                .then(Commands.literal("help").executes(c -> help(c.getSource())))
                .then(Commands.literal("reload").executes(c -> reload(c.getSource())))
                .then(Commands.literal("debug")
                        .then(Commands.literal("on").executes(c -> debug(c.getSource(), true)))
                        .then(Commands.literal("off").executes(c -> debug(c.getSource(), false)))
                        .then(Commands.literal("stats").executes(c -> stats(c.getSource(), false))
                                .then(Commands.literal("reset").executes(c -> stats(c.getSource(), true))))));
    }

    private static int reply(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int help(CommandSourceStack src) {
        return reply(src, "/mse help - list commands\n/mse reload - reload the rules file and access.json\n/mse debug on|off - record spawn timing and log slow calls\n/mse debug stats [reset] - show the recorded timing\n/msec gui - open the screen from chat (client)");
    }

    private static int reload(CommandSourceStack src) {
        List<String> messages = new ArrayList<>(SpawnRules.load());
        AccessConfig.load();
        messages.add("Access settings reloaded");
        return reply(src, String.join("\n", messages));
    }

    private static int debug(CommandSourceStack src, boolean on) {
        SpawnHandler.debug = on;
        return reply(src, on ? "Debug on: spawn timing is recorded and slow calls are logged. Read it with /mse debug stats" : "Debug off");
    }

    private static int stats(CommandSourceStack src, boolean reset) {
        long calls = SpawnHandler.CALLS.sum();
        long changed = SpawnHandler.CHANGED.sum();
        String text = SpawnHandler.debug || calls > 0 ? String.format(Locale.ROOT, "calls=%d noRules=%d changed=%d avg=%.2fus avgChanged=%.2fus max=%.2fus debug=%b",
                calls, SpawnHandler.FAST_PATH.sum(), changed, calls == 0 ? 0.0 : SpawnHandler.NANOS.sum() / 1000.0 / calls,
                changed == 0 ? 0.0 : SpawnHandler.CHANGED_NANOS.sum() / 1000.0 / changed, SpawnHandler.MAX_NANOS.get() / 1000.0, SpawnHandler.debug) : "Debug is off. Run /mse debug on first, then read the timing";
        if (reset) SpawnHandler.resetStats();
        return reply(src, reset ? text + "\n(timing reset)" : text);
    }
}
