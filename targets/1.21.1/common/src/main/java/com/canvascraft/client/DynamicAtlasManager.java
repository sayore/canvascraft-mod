package com.canvascraft.client;

import com.canvascraft.platform.CanvasPlatform;
import com.canvascraft.data.CanvasPresets;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public final class DynamicAtlasManager {
    public static final int ATLAS_SIZE = 1024;
    public static final int TILE_SIZE = 16;
    public static final int TILES_PER_ROW = ATLAS_SIZE / TILE_SIZE; // 64 -> 4096 slots

    private static final ResourceLocation ATLAS_LOCATION =
            ResourceLocation.fromNamespaceAndPath(CanvasPlatform.MOD_ID, "dynamic_atlas");

    private static DynamicTexture atlasTexture;
    private static final Map<String, Integer> SLOT_MAP = new HashMap<>();
    private static final Map<String, int[]> PIXEL_CACHE = new HashMap<>();
    private static int nextSlot = 0;

    private DynamicAtlasManager() {}

    public static ResourceLocation getAtlasLocation() {
        ensureInitialized();
        return ATLAS_LOCATION;
    }

    public static void ensureInitialized() {
        if (atlasTexture != null) return;
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, ATLAS_SIZE, ATLAS_SIZE, true);
        atlasTexture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(ATLAS_LOCATION, atlasTexture);

        for (Map.Entry<String, int[]> entry : CanvasPresets.createBuiltInPresets().entrySet()) {
            putTexture(entry.getKey(), entry.getValue());
        }
    }

    public static void putTexture(String id, int[] argb256) {
        if (argb256 == null || argb256.length != 256) return;
        ensureInitialized();

        int slot = SLOT_MAP.computeIfAbsent(id, k -> {
            int s = nextSlot;
            nextSlot = (nextSlot + 1) % (TILES_PER_ROW * TILES_PER_ROW);
            return s;
        });

        PIXEL_CACHE.put(id, argb256.clone());

        int tx = (slot % TILES_PER_ROW) * TILE_SIZE;
        int ty = (slot / TILES_PER_ROW) * TILE_SIZE;

        NativeImage pixels = atlasTexture.getPixels();
        if (pixels != null) {
            for (int y = 0; y < TILE_SIZE; y++) {
                for (int x = 0; x < TILE_SIZE; x++) {
                    pixels.setPixelRGBA(tx + x, ty + y, argbToAbgr(argb256[y * TILE_SIZE + x]));
                }
            }
            atlasTexture.upload();
        }
    }

    public static float[] getUv(String id) {
        ensureInitialized();
        Integer slot = SLOT_MAP.get(id);
        if (slot == null) {
            slot = SLOT_MAP.getOrDefault("default_canvas", 0);
        }
        int col = slot % TILES_PER_ROW;
        int row = slot / TILES_PER_ROW;
        float step = 1.0f / TILES_PER_ROW;
        // Slight half-pixel inset prevents mip/bleed seams
        float pad = 0.0001f;
        float u0 = col * step + pad;
        float v0 = row * step + pad;
        float u1 = (col + 1) * step - pad;
        float v1 = (row + 1) * step - pad;
        return new float[]{u0, v0, u1, v1};
    }

    public static int[] getPixels(String id) {
        ensureInitialized();
        int[] cached = PIXEL_CACHE.get(id);
        if (cached != null) return cached.clone();
        int[] def = PIXEL_CACHE.get("default_canvas");
        return def != null ? def.clone() : CanvasPresets.makeDefaultCanvas();
    }

    private static int argbToAbgr(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }
}
