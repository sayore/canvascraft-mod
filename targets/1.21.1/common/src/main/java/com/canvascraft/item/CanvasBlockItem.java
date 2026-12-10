package com.canvascraft.item;

import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class CanvasBlockItem extends BlockItem {
    public CanvasBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CanvasPlatform.CanvasSettings saved = stack.get(CanvasPlatform.canvasSettingsType());
        if (saved != null && !saved.faceTextures().isEmpty()) {
            tooltip.add(Component.literal(String.format("Texture: %s | Light: %s | TrueAnti: %s",
                    saved.faceTextures().get(0), saved.lit() ? "ON" : "OFF", saved.shadowless() ? "ON" : "OFF")));
        }
    }
}
