package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.access.AccessConfig;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;
import java.util.function.Supplier;

public class ManageAccessPacket {
    public final int action;
    public final String text;
    public final int number;

    public ManageAccessPacket(int action, String text, int number) {
        this.action = action;
        this.text = text;
        this.number = number;
    }

    public static void encode(ManageAccessPacket packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.action);
        buffer.writeUtf(packet.text, 64);
        buffer.writeInt(packet.number);
    }

    public static ManageAccessPacket decode(FriendlyByteBuf buffer) {
        return new ManageAccessPacket(buffer.readInt(), buffer.readUtf(64), buffer.readInt());
    }

    public static void handle(ManageAccessPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender == null) return;
            if (!AccessConfig.canManage(sender)) {
                MswNetwork.sendResult(sender, false, "No permission");
                return;
            }
            if (packet.action == 0) {
                if (!AccessConfig.setRequiredLevel(packet.number)) {
                    MswNetwork.sendResult(sender, false, "Permission level must be between 1 and 4");
                    return;
                }
            } else if (packet.action == 1) {
                GameProfile profile = AccessConfig.findPlayer(sender.getServer(), packet.text);
                if (profile == null) {
                    MswNetwork.sendResult(sender, false, "Unknown player");
                    return;
                }
                AccessConfig.addEditor(profile.getId(), profile.getName());
            } else if (packet.action == 2) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(packet.text);
                } catch (IllegalArgumentException e) {
                    MswNetwork.sendResult(sender, false, "Invalid player UUID");
                    return;
                }
                if (!AccessConfig.removeEditor(uuid)) {
                    MswNetwork.sendResult(sender, false, "No such editor");
                    return;
                }
            } else {
                MswNetwork.sendResult(sender, false, "Unknown access action");
                return;
            }
            MswNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sender), AccessPacket.forPlayer(sender));
            MswNetwork.sendResult(sender, true, "Saved");
        });
        context.setPacketHandled(true);
    }
}
