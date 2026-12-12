package com.github.shinjoy991.mob_spawn_editor.network;

import com.github.shinjoy991.mob_spawn_editor.mechanic.access.AccessConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.Logger;

@Mod.EventBusSubscriber(modid = "mob_spawn_editor", bus = Mod.EventBusSubscriber.Bus.MOD)
public class MswNetwork {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PROTOCOL_VERSION = "7";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("mob_spawn_editor", "main"), () -> PROTOCOL_VERSION, NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION::equals), NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION::equals));

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(MswNetwork::register);
    }

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, RequestPagePacket.class, RequestPagePacket::encode, RequestPagePacket::decode, RequestPagePacket::handle);
        CHANNEL.registerMessage(id++, SetRulePacket.class, SetRulePacket::encode, SetRulePacket::decode, SetRulePacket::handle);
        CHANNEL.registerMessage(id++, DeleteRulePacket.class, DeleteRulePacket::encode, DeleteRulePacket::decode, DeleteRulePacket::handle);
        CHANNEL.registerMessage(id++, PagePacket.class, PagePacket::encode, PagePacket::decode, PagePacket::handle);
        CHANNEL.registerMessage(id++, ResultPacket.class, ResultPacket::encode, ResultPacket::decode, ResultPacket::handle);
        CHANNEL.registerMessage(id++, RequestRulesPacket.class, RequestRulesPacket::encode, RequestRulesPacket::decode, RequestRulesPacket::handle);
        CHANNEL.registerMessage(id++, RulesPacket.class, RulesPacket::encode, RulesPacket::decode, RulesPacket::handle);
        CHANNEL.registerMessage(id++, RequestAccessPacket.class, RequestAccessPacket::encode, RequestAccessPacket::decode, RequestAccessPacket::handle);
        CHANNEL.registerMessage(id++, AccessPacket.class, AccessPacket::encode, AccessPacket::decode, AccessPacket::handle);
        CHANNEL.registerMessage(id, ManageAccessPacket.class, ManageAccessPacket::encode, ManageAccessPacket::decode, ManageAccessPacket::handle);
    }

    public static boolean authorize(ServerPlayer sender) {
        if (AccessConfig.canEdit(sender)) return true;
        LOGGER.warn("[MSE] Player {} attempted to change or view spawn rules without permission", sender.getGameProfile().getName());
        sendResult(sender, false, "No permission");
        return false;
    }

    public static void sendResult(ServerPlayer sender, boolean ok, String message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sender), new ResultPacket(ok, message));
    }
}
