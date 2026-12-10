package com.canvascraft.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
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
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(CanvasTextureStorage::new, CanvasTextureStorage::load, null),
                DATA_NAME
        );
    }

    public static CanvasTextureStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        CanvasTextureStorage storage = new CanvasTextureStorage();
        CompoundTag mapTag = tag.getCompound("Textures");
        for (String key : mapTag.getAllKeys()) {
            int[] arr = mapTag.getIntArray(key);
            if (arr.length == 256) {
                storage.textures.put(key, arr);
            }
        }
        return storage;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag mapTag = new CompoundTag();
        for (Map.Entry<String, int[]> entry : textures.entrySet()) {
            mapTag.putIntArray(entry.getKey(), entry.getValue());
        }
        tag.put("Textures", mapTag);
        return tag;
    }

    public void putTexture(String id, int[] pixels) {
        if (pixels != null && pixels.length == 256) {
            textures.put(id, pixels.clone());
            setDirty();
        }
    }

    public Map<String, int[]> getAllTextures() {
        return Collections.unmodifiableMap(textures);
    }
}
