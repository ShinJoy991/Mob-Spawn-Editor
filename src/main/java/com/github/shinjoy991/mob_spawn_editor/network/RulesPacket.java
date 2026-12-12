package com.github.shinjoy991.mob_spawn_editor.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class RulesPacket {
    public static final int MAX_ENTRIES = 1000;
    public final List<RuleData> rules;

    public RulesPacket(List<RuleData> rules) {
        this.rules = List.copyOf(rules);
    }

    public static void encode(RulesPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.rules.size());
        for (RuleData rule : packet.rules) {
            buffer.writeUtf(rule.scope(), 256);
            buffer.writeUtf(rule.category(), 256);
            buffer.writeUtf(rule.mob(), 256);
            buffer.writeBoolean(rule.multiplier());
            buffer.writeDouble(rule.value());
        }
    }

    public static RulesPacket decode(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) throw new DecoderException("Invalid rules count " + count);
        List<RuleData> rules = new ArrayList<>(count);
        for (int i = 0; i < count; i++) rules.add(new RuleData(buffer.readUtf(256), buffer.readUtf(256), buffer.readUtf(256), buffer.readBoolean(), buffer.readDouble()));
        return new RulesPacket(rules);
    }

    public static void handle(RulesPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.github.shinjoy991.mob_spawn_editor.network.client.ClientNetData.onRules(packet)));
        context.setPacketHandled(true);
    }

    public record RuleData(String scope, String category, String mob, boolean multiplier, double value) {}
}
