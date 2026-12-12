package com.github.shinjoy991.mob_spawn_editor.client;

import com.github.shinjoy991.mob_spawn_editor.network.MswNetwork;
import net.minecraft.client.Minecraft;

public final class ClientGate {
    private ClientGate() {}

    public static boolean serverHasMod() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.getConnection() != null && MswNetwork.CHANNEL.isRemotePresent(minecraft.getConnection().getConnection());
    }

    public static boolean canEdit() {
        return serverHasMod();
    }
}
