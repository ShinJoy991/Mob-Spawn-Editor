package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRule;
import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SetRulePacket {
    public final String scope;
    public final String category;
    public final String mob;
    public final boolean multiplier;
    public final double value;

    public SetRulePacket(String scope, String category, String mob, boolean multiplier, double value) {
        this.scope = scope;
        this.category = category;
        this.mob = mob;
        this.multiplier = multiplier;
        this.value = value;
    }

    public static void encode(SetRulePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.scope, 256);
        buffer.writeUtf(packet.category, 256);
        buffer.writeUtf(packet.mob, 256);
        buffer.writeBoolean(packet.multiplier);
        buffer.writeDouble(packet.value);
    }

    public static SetRulePacket decode(FriendlyByteBuf buffer) {
        return new SetRulePacket(buffer.readUtf(256), buffer.readUtf(256), buffer.readUtf(256), buffer.readBoolean(), buffer.readDouble());
    }

    public static void handle(SetRulePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender == null || !MswNetwork.authorize(sender)) return;
            if (!Double.isFinite(packet.value) || packet.value < 0) {
                MswNetwork.sendResult(sender, false, "Value must be finite and >= 0");
                return;
            }
            if (!packet.category.equals("*") && SpawnRules.findCategory(packet.category) == null) {
                MswNetwork.sendResult(sender, false, "Unknown category " + packet.category);
                return;
            }
            SpawnRule rule = new SpawnRule();
            rule.scope = packet.scope;
            rule.category = packet.category;
            rule.mob = packet.mob;
            if (packet.multiplier) {
                rule.multiplier = packet.value;
            } else {
                long rounded = Math.round(packet.value);
                if (rounded > Integer.MAX_VALUE) {
                    MswNetwork.sendResult(sender, false, "Weight must be <= " + Integer.MAX_VALUE);
                    return;
                }
                rule.weight = (int) Math.round(packet.value);
            }
            String error = SpawnRules.validate(rule);
            if (error != null) {
                MswNetwork.sendResult(sender, false, error);
                return;
            }
            SpawnRules.putRule(rule);
            MswNetwork.sendResult(sender, true, "Saved");
        });
        context.setPacketHandled(true);
    }
}
