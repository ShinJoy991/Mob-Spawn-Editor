package com.github.shinjoy991.mob_spawn_editor.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ResultPacket {
    public final boolean ok;
    public final String message;

    public ResultPacket(boolean ok, String message) {
        this.ok = ok;
        this.message = message;
    }

    public static void encode(ResultPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.ok);
        buffer.writeUtf(packet.message, 256);
    }

    public static ResultPacket decode(FriendlyByteBuf buffer) {
        return new ResultPacket(buffer.readBoolean(), buffer.readUtf(256));
    }

    public static void handle(ResultPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.github.shinjoy991.mob_spawn_editor.network.client.ClientNetData.onResult(packet)));
        context.setPacketHandled(true);
    }
}
