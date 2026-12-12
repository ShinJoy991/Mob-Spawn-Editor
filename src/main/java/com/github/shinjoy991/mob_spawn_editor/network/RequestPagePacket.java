package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRules;
import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRule;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RequestPagePacket {
    public final String category;
    public final int page;
    public final String biomeQuery;
    public final String mobQuery;
    public final String previewScope;
    public final String previewMob;
    public final double previewFactor;

    public RequestPagePacket(String category, int page, String biomeQuery, String mobQuery, String previewScope, String previewMob, double previewFactor) {
        this.category = category;
        this.page = page;
        this.biomeQuery = biomeQuery;
        this.mobQuery = mobQuery;
        this.previewScope = previewScope;
        this.previewMob = previewMob;
        this.previewFactor = previewFactor;
    }

    public static void encode(RequestPagePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.category, 256);
        buffer.writeInt(packet.page);
        buffer.writeUtf(packet.biomeQuery, 64);
        buffer.writeUtf(packet.mobQuery, 64);
        buffer.writeUtf(packet.previewScope, 256);
        buffer.writeUtf(packet.previewMob, 256);
        buffer.writeDouble(packet.previewFactor);
    }

    public static RequestPagePacket decode(FriendlyByteBuf buffer) {
        return new RequestPagePacket(buffer.readUtf(256), buffer.readInt(), buffer.readUtf(64), buffer.readUtf(64), buffer.readUtf(256), buffer.readUtf(256), buffer.readDouble());
    }

    public static void handle(RequestPagePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender == null || !MswNetwork.authorize(sender)) return;
            if (!packet.category.equals("all") && SpawnRules.findCategory(packet.category) == null) {
                MswNetwork.sendResult(sender, false, "Unknown category " + packet.category);
                return;
            }
            SpawnRule previewRule = null;
            if (!packet.previewScope.isEmpty()) {
                boolean removal = packet.previewFactor == -1.0;
                if (!removal && (!Double.isFinite(packet.previewFactor) || packet.previewFactor < 0 || packet.previewFactor > 1000)) {
                    MswNetwork.sendResult(sender, false, "previewFactor must be finite and between 0 and 1000");
                    return;
                }
                previewRule = new SpawnRule();
                previewRule.scope = packet.previewScope;
                previewRule.category = packet.category.equals("all") ? "*" : packet.category;
                previewRule.mob = packet.previewMob;
                if (!removal) {
                    previewRule.multiplier = packet.previewFactor;
                    String error = SpawnRules.validate(previewRule);
                    if (error != null) {
                        MswNetwork.sendResult(sender, false, error);
                        return;
                    }
                }
            }
            PageBuilder.send(sender, packet.category, packet.page, packet.biomeQuery, packet.mobQuery, previewRule);
        });
        context.setPacketHandled(true);
    }
}
