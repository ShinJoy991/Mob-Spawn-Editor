package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.access.AccessConfig;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class AccessPacket {
    private static final int MAX_EDITORS = 200;
    public final boolean canEdit;
    public final boolean canManage;
    public final int requiredLevel;
    public final List<EditorData> editors;

    public AccessPacket(boolean canEdit, boolean canManage, int requiredLevel, List<EditorData> editors) {
        this.canEdit = canEdit;
        this.canManage = canManage;
        this.requiredLevel = requiredLevel;
        this.editors = List.copyOf(editors.subList(0, Math.min(editors.size(), MAX_EDITORS)));
    }

    public static AccessPacket forPlayer(ServerPlayer player) {
        boolean canManage = AccessConfig.canManage(player);
        List<EditorData> editors = canManage ? AccessConfig.getEditors().stream().limit(MAX_EDITORS).map(editor -> new EditorData(editor.uuid().toString(), editor.name())).toList() : List.of();
        return new AccessPacket(AccessConfig.canEdit(player), canManage, AccessConfig.requiredPermissionLevel(), editors);
    }

    public static void encode(AccessPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.canEdit);
        buffer.writeBoolean(packet.canManage);
        buffer.writeInt(packet.requiredLevel);
        buffer.writeVarInt(packet.editors.size());
        for (EditorData editor : packet.editors) {
            buffer.writeUtf(editor.uuid(), 64);
            buffer.writeUtf(editor.name(), 40);
        }
    }

    public static AccessPacket decode(FriendlyByteBuf buffer) {
        boolean canEdit = buffer.readBoolean();
        boolean canManage = buffer.readBoolean();
        int requiredLevel = buffer.readInt();
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_EDITORS) throw new DecoderException("Invalid editor count " + count);
        List<EditorData> editors = new ArrayList<>(count);
        for (int i = 0; i < count; i++) editors.add(new EditorData(buffer.readUtf(64), buffer.readUtf(40)));
        return new AccessPacket(canEdit, canManage, requiredLevel, editors);
    }

    public static void handle(AccessPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.github.shinjoy991.mob_spawn_editor.network.client.ClientNetData.onAccess(packet)));
        context.setPacketHandled(true);
    }

    public record EditorData(String uuid, String name) {}
}
