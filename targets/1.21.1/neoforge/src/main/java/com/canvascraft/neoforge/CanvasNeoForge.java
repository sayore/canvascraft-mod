package com.canvascraft.neoforge;

import com.canvascraft.block.CanvasBlock;
import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.command.ShowcaseCommand;
import com.canvascraft.data.CanvasTextureStorage;
import com.canvascraft.item.CanvasBlockItem;
import com.canvascraft.item.PixelBrushItem;
import com.canvascraft.network.SaveTexturePayload;
import com.canvascraft.network.SyncTexturePayload;
import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mod(CanvasPlatform.MOD_ID)
public class CanvasNeoForge {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CanvasPlatform.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CanvasPlatform.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CanvasPlatform.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CanvasPlatform.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CanvasPlatform.MOD_ID);

    public static final DeferredBlock<CanvasBlock> CANVAS_BLOCK = BLOCKS.register("canvas_block", CanvasBlock::new);
    public static final DeferredItem<BlockItem> CANVAS_BLOCK_ITEM = ITEMS.register(
            "canvas_block", () -> new CanvasBlockItem(CANVAS_BLOCK.get(), new Item.Properties())
    );
    public static final DeferredItem<PixelBrushItem> PIXEL_BRUSH = ITEMS.register(
            "pixel_brush", () -> new PixelBrushItem(new Item.Properties().stacksTo(1))
    );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CanvasBlockEntity>> CANVAS_BE =
            BLOCK_ENTITIES.register("canvas_block", () ->
                    BlockEntityType.Builder.of(CanvasBlockEntity::new, CANVAS_BLOCK.get()).build(null)
            );
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CanvasPlatform.CanvasSettings>> CANVAS_SETTINGS =
            DATA_COMPONENTS.register("canvas_settings", () ->
                    DataComponentType.<CanvasPlatform.CanvasSettings>builder()
                            .persistent(CanvasPlatform.CanvasSettings.CODEC)
                            .networkSynchronized(CanvasPlatform.CanvasSettings.STREAM_CODEC)
                            .build()
            );
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CANVASCRAFT_TAB =
            CREATIVE_TABS.register("canvascraft_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.canvascraft"))
                    .icon(() -> PIXEL_BRUSH.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(CANVAS_BLOCK_ITEM.get());
                        output.accept(PIXEL_BRUSH.get());
                    })
                    .build()
            );

    public CanvasNeoForge(IEventBus modEventBus) {
        CanvasPlatform.init(
                CANVAS_BLOCK::get,
                CANVAS_BLOCK_ITEM::get,
                PIXEL_BRUSH::get,
                CANVAS_BE::get,
                CANVAS_SETTINGS::get,
                new CanvasPlatform.Bridge() {
                    @Override
                    public boolean isModLoaded(String modId) {
                        return ModList.get().isLoaded(modId);
                    }

                    @Override
                    public void sendSaveTexture(SaveTexturePayload payload) {
                        PacketDistributor.sendToServer(payload);
                    }

                    @Override
                    public void sendSyncTextureToPlayer(ServerPlayer player, SyncTexturePayload payload) {
                        PacketDistributor.sendToPlayer(player, payload);
                    }

                    @Override
                    public void sendSyncTextureToAll(MinecraftServer server, SyncTexturePayload payload) {
                        PacketDistributor.sendToAllPlayers(payload);
                    }
                }
        );

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);

        modEventBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLogin);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(SaveTexturePayload.TYPE, SaveTexturePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        SaveTexturePayload.handleOnServer(payload, sp);
                    }
                }));
        registrar.playToClient(SyncTexturePayload.TYPE, SyncTexturePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> SyncTexturePayload.handleOnClient(payload)));
    }

    private void registerCommands(RegisterCommandsEvent event) {
        ShowcaseCommand.register(event.getDispatcher());
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && sp.getServer() != null) {
            CanvasTextureStorage storage = CanvasTextureStorage.get(sp.serverLevel());
            for (Map.Entry<String, int[]> e : storage.getAllTextures().entrySet()) {
                List<Integer> list = new ArrayList<>(256);
                for (int px : e.getValue()) list.add(px);
                CanvasPlatform.sendSyncTextureToPlayer(sp, new SyncTexturePayload(e.getKey(), list));
            }
        }
    }
}
