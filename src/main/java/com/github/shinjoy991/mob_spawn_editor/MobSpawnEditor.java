package com.github.shinjoy991.mob_spawn_editor;

import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkConstants;

@Mod(MobSpawnEditor.MODID)
public class MobSpawnEditor {
    public static final String MODID = "mob_spawn_editor";

    @SuppressWarnings("removal")
    public MobSpawnEditor() {
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class, () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (remoteVersion, isServer) -> true));
    }
}
