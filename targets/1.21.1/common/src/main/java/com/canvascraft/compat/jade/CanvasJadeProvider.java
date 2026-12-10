package com.canvascraft.compat.jade;

import com.canvascraft.platform.CanvasPlatform;
import com.canvascraft.block.CanvasBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum CanvasJadeProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(CanvasPlatform.MOD_ID, "canvas_info");

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof CanvasBlockEntity be) {
            data.putString("TextureId", be.getTextureId());
            data.putBoolean("Lit", be.isLit());
            data.putBoolean("Shadowless", be.isShadowless());
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        String tex = data.contains("TextureId") ? data.getString("TextureId") : "default_canvas";
        boolean lit = data.getBoolean("Lit");
        boolean shadowless = data.getBoolean("Shadowless");

        tooltip.add(Component.translatable("jade.canvascraft.texture", tex));
        tooltip.add(Component.translatable(lit ? "jade.canvascraft.light_on" : "jade.canvascraft.light_off"));
        tooltip.add(Component.translatable(shadowless ? "jade.canvascraft.shadowless_on" : "jade.canvascraft.shadowless_off"));
    }
}
