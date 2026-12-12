package com.github.shinjoy991.mob_spawn_editor.network.client;

import com.github.shinjoy991.mob_spawn_editor.client.screen.MswScreen;
import com.github.shinjoy991.mob_spawn_editor.client.screen.RuleDetailScreen;
import com.github.shinjoy991.mob_spawn_editor.network.AccessPacket;
import com.github.shinjoy991.mob_spawn_editor.network.PagePacket;
import com.github.shinjoy991.mob_spawn_editor.network.ResultPacket;
import com.github.shinjoy991.mob_spawn_editor.network.RulesPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ClientNetData {
    private ClientNetData() {}

    private static MswScreen openScreen() {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof MswScreen msw) return msw;
        if (screen instanceof RuleDetailScreen detail) return detail.parentScreen();
        return null;
    }

    public static void onPage(PagePacket packet) {
        MswScreen screen = openScreen();
        if (screen != null) screen.receivePage(packet);
    }

    public static void onResult(ResultPacket packet) {
        MswScreen screen = openScreen();
        if (screen != null) {
            screen.receiveResult(packet.ok, packet.message);
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(packet.message), false);
    }

    public static void onRules(RulesPacket packet) {
        MswScreen screen = openScreen();
        if (screen != null) screen.receiveRules(packet.rules);
    }

    public static void onAccess(AccessPacket packet) {
        MswScreen screen = openScreen();
        if (screen != null) screen.receiveAccess(packet);
    }
}
