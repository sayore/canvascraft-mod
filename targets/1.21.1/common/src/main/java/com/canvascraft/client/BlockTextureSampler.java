package com.canvascraft.client;

import com.canvascraft.data.CanvasPresets;
import com.canvascraft.item.CanvasBlockItem;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.InputStream;
import java.util.Optional;

public final class BlockTextureSampler {
    private static int[] lastSampledPixels = null;
    private static int[] lastSampledPalette = null;
    private static String lastSampledName = "Oak Planks";

    private BlockTextureSampler() {}

    public static boolean sampleBlock(BlockState state) {
        Minecraft mc = Minecraft.getInstance();
        try {
            TextureAtlasSprite sprite = mc.getBlockRenderer().getBlockModel(state).getParticleIcon();
            ResourceLocation spriteName = sprite.contents().name();
            ResourceLocation texLoc = ResourceLocation.fromNamespaceAndPath(
                    spriteName.getNamespace(), "textures/" + spriteName.getPath() + ".png"
            );

            Optional<Resource> res = mc.getResourceManager().getResource(texLoc);
            if (res.isEmpty()) return false;

            try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                int w = img.getWidth();
                int frameH = Math.min(w, img.getHeight());
                int[] out = new int[256];
                for (int y = 0; y < 16; y++) {
                    int sy = (y * frameH) / 16;
                    for (int x = 0; x < 16; x++) {
                        int sx = (x * w) / 16;
                        int abgr = img.getPixelRGBA(sx, sy);
                        out[y * 16 + x] = abgrToOpaqueArgb(abgr);
                    }
                }
                lastSampledPixels = out;
                lastSampledPalette = PalettePresets.extractPalette(out);
                lastSampledName = state.getBlock().getName().getString();
                PalettePresets.setSampled(lastSampledPalette);
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static void ensureSampled() {
        if (lastSampledPixels != null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            for (int i = 0; i < 9; i++) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (stack.getItem() instanceof BlockItem bi && !(bi instanceof CanvasBlockItem)) {
                    if (sampleBlock(bi.getBlock().defaultBlockState())) return;
                }
            }
        }
        if (!sampleBlock(Blocks.OAK_PLANKS.defaultBlockState())) {
            lastSampledPixels = CanvasPresets.makeBrick();
            lastSampledPalette = PalettePresets.extractPalette(lastSampledPixels);
            PalettePresets.setSampled(lastSampledPalette);
        }
    }

    public static int[] getLastSampledPixels() {
        ensureSampled();
        return lastSampledPixels.clone();
    }

    public static int[] getLastSampledPalette() {
        ensureSampled();
        return lastSampledPalette.clone();
    }

    public static String getLastSampledName() {
        return lastSampledName;
    }

    private static int abgrToOpaqueArgb(int abgr) {
        int r = abgr & 0xFF;
        int g = (abgr >>> 8) & 0xFF;
        int b = (abgr >>> 16) & 0xFF;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
