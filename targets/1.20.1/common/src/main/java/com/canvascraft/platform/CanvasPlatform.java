package com.canvascraft.platform;

import com.canvascraft.block.CanvasBlock;
import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.item.PixelBrushItem;
import com.canvascraft.network.SaveTexturePayload;
import com.canvascraft.network.SyncTexturePayload;
import com.canvascraft.recipe.ShapedWithSettingsRecipe;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class CanvasPlatform {
    public static final String MOD_ID = "canvascraft";
    public static final String NBT_SETTINGS_KEY = "CanvasSettings";

    public record CanvasSettings(List<String> faceTextures, boolean lit, boolean shadowless) {
        public static CanvasSettings uniform(String texId, boolean lit, boolean shadowless) {
            return new CanvasSettings(List.of(texId, texId, texId, texId, texId, texId), lit, shadowless);
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            for (int i = 0; i < 6; i++) {
                String id = i < faceTextures.size() ? faceTextures.get(i) : "preset_brick";
                tag.putString("Face" + i, id);
            }
            tag.putBoolean("Lit", lit);
            tag.putBoolean("Shadowless", shadowless);
            return tag;
        }

        public static @Nullable CanvasSettings fromStack(ItemStack stack) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains(NBT_SETTINGS_KEY)) return null;
            CompoundTag s = tag.getCompound(NBT_SETTINGS_KEY);
            List<String> faces = new ArrayList<>(6);
            for (int i = 0; i < 6; i++) {
                String id = s.getString("Face" + i);
                faces.add(id.isEmpty() ? "preset_brick" : id);
            }
            return new CanvasSettings(List.copyOf(faces), s.getBoolean("Lit"), s.getBoolean("Shadowless"));
        }

        public static void writeToStack(ItemStack stack, CanvasSettings settings) {
            stack.getOrCreateTag().put(NBT_SETTINGS_KEY, settings.toTag());
        }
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
    private static Supplier<RecipeSerializer<ShapedWithSettingsRecipe>> shapedWithSettings;
    private static Bridge bridge;

    private CanvasPlatform() {}

    public static void init(
            Supplier<CanvasBlock> blockSup,
            Supplier<BlockItem> blockItemSup,
            Supplier<PixelBrushItem> brushSup,
            Supplier<BlockEntityType<CanvasBlockEntity>> beSup,
            Supplier<RecipeSerializer<ShapedWithSettingsRecipe>> shapedSup,
            Bridge platformBridge
    ) {
        canvasBlock = blockSup;
        canvasBlockItem = blockItemSup;
        pixelBrush = brushSup;
        canvasBe = beSup;
        shapedWithSettings = shapedSup;
        bridge = platformBridge;
    }

    public static CanvasBlock canvasBlock() { return canvasBlock.get(); }
    public static BlockItem canvasBlockItem() { return canvasBlockItem.get(); }
    public static PixelBrushItem pixelBrush() { return pixelBrush.get(); }
    public static BlockEntityType<CanvasBlockEntity> canvasBe() { return canvasBe.get(); }
    public static RecipeSerializer<ShapedWithSettingsRecipe> shapedWithSettingsSerializer() { return shapedWithSettings.get(); }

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
