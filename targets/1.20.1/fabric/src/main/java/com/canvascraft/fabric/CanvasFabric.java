package com.canvascraft.fabric;

import com.canvascraft.block.CanvasBlock;
import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.command.ShowcaseCommand;
import com.canvascraft.data.CanvasTextureStorage;
import com.canvascraft.item.CanvasBlockItem;
import com.canvascraft.item.PixelBrushItem;
import com.canvascraft.network.SaveTexturePayload;
import com.canvascraft.network.SyncTexturePayload;
import com.canvascraft.platform.CanvasPlatform;
import com.canvascraft.recipe.ShapedWithSettingsRecipe;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class CanvasFabric implements ModInitializer {
    public static CanvasBlock CANVAS_BLOCK;
    public static BlockItem CANVAS_BLOCK_ITEM;
    public static PixelBrushItem PIXEL_BRUSH;
    public static BlockEntityType<CanvasBlockEntity> CANVAS_BE;
    public static RecipeSerializer<ShapedWithSettingsRecipe> SHAPED_WITH_SETTINGS;

    private static Consumer<SaveTexturePayload> clientSaveSender = p -> {};

    public static void setClientSaveSender(Consumer<SaveTexturePayload> sender) {
        clientSaveSender = sender;
    }

    @Override
    public void onInitialize() {
        CANVAS_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                new ResourceLocation(CanvasPlatform.MOD_ID, "canvas_block"),
                new CanvasBlock()
        );
        CANVAS_BLOCK_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                new ResourceLocation(CanvasPlatform.MOD_ID, "canvas_block"),
                new CanvasBlockItem(CANVAS_BLOCK, new Item.Properties())
        );
        PIXEL_BRUSH = Registry.register(
                BuiltInRegistries.ITEM,
                new ResourceLocation(CanvasPlatform.MOD_ID, "pixel_brush"),
                new PixelBrushItem(new Item.Properties().stacksTo(1))
        );
        CANVAS_BE = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                new ResourceLocation(CanvasPlatform.MOD_ID, "canvas_block"),
                BlockEntityType.Builder.of(CanvasBlockEntity::new, CANVAS_BLOCK).build(null)
        );
        SHAPED_WITH_SETTINGS = Registry.register(
                BuiltInRegistries.RECIPE_SERIALIZER,
                new ResourceLocation(CanvasPlatform.MOD_ID, "shaped_with_settings"),
                new ShapedWithSettingsRecipe.Serializer()
        );

        Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                new ResourceLocation(CanvasPlatform.MOD_ID, "canvascraft_tab"),
                FabricItemGroup.builder()
                        .title(Component.translatable("itemGroup.canvascraft"))
                        .icon(() -> PIXEL_BRUSH.getDefaultInstance())
                        .displayItems((params, output) -> {
                            output.accept(CANVAS_BLOCK_ITEM);
                            output.accept(PIXEL_BRUSH);
                        })
                        .build()
        );

        CanvasPlatform.init(
                () -> CANVAS_BLOCK,
                () -> CANVAS_BLOCK_ITEM,
                () -> PIXEL_BRUSH,
                () -> CANVAS_BE,
                () -> SHAPED_WITH_SETTINGS,
                new CanvasPlatform.Bridge() {
                    @Override
                    public boolean isModLoaded(String modId) {
                        return FabricLoader.getInstance().isModLoaded(modId);
                    }

                    @Override
                    public void sendSaveTexture(SaveTexturePayload payload) {
                        clientSaveSender.accept(payload);
                    }

                    @Override
                    public void sendSyncTextureToPlayer(ServerPlayer player, SyncTexturePayload payload) {
                        FriendlyByteBuf buf = PacketByteBufs.create();
                        payload.encode(buf);
                        ServerPlayNetworking.send(player, SyncTexturePayload.ID, buf);
                    }

                    @Override
                    public void sendSyncTextureToAll(MinecraftServer server, SyncTexturePayload payload) {
                        for (ServerPlayer p : PlayerLookup.all(server)) {
                            sendSyncTextureToPlayer(p, payload);
                        }
                    }
                }
        );

        ServerPlayNetworking.registerGlobalReceiver(SaveTexturePayload.ID, (server, player, handler, buf, sender) -> {
            SaveTexturePayload payload = SaveTexturePayload.decode(buf);
            server.execute(() -> SaveTexturePayload.handleOnServer(payload, player));
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
                ShowcaseCommand.register(dispatcher)
        );

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            CanvasTextureStorage storage = CanvasTextureStorage.get(server);
            for (Map.Entry<String, int[]> e : storage.getAllTextures().entrySet()) {
                List<Integer> list = new ArrayList<>(256);
                for (int px : e.getValue()) list.add(px);
                CanvasPlatform.sendSyncTextureToPlayer(handler.getPlayer(), new SyncTexturePayload(e.getKey(), list));
            }
        });
    }
}
