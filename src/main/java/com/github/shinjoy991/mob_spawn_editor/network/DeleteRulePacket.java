package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRule;
import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class DeleteRulePacket {
    public final String scope;
    public final String category;
    public final String mob;

    public DeleteRulePacket(String scope, String category, String mob) {
        this.scope = scope;
        this.category = category;
        this.mob = mob;
    }

    public static void encode(DeleteRulePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.scope, 256);
        buffer.writeUtf(packet.category, 256);
        buffer.writeUtf(packet.mob, 256);
    }

    public static DeleteRulePacket decode(FriendlyByteBuf buffer) {
        return new DeleteRulePacket(buffer.readUtf(256), buffer.readUtf(256), buffer.readUtf(256));
    }

    public static void handle(DeleteRulePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender == null || !MswNetwork.authorize(sender)) return;
            if (!packet.category.equals("*") && SpawnRules.findCategory(packet.category) == null) {
                MswNetwork.sendResult(sender, false, "Unknown category " + packet.category);
                return;
            }
            SpawnRule candidate = new SpawnRule();
            candidate.scope = packet.scope;
            candidate.category = packet.category;
            candidate.mob = packet.mob;
            candidate.weight = 0;
            String error = SpawnRules.validate(candidate);
            if (error != null) {
                MswNetwork.sendResult(sender, false, error);
                return;
            }
            boolean removed = SpawnRules.removeRule(packet.scope, packet.category, packet.mob);
            MswNetwork.sendResult(sender, removed, removed ? "Deleted" : "No such rule");
        });
        context.setPacketHandled(true);
    }
}
