package com.github.shinjoy991.mob_spawn_editor.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public class RequestAccessPacket {
    public static void encode(RequestAccessPacket packet, net.minecraft.network.FriendlyByteBuf buffer) {}

    public static RequestAccessPacket decode(net.minecraft.network.FriendlyByteBuf buffer) {
        return new RequestAccessPacket();
    }

    public static void handle(RequestAccessPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) MswNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sender), AccessPacket.forPlayer(sender));
        });
        context.setPacketHandled(true);
    }
}
