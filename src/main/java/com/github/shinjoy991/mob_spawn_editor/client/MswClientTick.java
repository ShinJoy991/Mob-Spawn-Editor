package com.github.shinjoy991.mob_spawn_editor.client;

import com.github.shinjoy991.mob_spawn_editor.MobSpawnEditor;
import com.github.shinjoy991.mob_spawn_editor.client.screen.MswScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MobSpawnEditor.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MswClientTick {
    private MswClientTick() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !MswKeyBindings.OPEN_SCREEN.consumeClick()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientGate.serverHasMod()) {
            if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal("This server does not have Mob Spawn Editor"), false);
            return;
        }
        minecraft.setScreen(new MswScreen());
    }
}
