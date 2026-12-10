package com.canvascraft.item;

import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CanvasBlockItem extends BlockItem {
    public CanvasBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CanvasPlatform.CanvasSettings saved = CanvasPlatform.CanvasSettings.fromStack(stack);
        if (saved != null) {
            tooltip.add(Component.literal(String.format("Light: %s | TrueAnti: %s",
                    saved.lit() ? "ON" : "OFF", saved.shadowless() ? "ON" : "OFF")));
        }
    }
}
