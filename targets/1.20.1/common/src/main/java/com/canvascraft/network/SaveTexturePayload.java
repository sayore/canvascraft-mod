package com.canvascraft.network;

import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.data.CanvasTextureStorage;
import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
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
) {
    public static final ResourceLocation ID = new ResourceLocation(CanvasPlatform.MOD_ID, "save_texture");

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(faceTextureIds.size());
        for (String s : faceTextureIds) buf.writeUtf(s);
        buf.writeVarInt(uniqueIds.size());
        for (String s : uniqueIds) buf.writeUtf(s);
        buf.writeVarInt(uniquePixels.size());
        for (List<Integer> list : uniquePixels) {
            int[] arr = new int[256];
            for (int i = 0; i < Math.min(256, list.size()); i++) arr[i] = list.get(i);
            buf.writeVarIntArray(arr);
        }
        buf.writeBoolean(lit);
        buf.writeBoolean(shadowless);
    }

    public static SaveTexturePayload decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int fCount = Math.min(6, buf.readVarInt());
        List<String> faces = new ArrayList<>(fCount);
        for (int i = 0; i < fCount; i++) faces.add(buf.readUtf());
        int uCount = Math.min(6, buf.readVarInt());
        List<String> uIds = new ArrayList<>(uCount);
        for (int i = 0; i < uCount; i++) uIds.add(buf.readUtf());
        int pCount = Math.min(6, buf.readVarInt());
        List<List<Integer>> uPix = new ArrayList<>(pCount);
        for (int i = 0; i < pCount; i++) {
            int[] arr = buf.readVarIntArray(256);
            List<Integer> list = new ArrayList<>(256);
            for (int v : arr) list.add(v);
            uPix.add(list);
        }
        boolean lit = buf.readBoolean();
        boolean shadowless = buf.readBoolean();
        return new SaveTexturePayload(pos, faces, uIds, uPix, lit, shadowless);
    }

    public static void handleOnServer(SaveTexturePayload payload, ServerPlayer player) {
        if (player == null) return;
        if (player.blockPosition().distSqr(payload.pos()) > 144.0) return;
        if (!(player.level() instanceof ServerLevel sl)) return;

        CanvasTextureStorage storage = CanvasTextureStorage.get(sl.getServer());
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
