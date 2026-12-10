package com.canvascraft.item;

import com.canvascraft.block.CanvasBlock;
import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PixelBrushItem extends Item {
    public PixelBrushItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);

        if (player != null && player.isShiftKeyDown() && !(state.getBlock() instanceof CanvasBlock)) {
            if (level.isClientSide) {
                if (CanvasClientHooks.sampleBlock(state)) {
                    player.displayClientMessage(Component.literal(
                            "Sampled texture & palette from: " + CanvasClientHooks.getLastSampledName()), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CanvasPlatform.CanvasSettings saved = CanvasPlatform.CanvasSettings.fromStack(stack);
        if (saved != null) {
            tooltip.add(Component.literal(String.format("Copied Canvas | Light: %s | TrueAnti: %s",
                    saved.lit() ? "ON" : "OFF", saved.shadowless() ? "ON" : "OFF")));
        } else {
            tooltip.add(Component.translatable("tooltip.canvascraft.pixel_brush"));
        }
    }
}
