package com.canvascraft.platform;

import com.canvascraft.block.CanvasBlock;
import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.item.PixelBrushItem;
import com.canvascraft.network.SaveTexturePayload;
import com.canvascraft.network.SyncTexturePayload;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;
import java.util.function.Supplier;

public final class CanvasPlatform {
    public static final String MOD_ID = "canvascraft";

    public record CanvasSettings(List<String> faceTextures, boolean lit, boolean shadowless) {
        public static CanvasSettings uniform(String texId, boolean lit, boolean shadowless) {
            return new CanvasSettings(List.of(texId, texId, texId, texId, texId, texId), lit, shadowless);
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

    public interface Bridge {
        boolean isModLoaded(String modId);
        void sendSaveTexture(SaveTexturePayload payload);
        void sendSyncTextureToPlayer(ServerPlayer player, SyncTexturePayload payload);
        void sendSyncTextureToAll(MinecraftServer server, SyncTexturePayload payload);
    }

    private static Supplier<CanvasBlock> canvasBlock;
    private static Supplier<BlockItem> canvasBlockItem;
    private static Supplier<PixelBrushItem> pixelBrush;
    private static Supplier<BlockEntityType<CanvasBlockEntity>> canvasBe;
    private static Supplier<DataComponentType<CanvasSettings>> canvasSettings;
    private static Bridge bridge;

    private CanvasPlatform() {}

    public static void init(
            Supplier<CanvasBlock> blockSup,
            Supplier<BlockItem> blockItemSup,
            Supplier<PixelBrushItem> brushSup,
            Supplier<BlockEntityType<CanvasBlockEntity>> beSup,
            Supplier<DataComponentType<CanvasSettings>> settingsSup,
            Bridge platformBridge
    ) {
        canvasBlock = blockSup;
        canvasBlockItem = blockItemSup;
        pixelBrush = brushSup;
        canvasBe = beSup;
        canvasSettings = settingsSup;
        bridge = platformBridge;
    }

    public static CanvasBlock canvasBlock() { return canvasBlock.get(); }
    public static BlockItem canvasBlockItem() { return canvasBlockItem.get(); }
    public static PixelBrushItem pixelBrush() { return pixelBrush.get(); }
    public static BlockEntityType<CanvasBlockEntity> canvasBe() { return canvasBe.get(); }
    public static DataComponentType<CanvasSettings> canvasSettingsType() { return canvasSettings.get(); }

    public static boolean isModLoaded(String modId) {
        return bridge != null && bridge.isModLoaded(modId);
    }

    public static void sendSaveTexture(SaveTexturePayload payload) {
        if (bridge != null) bridge.sendSaveTexture(payload);
    }

    public static void sendSyncTextureToPlayer(ServerPlayer player, SyncTexturePayload payload) {
        if (bridge != null) bridge.sendSyncTextureToPlayer(player, payload);
    }

    public static void sendSyncTextureToAll(MinecraftServer server, SyncTexturePayload payload) {
        if (bridge != null) bridge.sendSyncTextureToAll(server, payload);
    }
}
