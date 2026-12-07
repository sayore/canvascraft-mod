package com.canvascraft.client;

import com.canvascraft.CanvasCraftMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CanvasCraftMod.MOD_ID, dist = Dist.CLIENT)
public class CanvasClientMod {
    public CanvasClientMod(IEventBus modEventBus) {
        modEventBus.addListener(this::registerRenderers);

        if (Boolean.getBoolean("canvascraft.visualTest")) {
            NeoForge.EVENT_BUS.register(new VisualTestRunner());
        }
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CanvasCraftMod.CANVAS_BE.get(), CanvasBlockRenderer::new);
    }
}
