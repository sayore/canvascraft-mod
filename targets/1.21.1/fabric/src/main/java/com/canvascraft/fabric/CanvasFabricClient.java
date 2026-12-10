package com.canvascraft.fabric;

import com.canvascraft.client.BlockTextureSampler;
import com.canvascraft.client.CanvasBlockRenderer;
import com.canvascraft.client.DynamicAtlasManager;
import com.canvascraft.client.PixelEditorScreen;
import com.canvascraft.network.SyncTexturePayload;
import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.platform.CanvasPlatform;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class CanvasFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CanvasClientHooks.initClient(
                PixelEditorScreen::openFor,
                BlockTextureSampler::sampleBlock,
                BlockTextureSampler::getLastSampledName,
                DynamicAtlasManager::putTexture
        );
        CanvasFabric.setClientSaveSender(ClientPlayNetworking::send);
        ClientPlayNetworking.registerGlobalReceiver(SyncTexturePayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> SyncTexturePayload.handleOnClient(payload))
        );
        BlockEntityRenderers.register(CanvasPlatform.canvasBe(), CanvasBlockRenderer::new);
    }
}
