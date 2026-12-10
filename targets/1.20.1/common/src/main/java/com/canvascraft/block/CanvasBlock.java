package com.canvascraft.block;

import com.canvascraft.item.PixelBrushItem;
import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class CanvasBlock extends Block implements EntityBlock {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    private static final TagKey<Item> C_WRENCH =
            TagKey.create(Registries.ITEM, new ResourceLocation("c", "tools/wrench"));
    private static final TagKey<Item> FORGE_WRENCH =
            TagKey.create(Registries.ITEM, new ResourceLocation("forge", "tools/wrench"));

    public CanvasBlock() {
        super(BlockBehaviour.Properties.of()
                .strength(1.5f, 6.0f)
                .sound(SoundType.STONE)
                .noOcclusion()
                .lightLevel(state -> state.getValue(LIT) ? 15 : 0));
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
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
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CanvasBlockEntity be) {
            CanvasPlatform.CanvasSettings saved = CanvasPlatform.CanvasSettings.fromStack(stack);
            if (saved != null) {
                be.applySettings(saved.faceTextures().toArray(new String[0]), saved.lit(), saved.shadowless());
            }
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof CanvasBlockEntity be) {
            CanvasPlatform.CanvasSettings.writeToStack(stack,
                    new CanvasPlatform.CanvasSettings(be.getFaceTextureList(), be.isLit(), be.isShadowless()));
        }
        return stack;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level.getBlockEntity(pos) instanceof CanvasBlockEntity be)) {
            return InteractionResult.PASS;
        }

        if (stack.getItem() instanceof PixelBrushItem) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    CanvasPlatform.CanvasSettings.writeToStack(stack,
                            new CanvasPlatform.CanvasSettings(be.getFaceTextureList(), be.isLit(), be.isShadowless()));
                    player.displayClientMessage(Component.literal("Copied Canvas Block texture & settings!"), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            } else {
                CanvasPlatform.CanvasSettings saved = CanvasPlatform.CanvasSettings.fromStack(stack);
                if (saved != null) {
                    if (!level.isClientSide) {
                        be.applySettings(saved.faceTextures().toArray(new String[0]), saved.lit(), saved.shadowless());
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
                if (level.isClientSide) {
                    CanvasClientHooks.openEditor(pos);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        if (stack.is(C_WRENCH) || stack.is(FORGE_WRENCH)) {
            if (!level.isClientSide) {
                if (player.isShiftKeyDown()) {
                    be.applySettings(be.getFaceTexturesCopy(), be.isLit(), !be.isShadowless());
                    player.displayClientMessage(Component.literal(
                            "TrueAnti Shadowless: " + (be.isShadowless() ? "ON" : "OFF")), true);
                } else {
                    be.applySettings(be.getFaceTexturesCopy(), !be.isLit(), be.isShadowless());
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.isEmpty() || !player.isShiftKeyDown()) {
            if (level.isClientSide) {
                CanvasClientHooks.openEditor(pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }
}
