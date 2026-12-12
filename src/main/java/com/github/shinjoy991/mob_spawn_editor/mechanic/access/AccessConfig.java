package com.github.shinjoy991.mob_spawn_editor.mechanic.access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AccessConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("mob_spawn_editor").resolve("access.json");
    private static volatile int requiredPermissionLevel = 2;
    private static volatile List<Editor> editors = List.of();
    private static volatile boolean singleplayerOwnerAccess = true;

    private AccessConfig() {}

    private static class ConfigData {
        int requiredPermissionLevel = 2;
        boolean singleplayerOwnerAccess = true;
        List<EditorData> editors = new ArrayList<>();
    }

    private static class EditorData {
        String uuid;
        String name;
    }

    public record Editor(UUID uuid, String name) {}

    public static synchronized void load() {
        if (!Files.exists(FILE)) {
            requiredPermissionLevel = 2;
            singleplayerOwnerAccess = true;
            editors = List.of();
            save();
            return;
        }
        try {
            String text = Files.readString(FILE);
            ConfigData data = GSON.fromJson(text, ConfigData.class);
            if (data == null) throw new IllegalStateException("Empty access config");
            int level = data.requiredPermissionLevel;
            List<Editor> loaded = new ArrayList<>();
            if (data.editors != null) {
                for (EditorData editor : data.editors) {
                    if (editor == null || editor.uuid == null || editor.name == null) continue;
                    try {
                        loaded.add(new Editor(UUID.fromString(editor.uuid), editor.name));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
            requiredPermissionLevel = level >= 1 && level <= 4 ? level : 2;
            singleplayerOwnerAccess = data.singleplayerOwnerAccess;
            editors = List.copyOf(loaded);
            if (requiredPermissionLevel != level || !text.contains("singleplayerOwnerAccess")) save();
        } catch (IOException | RuntimeException e) {
            LOGGER.error("[MSE] Failed to read {}, keeping old access settings: {}", FILE, e.toString());
        }
    }

    public static synchronized void save() {
        try {
            Files.createDirectories(FILE.getParent());
            ConfigData data = new ConfigData();
            data.requiredPermissionLevel = requiredPermissionLevel;
            data.singleplayerOwnerAccess = singleplayerOwnerAccess;
            data.editors = new ArrayList<>();
            for (Editor editor : editors) {
                EditorData entry = new EditorData();
                entry.uuid = editor.uuid().toString();
                entry.name = editor.name();
                data.editors.add(entry);
            }
            Files.writeString(FILE, GSON.toJson(data));
        } catch (IOException e) {
            LOGGER.error("[MSE] Failed to save {}", FILE, e);
        }
    }

    public static boolean canEdit(ServerPlayer player) {
        if (isOwner(player) || player.hasPermissions(requiredPermissionLevel)) return true;
        UUID id = player.getUUID();
        return editors.stream().anyMatch(editor -> editor.uuid().equals(id));
    }

    public static boolean canManage(ServerPlayer player) {
        return isOwner(player) || player.hasPermissions(4);
    }

    private static boolean isOwner(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        return singleplayerOwnerAccess && server != null && server.isSingleplayerOwner(player.getGameProfile());
    }

    public static int requiredPermissionLevel() {
        return requiredPermissionLevel;
    }

    public static List<Editor> getEditors() {
        return List.copyOf(editors);
    }

    public static synchronized boolean addEditor(UUID uuid, String name) {
        if (editors.stream().anyMatch(editor -> editor.uuid().equals(uuid))) return false;
        List<Editor> updated = new ArrayList<>(editors);
        updated.add(new Editor(uuid, name));
        editors = List.copyOf(updated);
        save();
        return true;
    }

    public static synchronized boolean removeEditor(UUID uuid) {
        List<Editor> updated = new ArrayList<>(editors);
        if (!updated.removeIf(editor -> editor.uuid().equals(uuid))) return false;
        editors = List.copyOf(updated);
        save();
        return true;
    }

    public static synchronized boolean setRequiredLevel(int level) {
        if (level < 1 || level > 4) return false;
        requiredPermissionLevel = level;
        save();
        return true;
    }

    public static GameProfile findPlayer(MinecraftServer server, String name) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.getGameProfile().getName().equalsIgnoreCase(name)) return player.getGameProfile();
        }
        return server.getProfileCache().get(name).orElse(null);
    }
}
