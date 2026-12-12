package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRule;
import com.github.shinjoy991.mob_spawn_editor.mechanic.spawn.SpawnRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class RequestRulesPacket {
    public static void encode(RequestRulesPacket packet, FriendlyByteBuf buffer) {}

    public static RequestRulesPacket decode(FriendlyByteBuf buffer) {
        return new RequestRulesPacket();
    }

    public static void handle(RequestRulesPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender == null || !MswNetwork.authorize(sender)) return;
            List<SpawnRule> source = SpawnRules.getRules();
            List<RulesPacket.RuleData> rules = new ArrayList<>(Math.min(source.size(), RulesPacket.MAX_ENTRIES));
            for (int i = 0; i < source.size() && i < RulesPacket.MAX_ENTRIES; i++) {
                SpawnRule rule = source.get(i);
                boolean multiplier = rule.multiplier != null;
                rules.add(new RulesPacket.RuleData(rule.scope, rule.category, rule.mob, multiplier, multiplier ? rule.multiplier : rule.weight));
            }
            MswNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sender), new RulesPacket(rules));
        });
        context.setPacketHandled(true);
    }
}
