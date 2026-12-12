package com.github.shinjoy991.mob_spawn_editor.client;

import com.github.shinjoy991.mob_spawn_editor.MobSpawnEditor;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = MobSpawnEditor.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MswKeyBindings {
    public static final KeyMapping OPEN_SCREEN = new KeyMapping("Open Mob Spawn Editor", GLFW.GLFW_KEY_N, "Mob Spawn Editor");

    private MswKeyBindings() {}

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_SCREEN);
    }
}
