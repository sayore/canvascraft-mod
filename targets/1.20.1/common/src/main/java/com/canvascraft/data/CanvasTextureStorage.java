package com.canvascraft.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class CanvasTextureStorage extends SavedData {
    private static final String DATA_NAME = "canvascraft_textures";

    private final Map<String, int[]> textures = new LinkedHashMap<>();

    public CanvasTextureStorage() {
        textures.putAll(CanvasPresets.createBuiltInPresets());
    }

    public static CanvasTextureStorage get(ServerLevel level) {
        return get(level.getServer());
    }

    public static CanvasTextureStorage get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                CanvasTextureStorage::load,
                CanvasTextureStorage::new,
                DATA_NAME
        );
    }

    public static CanvasTextureStorage load(CompoundTag tag) {
        CanvasTextureStorage storage = new CanvasTextureStorage();
        CompoundTag texTag = tag.getCompound("Textures");
        for (String key : texTag.getAllKeys()) {
            int[] arr = texTag.getIntArray(key);
            if (arr.length == 256) {
                storage.textures.put(key, arr);
            }
        }
        return storage;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag texTag = new CompoundTag();
        for (Map.Entry<String, int[]> e : textures.entrySet()) {
            texTag.putIntArray(e.getKey(), e.getValue());
        }
        tag.put("Textures", texTag);
        return tag;
    }

    public void putTexture(String id, int[] pixels) {
        if (pixels == null || pixels.length != 256) return;
        textures.put(id, pixels.clone());
        setDirty();
    }

    public int[] getTexture(String id) {
        return textures.get(id);
    }

    public Map<String, int[]> getAllTextures() {
        return Collections.unmodifiableMap(textures);
    }
}
