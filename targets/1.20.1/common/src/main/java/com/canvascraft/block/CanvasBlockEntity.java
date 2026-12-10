package com.canvascraft.block;

import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
    public static final int FACE_COUNT = 6;
    private final String[] faceTextures = new String[FACE_COUNT];
    private boolean lit = false;
    private boolean shadowless = false;

    public CanvasBlockEntity(BlockPos pos, BlockState state) {
        super(CanvasPlatform.canvasBe(), pos, state);
        Arrays.fill(faceTextures, "preset_brick");
    }

    public static int faceIndex(Direction dir) {
        return switch (dir) {
            case NORTH -> 0;
            case SOUTH -> 1;
            case WEST -> 2;
            case EAST -> 3;
            case UP -> 4;
            case DOWN -> 5;
        };
    }

    public String getFaceTexture(int idx) {
        if (idx < 0 || idx >= FACE_COUNT) return "preset_brick";
        return faceTextures[idx] != null ? faceTextures[idx] : "preset_brick";
    }

    public String getFaceTexture(Direction dir) {
        return getFaceTexture(faceIndex(dir));
    }

    public List<String> getFaceTextures() {
        return getFaceTextureList();
    }

    public String[] getFaceTexturesCopy() {
        return faceTextures.clone();
    }

    public List<String> getFaceTextureList() {
        return Arrays.asList(faceTextures.clone());
    }

    public String getTextureId() { return getFaceTexture(0); }
    public void applySettings(String texId, boolean lit, boolean shadowless) { applyUniform(texId, lit, shadowless); }
    public boolean isLit() { return lit; }
    public boolean isShadowless() { return shadowless; }

    public void applySettings(String[] faces, boolean lit, boolean shadowless) {
        for (int i = 0; i < FACE_COUNT; i++) {
            this.faceTextures[i] = (faces != null && i < faces.length && faces[i] != null && !faces[i].isEmpty())
                    ? faces[i] : "preset_brick";
        }
        this.lit = lit;
        this.shadowless = shadowless;
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState cur = getBlockState();
            if (cur.hasProperty(CanvasBlock.LIT) && cur.getValue(CanvasBlock.LIT) != lit) {
                level.setBlock(worldPosition, cur.setValue(CanvasBlock.LIT, lit), Block.UPDATE_ALL);
            } else {
                level.sendBlockUpdated(worldPosition, cur, cur, Block.UPDATE_ALL);
            }
        }
    }

    public void applyUniform(String textureId, boolean lit, boolean shadowless) {
        String[] faces = new String[FACE_COUNT];
        Arrays.fill(faces, textureId);
        applySettings(faces, lit, shadowless);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < FACE_COUNT; i++) {
            tag.putString("Face" + i, getFaceTexture(i));
        }
        tag.putBoolean("Lit", lit);
        tag.putBoolean("Shadowless", shadowless);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < FACE_COUNT; i++) {
            String id = tag.getString("Face" + i);
            faceTextures[i] = id.isEmpty() ? "preset_brick" : id;
        }
        lit = tag.getBoolean("Lit");
        shadowless = tag.getBoolean("Shadowless");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
