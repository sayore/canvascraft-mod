package com.canvascraft.block;

import com.canvascraft.platform.CanvasPlatform;
import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.item.PixelBrushItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

public class CanvasBlock extends Block implements EntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final TagKey<Item> C_WRENCHES =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "tools/wrench"));

    public CanvasBlock() {
        super(BlockBehaviour.Properties.of()
                .strength(1.5f, 6.0f)
                .sound(SoundType.WOOD)
                .lightLevel(state -> state.getValue(LIT) ? 15 : 0)
                .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CanvasBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CanvasBlockEntity be) {
            CanvasPlatform.CanvasSettings saved = stack.get(CanvasPlatform.canvasSettingsType());
            if (saved != null) {
                be.applySettings(saved.faceTextures().toArray(new String[0]), saved.lit(), saved.shadowless());
            }
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof CanvasBlockEntity be) {
            stack.set(CanvasPlatform.canvasSettingsType(),
                    new CanvasPlatform.CanvasSettings(be.getFaceTextures(), be.isLit(), be.isShadowless()));
        }
        return stack;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof PixelBrushItem) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof CanvasBlockEntity be) {
                if (player.isShiftKeyDown()) {
                    stack.set(CanvasPlatform.canvasSettingsType(),
                            new CanvasPlatform.CanvasSettings(be.getFaceTextures(), be.isLit(), be.isShadowless()));
                    player.displayClientMessage(Component.translatable("message.canvascraft.brush_copied"), true);
                    return ItemInteractionResult.SUCCESS;
                }
                CanvasPlatform.CanvasSettings saved = stack.get(CanvasPlatform.canvasSettingsType());
                if (saved != null) {
                    be.applySettings(saved.faceTextures().toArray(new String[0]), saved.lit(), saved.shadowless());
                    player.displayClientMessage(Component.translatable("message.canvascraft.brush_applied"), true);
                    return ItemInteractionResult.SUCCESS;
                }
            }
            if (level.isClientSide && !player.isShiftKeyDown()
                    && stack.get(CanvasPlatform.canvasSettingsType()) == null) {
                CanvasClientHooks.openEditor(pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.is(C_WRENCHES)) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide && level.getBlockEntity(pos) instanceof CanvasBlockEntity be) {
                    boolean next = !be.isShadowless();
                    be.applySettings(be.getFaceTextures().toArray(new String[0]), be.isLit(), next);
                    player.displayClientMessage(Component.translatable(
                            next ? "message.canvascraft.shadowless_on" : "message.canvascraft.shadowless_off"), true);
                }
            } else if (level.isClientSide) {
                CanvasClientHooks.openEditor(pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                             Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            CanvasClientHooks.openEditor(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
