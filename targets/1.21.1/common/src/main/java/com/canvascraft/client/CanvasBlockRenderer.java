package com.canvascraft.client;

import com.canvascraft.block.CanvasBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

public class CanvasBlockRenderer implements BlockEntityRenderer<CanvasBlockEntity> {
    public CanvasBlockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(CanvasBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        VertexConsumer vc = bufferSource.getBuffer(
                RenderType.entitySolid(DynamicAtlasManager.getAtlasLocation())
        );

        boolean shadowless = be.isShadowless();
        int light = shadowless ? LightTexture.FULL_BRIGHT : packedLight;
        Matrix4f mat = poseStack.last().pose();
        PoseStack.Pose pose = poseStack.last();

        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();

        if (shouldRenderFace(level, pos, Direction.NORTH, 0, 1, be)) {
            float[] uv = DynamicAtlasManager.getUv(be.getFaceTexture(0));
            int c = shadowless ? 255 : 204;
            quad(vc, mat, pose, c, light, uv, 0, 0, -1,
                    1, 0, 0,  0, 0, 0,  0, 1, 0,  1, 1, 0);
        }
        if (shouldRenderFace(level, pos, Direction.SOUTH, 1, 0, be)) {
            float[] uv = DynamicAtlasManager.getUv(be.getFaceTexture(1));
            int c = shadowless ? 255 : 204;
            quad(vc, mat, pose, c, light, uv, 0, 0, 1,
                    0, 0, 1,  1, 0, 1,  1, 1, 1,  0, 1, 1);
        }
        if (shouldRenderFace(level, pos, Direction.WEST, 2, 3, be)) {
            float[] uv = DynamicAtlasManager.getUv(be.getFaceTexture(2));
            int c = shadowless ? 255 : 153;
            quad(vc, mat, pose, c, light, uv, -1, 0, 0,
                    0, 0, 0,  0, 0, 1,  0, 1, 1,  0, 1, 0);
        }
        if (shouldRenderFace(level, pos, Direction.EAST, 3, 2, be)) {
            float[] uv = DynamicAtlasManager.getUv(be.getFaceTexture(3));
            int c = shadowless ? 255 : 153;
            quad(vc, mat, pose, c, light, uv, 1, 0, 0,
                    1, 0, 1,  1, 0, 0,  1, 1, 0,  1, 1, 1);
        }
        if (shouldRenderFace(level, pos, Direction.DOWN, 4, 5, be)) {
            float[] uv = DynamicAtlasManager.getUv(be.getFaceTexture(4));
            int c = shadowless ? 255 : 128;
            quad(vc, mat, pose, c, light, uv, 0, -1, 0,
                    0, 0, 0,  1, 0, 0,  1, 0, 1,  0, 0, 1);
        }
        if (shouldRenderFace(level, pos, Direction.UP, 5, 4, be)) {
            float[] uv = DynamicAtlasManager.getUv(be.getFaceTexture(5));
            int c = 255;
            quad(vc, mat, pose, c, light, uv, 0, 1, 0,
                    0, 1, 1,  1, 1, 1,  1, 1, 0,  0, 1, 0);
        }
    }

    private static boolean shouldRenderFace(Level level, BlockPos pos, Direction dir,
                                            int selfFace, int otherFace, CanvasBlockEntity self) {
        if (level == null) return true;
        if (level.getBlockEntity(pos.relative(dir)) instanceof CanvasBlockEntity other) {
            return !other.getFaceTexture(otherFace).equals(self.getFaceTexture(selfFace))
                    || other.isShadowless() != self.isShadowless();
        }
        return true;
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             int shade, int light, float[] uv,
                             float nx, float ny, float nz,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        vc.addVertex(mat, x0, y0, z0).setColor(shade, shade, shade, 255).setUv(u0, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(shade, shade, shade, 255).setUv(u1, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(shade, shade, shade, 255).setUv(u1, v0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(shade, shade, shade, 255).setUv(u0, v0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
