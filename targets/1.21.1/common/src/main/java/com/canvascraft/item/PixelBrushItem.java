package com.canvascraft.item;

import com.canvascraft.platform.CanvasPlatform;
import com.canvascraft.block.CanvasBlock;
import com.canvascraft.platform.CanvasClientHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class PixelBrushItem extends Item {
    public PixelBrushItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) {
            BlockState state = ctx.getLevel().getBlockState(ctx.getClickedPos());
            if (!(state.getBlock() instanceof CanvasBlock)) {
                if (ctx.getLevel().isClientSide) {
                    if (CanvasClientHooks.sampleBlock(state)) {
                        ctx.getPlayer().displayClientMessage(
                                Component.translatable("message.canvascraft.sampled_block",
                                        CanvasClientHooks.getLastSampledName()),
                                true
                        );
                    }
                }
                return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
            }
        }
        return super.useOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CanvasPlatform.CanvasSettings saved = stack.get(CanvasPlatform.canvasSettingsType());
        if (saved != null && !saved.faceTextures().isEmpty()) {
            tooltip.add(Component.literal(String.format("Copied: %s | Light: %s | TrueAnti: %s",
                    saved.faceTextures().get(0), saved.lit() ? "ON" : "OFF", saved.shadowless() ? "ON" : "OFF")));
        } else {
            tooltip.add(Component.translatable("tooltip.canvascraft.pixel_brush"));
        }
    }
}
