package com.canvascraft.network;

import com.canvascraft.CanvasCraftMod;
import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.data.CanvasTextureStorage;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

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
            new Type<>(ResourceLocation.fromNamespaceAndPath(CanvasCraftMod.MOD_ID, "save_texture"));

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

    public static void handleServer(SaveTexturePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (payload.faceTextureIds().size() != 6) return;
            if (payload.uniqueIds().size() != payload.uniquePixels().size()) return;
            if (player.blockPosition().distSqr(payload.pos()) > 144.0) return;

            ServerLevel level = player.serverLevel();
            CanvasTextureStorage storage = CanvasTextureStorage.get(level);

            for (int u = 0; u < payload.uniqueIds().size(); u++) {
                List<Integer> list = payload.uniquePixels().get(u);
                if (list.size() != 256) continue;
                int[] arr = new int[256];
                for (int i = 0; i < 256; i++) arr[i] = list.get(i);
                String id = payload.uniqueIds().get(u);
                storage.putTexture(id, arr);
                PacketDistributor.sendToAllPlayers(SyncTexturePayload.of(id, arr));
            }

            if (level.getBlockEntity(payload.pos()) instanceof CanvasBlockEntity be) {
                be.applySettings(payload.faceTextureIds().toArray(new String[0]), payload.lit(), payload.shadowless());
            }
        });
    }
}
