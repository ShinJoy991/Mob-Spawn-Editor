package com.github.shinjoy991.mob_spawn_editor.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class PagePacket {
    private static final int MAX_ENTRIES = 4096;
    public final String category;
    public final int page;
    public final int totalPages;
    public final List<BiomeData> biomes;

    public PagePacket(String category, int page, int totalPages, List<BiomeData> biomes) {
        this.category = category;
        this.page = page;
        this.totalPages = totalPages;
        this.biomes = List.copyOf(biomes);
    }

    public static void encode(PagePacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.category, 256);
        buffer.writeInt(packet.page);
        buffer.writeInt(packet.totalPages);
        buffer.writeVarInt(packet.biomes.size());
        for (BiomeData biome : packet.biomes) {
            buffer.writeUtf(biome.biome(), 256);
            buffer.writeVarInt(biome.mobs().size());
            for (MobData mob : biome.mobs()) {
                buffer.writeUtf(mob.mob(), 256);
                buffer.writeUtf(mob.category(), 64);
                buffer.writeInt(mob.base());
                buffer.writeInt(mob.effective());
                buffer.writeInt(mob.preview());
                buffer.writeInt(mob.min());
                buffer.writeInt(mob.max());
                buffer.writeUtf(mob.rule(), 256);
            }
        }
    }

    public static PagePacket decode(FriendlyByteBuf buffer) {
        String category = buffer.readUtf(256);
        int page = buffer.readInt();
        int totalPages = buffer.readInt();
        int biomeCount = checkedCount(buffer.readVarInt());
        List<BiomeData> biomes = new ArrayList<>(biomeCount);
        for (int i = 0; i < biomeCount; i++) {
            String biome = buffer.readUtf(256);
            int mobCount = checkedCount(buffer.readVarInt());
            List<MobData> mobs = new ArrayList<>(mobCount);
            for (int j = 0; j < mobCount; j++) mobs.add(new MobData(buffer.readUtf(256), buffer.readUtf(64), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readUtf(256)));
            biomes.add(new BiomeData(biome, List.copyOf(mobs)));
        }
        return new PagePacket(category, page, totalPages, biomes);
    }

    private static int checkedCount(int count) {
        if (count < 0 || count > MAX_ENTRIES) throw new DecoderException("Invalid entry count " + count);
        return count;
    }

    public static void handle(PagePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.github.shinjoy991.mob_spawn_editor.network.client.ClientNetData.onPage(packet)));
        context.setPacketHandled(true);
    }

    public record BiomeData(String biome, List<MobData> mobs) {}
    public record MobData(String mob, String category, int base, int effective, int preview, int min, int max, String rule) {}
}
