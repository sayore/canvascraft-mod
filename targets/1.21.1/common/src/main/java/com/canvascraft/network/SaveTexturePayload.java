package com.canvascraft.network;

import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.data.CanvasTextureStorage;
import com.canvascraft.platform.CanvasPlatform;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public record SaveTexturePayload(
        BlockPos pos,
        List<String> faceTextureIds,
        List<String> uniqueIds,
        List<List<Integer>> uniquePixels,
        boolean lit,
        boolean shadowless
) implements CustomPacketPayload {

    public static final Type<SaveTexturePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CanvasPlatform.MOD_ID, "save_texture"));

    public static final StreamCodec<ByteBuf, SaveTexturePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SaveTexturePayload::pos,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(6)), SaveTexturePayload::faceTextureIds,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(6)), SaveTexturePayload::uniqueIds,
            ByteBufCodecs.INT.apply(ByteBufCodecs.list(256)).apply(ByteBufCodecs.list(6)), SaveTexturePayload::uniquePixels,
            ByteBufCodecs.BOOL, SaveTexturePayload::lit,
            ByteBufCodecs.BOOL, SaveTexturePayload::shadowless,
            SaveTexturePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(SaveTexturePayload payload, ServerPlayer player) {
        if (player == null) return;
        if (player.blockPosition().distSqr(payload.pos()) > 144.0) return;
        if (!(player.level() instanceof ServerLevel sl)) return;

        CanvasTextureStorage storage = CanvasTextureStorage.get(sl);
        int count = Math.min(payload.uniqueIds().size(), payload.uniquePixels().size());
        for (int i = 0; i < count; i++) {
            String id = payload.uniqueIds().get(i);
            List<Integer> pixList = payload.uniquePixels().get(i);
            if (pixList.size() != 256) continue;
            int[] arr = new int[256];
            for (int j = 0; j < 256; j++) arr[j] = pixList.get(j);
            storage.putTexture(id, arr);
            CanvasPlatform.sendSyncTextureToAll(sl.getServer(), new SyncTexturePayload(id, new ArrayList<>(pixList)));
        }

        if (sl.getBlockEntity(payload.pos()) instanceof CanvasBlockEntity be) {
            String[] faces = new String[6];
            for (int f = 0; f < 6; f++) {
                faces[f] = f < payload.faceTextureIds().size() ? payload.faceTextureIds().get(f) : "preset_brick";
            }
            be.applySettings(faces, payload.lit(), payload.shadowless());
        }
    }
}
