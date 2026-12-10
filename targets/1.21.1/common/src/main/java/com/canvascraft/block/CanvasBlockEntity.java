package com.canvascraft.block;

import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

public class CanvasBlockEntity extends BlockEntity {
    private final String[] faceTextures = {
            "default_canvas", "default_canvas", "default_canvas",
            "default_canvas", "default_canvas", "default_canvas"
    };
    private boolean lit = false;
    private boolean shadowless = false;

    public CanvasBlockEntity(BlockPos pos, BlockState state) {
        super(CanvasPlatform.canvasBe(), pos, state);
    }

    public String getTextureId() {
        return faceTextures[0];
    }

    public String getFaceTexture(int faceIdx) {
        if (faceIdx < 0 || faceIdx >= 6) return faceTextures[0];
        return faceTextures[faceIdx];
    }

    public List<String> getFaceTextures() {
        return List.of(faceTextures);
    }

    public boolean isLit() {
        return lit;
    }

    public boolean isShadowless() {
        return shadowless;
    }

    public void applySettings(String uniformTex, boolean lit, boolean shadowless) {
        String tex = (uniformTex == null || uniformTex.isBlank()) ? "default_canvas" : uniformTex;
        applySettings(new String[]{tex, tex, tex, tex, tex, tex}, lit, shadowless);
    }

    public void applySettings(String[] faces6, boolean lit, boolean shadowless) {
        for (int i = 0; i < 6; i++) {
            String t = (faces6 != null && i < faces6.length && faces6[i] != null && !faces6[i].isBlank())
                    ? faces6[i] : "default_canvas";
            this.faceTextures[i] = t;
        }
        this.lit = lit;
        this.shadowless = shadowless;
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            BlockState newState = state.hasProperty(CanvasBlock.LIT) && state.getValue(CanvasBlock.LIT) != lit
                    ? state.setValue(CanvasBlock.LIT, lit)
                    : state;
            if (newState != state) {
                level.setBlock(worldPosition, newState, Block.UPDATE_ALL);
            }
            level.sendBlockUpdated(worldPosition, state, newState, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < 6; i++) {
            tag.putString("Face" + i, faceTextures[i]);
        }
        tag.putBoolean("Lit", lit);
        tag.putBoolean("Shadowless", shadowless);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Face0")) {
            for (int i = 0; i < 6; i++) {
                String v = tag.getString("Face" + i);
                faceTextures[i] = v.isBlank() ? "default_canvas" : v;
            }
        } else if (tag.contains("TextureId")) {
            Arrays.fill(faceTextures, tag.getString("TextureId"));
        }
        if (tag.contains("Lit")) lit = tag.getBoolean("Lit");
        if (tag.contains("Shadowless")) shadowless = tag.getBoolean("Shadowless");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
