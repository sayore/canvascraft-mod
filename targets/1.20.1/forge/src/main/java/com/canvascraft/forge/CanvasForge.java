package com.canvascraft.forge;

import com.canvascraft.block.CanvasBlock;
import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.client.BlockTextureSampler;
import com.canvascraft.client.CanvasBlockRenderer;
import com.canvascraft.client.DynamicAtlasManager;
import com.canvascraft.client.PixelEditorScreen;
import com.canvascraft.command.ShowcaseCommand;
import com.canvascraft.data.CanvasTextureStorage;
import com.canvascraft.item.CanvasBlockItem;
import com.canvascraft.item.PixelBrushItem;
import com.canvascraft.network.SaveTexturePayload;
import com.canvascraft.network.SyncTexturePayload;
import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.platform.CanvasPlatform;
import com.canvascraft.recipe.ShapedWithSettingsRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Mod(CanvasPlatform.MOD_ID)
public class CanvasForge {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CanvasPlatform.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, CanvasPlatform.MOD_ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, CanvasPlatform.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CanvasPlatform.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CanvasPlatform.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, CanvasPlatform.MOD_ID);

    public static final RegistryObject<CanvasBlock> CANVAS_BLOCK = BLOCKS.register("canvas_block", CanvasBlock::new);
    public static final RegistryObject<BlockItem> CANVAS_BLOCK_ITEM = ITEMS.register(
            "canvas_block", () -> new CanvasBlockItem(CANVAS_BLOCK.get(), new Item.Properties())
    );
    public static final RegistryObject<PixelBrushItem> PIXEL_BRUSH = ITEMS.register(
            "pixel_brush", () -> new PixelBrushItem(new Item.Properties().stacksTo(1))
    );
    public static final RegistryObject<BlockEntityType<CanvasBlockEntity>> CANVAS_BE =
            BLOCK_ENTITIES.register("canvas_block", () ->
                    BlockEntityType.Builder.of(CanvasBlockEntity::new, CANVAS_BLOCK.get()).build(null)
            );
    public static final RegistryObject<RecipeSerializer<ShapedWithSettingsRecipe>> SHAPED_WITH_SETTINGS =
            RECIPE_SERIALIZERS.register("shaped_with_settings", ShapedWithSettingsRecipe.Serializer::new);
    public static final RegistryObject<CreativeModeTab> CANVASCRAFT_TAB = CREATIVE_TABS.register(
            "canvascraft_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.canvascraft"))
                    .icon(() -> PIXEL_BRUSH.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(CANVAS_BLOCK_ITEM.get());
                        output.accept(PIXEL_BRUSH.get());
                    })
                    .build()
    );

    public CanvasForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        CREATIVE_TABS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);

        CHANNEL.registerMessage(0, SaveTexturePayload.class, SaveTexturePayload::encode, SaveTexturePayload::decode,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer sender = ctx.getSender();
                        if (sender != null) SaveTexturePayload.handleOnServer(msg, sender);
                    });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(1, SyncTexturePayload.class, SyncTexturePayload::encode, SyncTexturePayload::decode,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> SyncTexturePayload.handleOnClient(msg));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CanvasPlatform.init(
                CANVAS_BLOCK::get,
                CANVAS_BLOCK_ITEM::get,
                PIXEL_BRUSH::get,
                CANVAS_BE::get,
                SHAPED_WITH_SETTINGS::get,
                new CanvasPlatform.Bridge() {
                    @Override
                    public boolean isModLoaded(String modId) {
                        return ModList.get().isLoaded(modId);
                    }

                    @Override
                    public void sendSaveTexture(SaveTexturePayload payload) {
                        CHANNEL.sendToServer(payload);
                    }

                    @Override
                    public void sendSyncTextureToPlayer(ServerPlayer player, SyncTexturePayload payload) {
                        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
                    }

                    @Override
                    public void sendSyncTextureToAll(MinecraftServer server, SyncTexturePayload payload) {
                        CHANNEL.send(PacketDistributor.ALL.noArg(), payload);
                    }
                }
        );

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            CanvasClientHooks.initClient(
                    PixelEditorScreen::openFor,
                    BlockTextureSampler::sampleBlock,
                    BlockTextureSampler::getLastSampledName,
                    DynamicAtlasManager::putTexture
            );
            modBus.addListener(CanvasForge::registerRenderers);
        });

        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogin);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CanvasPlatform.canvasBe(), CanvasBlockRenderer::new);
    }

    private void registerCommands(RegisterCommandsEvent event) {
        ShowcaseCommand.register(event.getDispatcher());
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && sp.getServer() != null) {
            CanvasTextureStorage storage = CanvasTextureStorage.get(sp.getServer());
            for (Map.Entry<String, int[]> e : storage.getAllTextures().entrySet()) {
                List<Integer> list = new ArrayList<>(256);
                for (int px : e.getValue()) list.add(px);
                CanvasPlatform.sendSyncTextureToPlayer(sp, new SyncTexturePayload(e.getKey(), list));
            }
        }
    }
}
