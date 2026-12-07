package com.canvascraft;

import com.canvascraft.block.CanvasBlock;
import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.command.ShowcaseCommand;
import com.canvascraft.data.CanvasTextureStorage;
import com.canvascraft.item.CanvasBlockItem;
import com.canvascraft.item.PixelBrushItem;
import com.canvascraft.network.SaveTexturePayload;
import com.canvascraft.network.SyncTexturePayload;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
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

import java.util.Map;

@Mod(CanvasCraftMod.MOD_ID)
public class CanvasCraftMod {
    public static final String MOD_ID = "canvascraft";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public static final DeferredBlock<CanvasBlock> CANVAS_BLOCK = BLOCKS.register(
            "canvas_block",
            CanvasBlock::new
    );

    public static final DeferredItem<BlockItem> CANVAS_BLOCK_ITEM = ITEMS.register(
            "canvas_block",
            () -> new CanvasBlockItem(CANVAS_BLOCK.get(), new Item.Properties())
    );

    public static final DeferredItem<PixelBrushItem> PIXEL_BRUSH = ITEMS.register(
            "pixel_brush",
            () -> new PixelBrushItem(new Item.Properties().stacksTo(1))
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CanvasBlockEntity>> CANVAS_BE =
            BLOCK_ENTITIES.register("canvas_block", () ->
                    BlockEntityType.Builder.of(CanvasBlockEntity::new, CANVAS_BLOCK.get()).build(null)
            );

    public record CanvasSettings(java.util.List<String> faceTextures, boolean lit, boolean shadowless) {
        public static CanvasSettings uniform(String texId, boolean lit, boolean shadowless) {
            return new CanvasSettings(java.util.List.of(texId, texId, texId, texId, texId, texId), lit, shadowless);
        }

        public static final Codec<CanvasSettings> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.listOf().fieldOf("face_textures").forGetter(CanvasSettings::faceTextures),
                Codec.BOOL.fieldOf("lit").forGetter(CanvasSettings::lit),
                Codec.BOOL.fieldOf("shadowless").forGetter(CanvasSettings::shadowless)
        ).apply(inst, CanvasSettings::new));

        public static final StreamCodec<ByteBuf, CanvasSettings> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(6)), CanvasSettings::faceTextures,
                ByteBufCodecs.BOOL, CanvasSettings::lit,
                ByteBufCodecs.BOOL, CanvasSettings::shadowless,
                CanvasSettings::new
        );
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CanvasSettings>> CANVAS_SETTINGS =
            DATA_COMPONENTS.register("canvas_settings", () ->
                    DataComponentType.<CanvasSettings>builder()
                            .persistent(CanvasSettings.CODEC)
                            .networkSynchronized(CanvasSettings.STREAM_CODEC)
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

    public CanvasCraftMod(IEventBus modEventBus) {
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
        var registrar = event.registrar(MOD_ID);
        registrar.playToServer(
                SaveTexturePayload.TYPE,
                SaveTexturePayload.STREAM_CODEC,
                SaveTexturePayload::handleServer
        );
        registrar.playToClient(
                SyncTexturePayload.TYPE,
                SyncTexturePayload.STREAM_CODEC,
                SyncTexturePayload::handleClient
        );
    }

    private void registerCommands(RegisterCommandsEvent event) {
        ShowcaseCommand.register(event.getDispatcher());
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
            CanvasTextureStorage storage = CanvasTextureStorage.get(level);
            for (Map.Entry<String, int[]> entry : storage.getAllTextures().entrySet()) {
                PacketDistributor.sendToPlayer(player, SyncTexturePayload.of(entry.getKey(), entry.getValue()));
            }
        }
    }
}
