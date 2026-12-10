package com.canvascraft.neoforge;

import com.canvascraft.client.BlockTextureSampler;
import com.canvascraft.client.CanvasBlockRenderer;
import com.canvascraft.client.DynamicAtlasManager;
import com.canvascraft.client.PixelEditorScreen;
import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.platform.CanvasPlatform;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CanvasPlatform.MOD_ID, dist = Dist.CLIENT)
public class CanvasNeoForgeClient {
    public CanvasNeoForgeClient(IEventBus modEventBus) {
        CanvasClientHooks.initClient(
                PixelEditorScreen::openFor,
                BlockTextureSampler::sampleBlock,
                BlockTextureSampler::getLastSampledName,
                DynamicAtlasManager::putTexture
        );
        modEventBus.addListener(this::registerRenderers);
        if (Boolean.getBoolean("canvascraft.visualTest")) {
            NeoForge.EVENT_BUS.register(new VisualTestRunner());
        }
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CanvasPlatform.canvasBe(), CanvasBlockRenderer::new);
    }
}
