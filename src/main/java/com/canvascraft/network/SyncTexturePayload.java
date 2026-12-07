package com.canvascraft.network;

import com.canvascraft.CanvasCraftMod;
import com.canvascraft.client.DynamicAtlasManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SyncTexturePayload(String textureId, List<Integer> pixels) implements CustomPacketPayload {

    public static final Type<SyncTexturePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CanvasCraftMod.MOD_ID, "sync_texture"));

    public static final StreamCodec<ByteBuf, SyncTexturePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SyncTexturePayload::textureId,
            ByteBufCodecs.INT.apply(ByteBufCodecs.list(256)), SyncTexturePayload::pixels,
            SyncTexturePayload::new
    );

    public static SyncTexturePayload of(String textureId, int[] arr) {
        List<Integer> list = new ArrayList<>(256);
        for (int v : arr) list.add(v);
        return new SyncTexturePayload(textureId, list);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(SyncTexturePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (payload.pixels().size() != 256) return;
            int[] arr = new int[256];
            for (int i = 0; i < 256; i++) arr[i] = payload.pixels().get(i);
            DynamicAtlasManager.putTexture(payload.textureId(), arr);
        });
    }
}
