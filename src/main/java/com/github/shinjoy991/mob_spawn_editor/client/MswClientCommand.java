package com.github.shinjoy991.mob_spawn_editor.client;

import com.github.shinjoy991.mob_spawn_editor.MobSpawnEditor;
import com.github.shinjoy991.mob_spawn_editor.client.screen.MswScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MobSpawnEditor.MODID, value = Dist.CLIENT)
public final class MswClientCommand {
    private MswClientCommand() {}

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("msec").then(Commands.literal("gui").executes(context -> openGui(context.getSource()))));
    }

    private static int openGui(CommandSourceStack source) {
        if (!ClientGate.serverHasMod()) {
            source.sendFailure(Component.literal("This server does not have Mob Spawn Editor"));
            return 0;
        }
        Minecraft.getInstance().setScreen(new MswScreen());
        return 1;
    }
}
