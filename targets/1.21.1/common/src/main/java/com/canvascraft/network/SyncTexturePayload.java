package com.canvascraft.network;

import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.platform.CanvasPlatform;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record SyncTexturePayload(String textureId, List<Integer> pixels) implements CustomPacketPayload {
    public static final Type<SyncTexturePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CanvasPlatform.MOD_ID, "sync_texture"));

    public static final StreamCodec<ByteBuf, SyncTexturePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SyncTexturePayload::textureId,
            ByteBufCodecs.INT.apply(ByteBufCodecs.list(256)), SyncTexturePayload::pixels,
            SyncTexturePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(SyncTexturePayload payload) {
        if (payload.pixels().size() != 256) return;
        int[] arr = new int[256];
        for (int i = 0; i < 256; i++) arr[i] = payload.pixels().get(i);
        CanvasClientHooks.onSyncTexture(payload.textureId(), arr);
    }
}
