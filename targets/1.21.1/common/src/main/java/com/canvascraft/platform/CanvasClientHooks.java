package com.canvascraft.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class CanvasClientHooks {
    private static Consumer<BlockPos> openEditorHandler = pos -> {};
    private static Predicate<BlockState> blockSampler = s -> false;
    private static Supplier<String> lastSampledNameSupplier = () -> "";
    private static BiConsumer<String, int[]> syncTextureHandler = (id, px) -> {};

    private CanvasClientHooks() {}

    public static void initClient(
            Consumer<BlockPos> openEditor,
            Predicate<BlockState> sampler,
            Supplier<String> lastSampledName,
            BiConsumer<String, int[]> syncTexture
    ) {
        openEditorHandler = openEditor;
        blockSampler = sampler;
        lastSampledNameSupplier = lastSampledName;
        syncTextureHandler = syncTexture;
    }

    public static void openEditor(BlockPos pos) {
        openEditorHandler.accept(pos);
    }

    public static boolean sampleBlock(BlockState state) {
        return blockSampler.test(state);
    }

    public static String getLastSampledName() {
        return lastSampledNameSupplier.get();
    }

    public static void onSyncTexture(String textureId, int[] pixels) {
        syncTextureHandler.accept(textureId, pixels);
    }
}
