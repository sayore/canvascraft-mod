package com.canvascraft.compat.jei;

import com.canvascraft.CanvasCraftMod;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public class CanvasJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(CanvasCraftMod.MOD_ID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(
                CanvasCraftMod.CANVAS_BLOCK_ITEM.get().getDefaultInstance(),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.canvascraft.canvas_block.info")
        );
        registration.addIngredientInfo(
                CanvasCraftMod.PIXEL_BRUSH.get().getDefaultInstance(),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.canvascraft.pixel_brush.info")
        );
    }
}
