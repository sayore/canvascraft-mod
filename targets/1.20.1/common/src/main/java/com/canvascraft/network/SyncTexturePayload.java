package com.canvascraft.network;

import com.canvascraft.platform.CanvasClientHooks;
import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record SyncTexturePayload(String textureId, List<Integer> pixels) {
    public static final ResourceLocation ID = new ResourceLocation(CanvasPlatform.MOD_ID, "sync_texture");

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(textureId);
        int[] arr = new int[256];
        for (int i = 0; i < Math.min(256, pixels.size()); i++) arr[i] = pixels.get(i);
        buf.writeVarIntArray(arr);
    }

    public static SyncTexturePayload decode(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        int[] arr = buf.readVarIntArray(256);
        List<Integer> list = new ArrayList<>(arr.length);
        for (int v : arr) list.add(v);
        return new SyncTexturePayload(id, list);
    }

    public static void handleOnClient(SyncTexturePayload payload) {
        if (payload.pixels().size() != 256) return;
        int[] arr = new int[256];
        for (int i = 0; i < 256; i++) arr[i] = payload.pixels().get(i);
        CanvasClientHooks.onSyncTexture(payload.textureId(), arr);
    }
}
