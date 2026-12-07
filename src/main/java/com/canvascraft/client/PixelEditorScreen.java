package com.canvascraft.client;

import com.canvascraft.block.CanvasBlockEntity;
import com.canvascraft.data.CanvasPresets;
import com.canvascraft.network.SaveTexturePayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class PixelEditorScreen extends Screen {
    private static final int PANEL_W = 422;
    private static final int PANEL_H = 232;
    private static final int CANVAS_SIZE = 16;
    private static final int CELL_PX = 9; // 144x144 canvas

    private static final String[] FACE_LABELS = {"All", "N", "S", "W", "E", "U", "D"};
    private static final int[] FACE_INDICES = {-1, 0, 1, 2, 3, 5, 4};

    private enum Tool { PEN, FILL, LINE, RECT, SELECT, SHADE, NOISE, EYEDROPPER }

    private final BlockPos pos;
    private final int[][] facePixels = new int[6][256];
    private final Deque<int[][]> undoStack = new ArrayDeque<>();
    private final Deque<int[][]> redoStack = new ArrayDeque<>();
    private final Random rng = new Random();

    private int activeFace = -1; // -1 = All
    private Tool tool = Tool.PEN;
    private boolean showGrid = true;
    private boolean mirrorX = false;
    private boolean lit;
    private boolean shadowless;
    private int paletteIdx = 0;

    private int red = 255;
    private int green = 64;
    private int blue = 96;
    private int draggingChannel = -1;
    private boolean painting = false;
    private boolean rotatingPreview = false;

    // Shape / Selection state
    private boolean draggingShape = false;
    private int shapeStartX, shapeStartY, shapeEndX, shapeEndY;
    private boolean hasSelection = false;
    private int selX0, selY0, selX1, selY1;
    private boolean movingSelection = false;
    private int moveLastX, moveLastY;

    private float previewYaw = -35.0f;
    private float previewPitch = 25.0f;

    private int left;
    private int top;

    public PixelEditorScreen(BlockPos pos, List<String> faceTextures, boolean lit, boolean shadowless) {
        super(Component.literal("CanvasCraft Studio"));
        this.pos = pos;
        for (int f = 0; f < 6; f++) {
            String tex = (faceTextures != null && f < faceTextures.size()) ? faceTextures.get(f) : "default_canvas";
            this.facePixels[f] = DynamicAtlasManager.getPixels(tex);
        }
        this.lit = lit;
        this.shadowless = shadowless;
        syncPreviewAtlas();
    }

    public static void openFor(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getBlockEntity(pos) instanceof CanvasBlockEntity be) {
            mc.setScreen(new PixelEditorScreen(pos, be.getFaceTextures(), be.isLit(), be.isShadowless()));
        }
    }

    @Override
    protected void init() {
        this.left = (this.width - PANEL_W) / 2;
        this.top = (this.height - PANEL_H) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int[] editingPixels() {
        return facePixels[activeFace < 0 ? 0 : activeFace];
    }

    private void syncPreviewAtlas() {
        for (int f = 0; f < 6; f++) {
            DynamicAtlasManager.putTexture("__preview_" + f, facePixels[f]);
        }
    }

    private int currentArgb() {
        return 0xFF000000 | ((red & 0xFF) << 16) | ((green & 0xFF) << 8) | (blue & 0xFF);
    }

    private void pushUndo() {
        if (undoStack.size() >= 24) undoStack.removeLast();
        undoStack.push(cloneFaces());
        redoStack.clear();
    }

    private int[][] cloneFaces() {
        int[][] copy = new int[6][256];
        for (int f = 0; f < 6; f++) System.arraycopy(facePixels[f], 0, copy[f], 0, 256);
        return copy;
    }

    private void restoreFaces(int[][] src) {
        for (int f = 0; f < 6; f++) System.arraycopy(src[f], 0, facePixels[f], 0, 256);
        syncPreviewAtlas();
    }

    private int[] computeShadeRamp(int r, int g, int b) {
        int[] ramp = new int[9];
        for (int i = 0; i < 9; i++) {
            int step = i - 4; // -4..+4
            if (step == 0) {
                ramp[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            } else if (step < 0) {
                float f = 1.0f + step * 0.17f; // darker + cool shadow shift
                int nr = clamp255(Math.round(r * f - Math.abs(step) * 3));
                int ng = clamp255(Math.round(g * f));
                int nb = clamp255(Math.round(b * (f + 0.05f) + Math.abs(step) * 3));
                ramp[i] = 0xFF000000 | (nr << 16) | (ng << 8) | nb;
            } else {
                float f = step * 0.17f; // lighter + warm highlight shift
                int nr = clamp255(Math.round(r + (255 - r) * f + step * 3));
                int ng = clamp255(Math.round(g + (255 - g) * f + step * 2));
                int nb = clamp255(Math.round(b + (255 - b) * (f * 0.85f)));
                ramp[i] = 0xFF000000 | (nr << 16) | (ng << 8) | nb;
            }
        }
        return ramp;
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        if (!rotatingPreview) {
            previewYaw = (previewYaw + partialTick * 0.45f) % 360.0f;
        }

        // Studio backdrop
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF210131A);
        g.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF334155);

        // Header bar
        g.fill(left + 1, top + 1, left + PANEL_W - 1, top + 20, 0xFF181E29);
        g.fill(left + 1, top + 20, left + PANEL_W - 1, top + 21, 0xFF283244);
        g.drawString(font, "CanvasCraft Studio", left + 8, top + 6, 0xFFE2E8F0, false);

        int cx = left + 8;
        int cy = top + 40;
        if (hasSelection) {
            g.drawString(font, String.format("Sel: %dx%d", selX1 - selX0 + 1, selY1 - selY0 + 1),
                    left + 116, top + 6, 0xFF38BDF8, false);
        } else if (mouseX >= cx && mouseX < cx + 144 && mouseY >= cy && mouseY < cy + 144) {
            int hx = (mouseX - cx) / CELL_PX;
            int hy = (mouseY - cy) / CELL_PX;
            g.drawString(font, String.format("(%d, %d)", hx, hy), left + 116, top + 6, 0xFF94A3B8, false);
        }

        if (ModList.get().isLoaded("trueanti")) {
            g.drawString(font, "[TrueAnti]", left + 186, top + 6, 0xFF4ADE80, false);
        }
        g.drawString(font, String.format("#%06X", currentArgb() & 0xFFFFFF), left + PANEL_W - 54, top + 6, 0xFF7DD3FC, false);

        // Left Column: Face Selector
        int fsy = top + 24;
        for (int i = 0; i < FACE_LABELS.length; i++) {
            int fx = cx + i * 21;
            int fw = (i == 0) ? 20 : 19;
            boolean sel = FACE_INDICES[i] == activeFace;
            drawStudioBtn(g, fx, fsy, fw, 14, FACE_LABELS[i], sel, mouseX, mouseY);
        }

        // 16x16 Canvas
        int[] viewPx = editingPixels();
        for (int y = 0; y < CANVAS_SIZE; y++) {
            for (int x = 0; x < CANVAS_SIZE; x++) {
                int px = cx + x * CELL_PX;
                int py = cy + y * CELL_PX;
                g.fill(px, py, px + CELL_PX, py + CELL_PX, viewPx[y * CANVAS_SIZE + x]);
                if (showGrid) {
                    g.fill(px, py, px + CELL_PX, py + 1, 0x22000000);
                    g.fill(px, py, px + 1, py + CELL_PX, 0x22000000);
                }
            }
        }
        // Ghost preview for Line / Rect
        if (draggingShape && (tool == Tool.LINE || tool == Tool.RECT)) {
            int ghost = (currentArgb() & 0x00FFFFFF) | 0xAA000000;
            for (int[] pt : computeShapePoints(tool, shapeStartX, shapeStartY, shapeEndX, shapeEndY)) {
                int px = cx + pt[0] * CELL_PX;
                int py = cy + pt[1] * CELL_PX;
                g.fill(px, py, px + CELL_PX, py + CELL_PX, ghost);
            }
        }
        // Marquee selection outline
        if (hasSelection) {
            int sx0 = cx + selX0 * CELL_PX;
            int sy0 = cy + selY0 * CELL_PX;
            int sw = (selX1 - selX0 + 1) * CELL_PX;
            int sh = (selY1 - selY0 + 1) * CELL_PX;
            g.renderOutline(sx0, sy0, sw, sh, 0xFF38BDF8);
        }
        g.renderOutline(cx - 1, cy - 1, 146, 146, 0xFF475569);

        // Transform & Quick Row 1 (FlipH, FlipV, Rot90, ->All)
        String[] xforms = {"FlipH", "FlipV", "Rot90", "->All"};
        for (int i = 0; i < 4; i++) {
            int tx = cx + i * 37;
            drawStudioBtn(g, tx, top + 189, 35, 15, xforms[i], false, mouseX, mouseY);
        }

        // Row 2: Grid, MirX, Undo, Redo
        drawToggleBtn(g, cx, top + 207, 34, 15, "Grid", showGrid);
        drawToggleBtn(g, cx + 37, top + 207, 34, 15, "MirX", mirrorX);
        drawStudioBtn(g, cx + 74, top + 207, 35, 15, "Undo", !undoStack.isEmpty(), mouseX, mouseY);
        drawStudioBtn(g, cx + 111, top + 207, 35, 15, "Redo", !redoStack.isEmpty(), mouseX, mouseY);

        // Center Column: 3D Preview + 2x4 Tools + 3 Import/Clear
        int mx = left + 162;
        int mw = 102;
        g.fill(mx, top + 24, mx + mw, top + 98, 0xFF0B0E14);
        g.renderOutline(mx, top + 24, mw, 74, 0xFF334155);
        render3DCubePreview(g, mx + mw / 2, top + 61);
        g.drawString(font, "3D", mx + 4, top + 27, 0xFF64748B, false);

        Tool[] toolOrder = {Tool.PEN, Tool.FILL, Tool.LINE, Tool.RECT, Tool.SELECT, Tool.SHADE, Tool.NOISE, Tool.EYEDROPPER};
        String[] toolLabels = {"Pen", "Fill", "Line", "Rect", "Select", "Shade", "Noise", "Pick"};
        for (int i = 0; i < 8; i++) {
            int col = i % 2;
            int row = i / 2;
            int tx = mx + col * 52;
            int ty = top + 102 + row * 17;
            drawStudioBtn(g, tx, ty, 50, 15, toolLabels[i], tool == toolOrder[i], mouseX, mouseY);
        }

        // Import Tex / Import Pal / Canvas Pal / Clear
        drawStudioBtn(g, mx, top + 172, 50, 15, "ImpTex", false, mouseX, mouseY);
        drawStudioBtn(g, mx + 52, top + 172, 50, 15, "ImpPal", false, mouseX, mouseY);
        drawStudioBtn(g, mx, top + 190, 50, 15, "CanPal", false, mouseX, mouseY);
        drawStudioBtn(g, mx + 52, top + 190, 50, 15, "Clear", false, mouseX, mouseY);

        // Templates compact row
        String[] tpls = {"Brick", "Tile", "Heart"};
        for (int i = 0; i < 3; i++) {
            drawStudioBtn(g, mx + i * 35, top + 208, 32, 14, tpls[i], false, mouseX, mouseY);
        }

        // Right Column: Color Swatch, 9-Step Shade Ramp, R/G/B Sliders, Palette, Toggles, Save
        int rx = left + 270;
        int rw = 144;

        g.fill(rx, top + 24, rx + rw, top + 39, currentArgb());
        g.renderOutline(rx, top + 24, rw, 15, 0xFF64748B);

        // 9-step Hue-Shifted Shade Ramp
        int[] ramp = computeShadeRamp(red, green, blue);
        for (int i = 0; i < 9; i++) {
            int sx = rx + i * 16;
            int sy = top + 42;
            g.fill(sx, sy, sx + 15, sy + 13, ramp[i]);
            g.renderOutline(sx, sy, 15, 13, i == 4 ? 0xFFFFFFFF : 0xFF334155);
        }

        drawSlider(g, rx, top + 59, rw, "R", red, 0xFFEF4444);
        drawSlider(g, rx, top + 74, rw, "G", green, 0xFF22C55E);
        drawSlider(g, rx, top + 89, rw, "B", blue, 0xFF3B82F6);

        int psy = top + 105;
        drawStudioBtn(g, rx, psy, 16, 13, "<", false, mouseX, mouseY);
        g.fill(rx + 18, psy, rx + rw - 18, psy + 13, 0xFF161B24);
        g.renderOutline(rx + 18, psy, rw - 36, 13, 0xFF334155);
        g.drawCenteredString(font, PalettePresets.name(paletteIdx), rx + rw / 2, psy + 3, 0xFF7DD3FC);
        drawStudioBtn(g, rx + rw - 16, psy, 16, 13, ">", false, mouseX, mouseY);

        int[] activePal = PalettePresets.colors(paletteIdx);
        for (int i = 0; i < activePal.length; i++) {
            int sc = i % 8;
            int sr = i / 8;
            int sx = rx + sc * 18;
            int sy = top + 121 + sr * 14;
            g.fill(sx, sy, sx + 16, sy + 12, activePal[i]);
            g.renderOutline(sx, sy, 16, 12, 0xFF334155);
        }

        drawToggleBtn(g, rx, top + 153, rw, 17, lit ? "Light: ON (15)" : "Light: OFF (0)", lit);
        drawToggleBtn(g, rx, top + 173, rw, 17,
                shadowless ? "TrueAnti: Shadowless" : "Shading: Normal", shadowless);

        int sby = top + 196;
        boolean saveHover = mouseX >= rx && mouseX < rx + rw && mouseY >= sby && mouseY < sby + 26;
        g.fill(rx, sby, rx + rw, sby + 26, saveHover ? 0xFF1F6A44 : 0xFF195436);
        g.renderOutline(rx, sby, rw, 26, 0xFF34D399);
        g.drawCenteredString(font, "Save & Apply", rx + rw / 2, sby + 9, 0xFFFFFFFF);
    }

    private void drawStudioBtn(GuiGraphics g, int x, int y, int w, int h, String label, boolean active, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        int bg = active ? 0xFF1E3A5F : (hover ? 0xFF263042 : 0xFF1A202C);
        int border = active ? 0xFF38BDF8 : (hover ? 0xFF64748B : 0xFF334155);
        g.fill(x, y, x + w, y + h, bg);
        g.renderOutline(x, y, w, h, border);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, active ? 0xFFFFFFFF : 0xFFCBD5E1);
    }

    private void drawToggleBtn(GuiGraphics g, int x, int y, int w, int h, String label, boolean on) {
        g.fill(x, y, x + w, y + h, on ? 0xFF1E4436 : 0xFF1D222E);
        g.renderOutline(x, y, w, h, on ? 0xFF4ADE80 : 0xFF3B4559);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    private void drawSlider(GuiGraphics g, int x, int y, int w, String label, int val, int barColor) {
        g.drawString(font, label, x, y + 2, 0xFFCBD5E1, false);
        int bx = x + 12;
        int bw = w - 38;
        g.fill(bx, y + 1, bx + bw, y + 10, 0xFF0B0E14);
        g.renderOutline(bx, y + 1, bw, 9, 0xFF334155);
        int fillW = (int) ((val / 255.0f) * bw);
        g.fill(bx + 1, y + 2, bx + Math.max(1, fillW), y + 9, barColor);
        g.drawString(font, String.valueOf(val), bx + bw + 4, y + 2, 0xFFCBD5E1, false);
    }

    private void render3DCubePreview(GuiGraphics g, int centerX, int centerY) {
        g.flush();
        RenderSystem.enableDepthTest();

        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(centerX, centerY, 100.0f);
        ps.scale(30.0f, -30.0f, 30.0f);
        ps.mulPose(Axis.XP.rotationDegrees(previewPitch));
        ps.mulPose(Axis.YP.rotationDegrees(previewYaw));
        ps.translate(-0.5f, -0.5f, -0.5f);

        VertexConsumer vc = g.bufferSource().getBuffer(
                RenderType.entitySolid(DynamicAtlasManager.getAtlasLocation())
        );
        Matrix4f mat = ps.last().pose();
        PoseStack.Pose pose = ps.last();
        int light = LightTexture.FULL_BRIGHT;

        cubeQuad(vc, mat, pose, shadowless ? 255 : 204, light, DynamicAtlasManager.getUv("__preview_0"),
                0, 0, -1,  1, 0, 0,  0, 0, 0,  0, 1, 0,  1, 1, 0);
        cubeQuad(vc, mat, pose, shadowless ? 255 : 204, light, DynamicAtlasManager.getUv("__preview_1"),
                0, 0, 1,   0, 0, 1,  1, 0, 1,  1, 1, 1,  0, 1, 1);
        cubeQuad(vc, mat, pose, shadowless ? 255 : 153, light, DynamicAtlasManager.getUv("__preview_2"),
                -1, 0, 0,  0, 0, 0,  0, 0, 1,  0, 1, 1,  0, 1, 0);
        cubeQuad(vc, mat, pose, shadowless ? 255 : 153, light, DynamicAtlasManager.getUv("__preview_3"),
                1, 0, 0,   1, 0, 1,  1, 0, 0,  1, 1, 0,  1, 1, 1);
        cubeQuad(vc, mat, pose, shadowless ? 255 : 128, light, DynamicAtlasManager.getUv("__preview_4"),
                0, -1, 0,  0, 0, 0,  1, 0, 0,  1, 0, 1,  0, 0, 1);
        cubeQuad(vc, mat, pose, 255, light, DynamicAtlasManager.getUv("__preview_5"),
                0, 1, 0,   0, 1, 1,  1, 1, 1,  1, 1, 0,  0, 1, 0);

        g.flush();
        ps.popPose();
        RenderSystem.disableDepthTest();
    }

    private static void cubeQuad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int cx = left + 8;
        int cy = top + 40;
        int mx = left + 162;

        if (button == 0 && mouseX >= mx && mouseX < mx + 102 && mouseY >= top + 24 && mouseY < top + 98) {
            rotatingPreview = true;
            return true;
        }

        // Canvas interaction
        if (mouseX >= cx && mouseX < cx + 144 && mouseY >= cy && mouseY < cy + 144) {
            int gx = (int) ((mouseX - cx) / CELL_PX);
            int gy = (int) ((mouseY - cy) / CELL_PX);

            if (button == 1) {
                if (tool == Tool.SHADE) {
                    pushUndo();
                    applyShadeAt(gx, gy, true);
                    syncPreviewAtlas();
                } else {
                    pickColor(editingPixels()[gy * CANVAS_SIZE + gx]);
                }
                return true;
            }
            if (button == 0) {
                if (tool == Tool.EYEDROPPER) {
                    pickColor(editingPixels()[gy * CANVAS_SIZE + gx]);
                    return true;
                }
                if (tool == Tool.SELECT) {
                    if (hasSelection && gx >= selX0 && gx <= selX1 && gy >= selY0 && gy <= selY1) {
                        pushUndo();
                        movingSelection = true;
                        moveLastX = gx;
                        moveLastY = gy;
                    } else {
                        draggingShape = true;
                        shapeStartX = shapeEndX = gx;
                        shapeStartY = shapeEndY = gy;
                        hasSelection = true;
                        selX0 = selX1 = gx;
                        selY0 = selY1 = gy;
                    }
                    return true;
                }
                pushUndo();
                if (tool == Tool.FILL) {
                    applyFloodFill(gx, gy, editingPixels()[gy * CANVAS_SIZE + gx], currentArgb());
                    syncPreviewAtlas();
                } else if (tool == Tool.LINE || tool == Tool.RECT) {
                    draggingShape = true;
                    shapeStartX = shapeEndX = gx;
                    shapeStartY = shapeEndY = gy;
                } else if (tool == Tool.SHADE) {
                    painting = true;
                    applyShadeAt(gx, gy, false);
                    syncPreviewAtlas();
                } else {
                    painting = true;
                    applyBrushAt(gx, gy);
                    syncPreviewAtlas();
                }
                return true;
            }
        }

        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        // Face selector
        for (int i = 0; i < FACE_LABELS.length; i++) {
            int fx = cx + i * 21;
            int fw = (i == 0) ? 20 : 19;
            if (mouseX >= fx && mouseX < fx + fw && mouseY >= top + 24 && mouseY < top + 38) {
                activeFace = FACE_INDICES[i];
                return true;
            }
        }

        // FlipH, FlipV, Rot90, ->All
        if (mouseY >= top + 189 && mouseY < top + 204) {
            for (int i = 0; i < 4; i++) {
                int tx = cx + i * 37;
                if (mouseX >= tx && mouseX < tx + 35) {
                    pushUndo();
                    if (i == 0) flipActive(true);
                    else if (i == 1) flipActive(false);
                    else if (i == 2) rotate90Active();
                    else {
                        int[] cur = editingPixels().clone();
                        for (int f = 0; f < 6; f++) System.arraycopy(cur, 0, facePixels[f], 0, 256);
                    }
                    syncPreviewAtlas();
                    return true;
                }
            }
        }

        // Grid, MirX, Undo, Redo
        if (mouseY >= top + 207 && mouseY < top + 222) {
            if (mouseX >= cx && mouseX < cx + 34) { showGrid = !showGrid; return true; }
            if (mouseX >= cx + 37 && mouseX < cx + 71) { mirrorX = !mirrorX; return true; }
            if (mouseX >= cx + 74 && mouseX < cx + 109) { doUndo(); return true; }
            if (mouseX >= cx + 111 && mouseX < cx + 146) { doRedo(); return true; }
        }

        // 2x4 Tools
        Tool[] toolOrder = {Tool.PEN, Tool.FILL, Tool.LINE, Tool.RECT, Tool.SELECT, Tool.SHADE, Tool.NOISE, Tool.EYEDROPPER};
        for (int i = 0; i < 8; i++) {
            int col = i % 2;
            int row = i / 2;
            int tx = mx + col * 52;
            int ty = top + 102 + row * 17;
            if (mouseX >= tx && mouseX < tx + 50 && mouseY >= ty && mouseY < ty + 15) {
                tool = toolOrder[i];
                if (tool != Tool.SELECT) hasSelection = false;
                return true;
            }
        }

        // ImpTex, ImpPal, CanPal, Clear
        if (mouseY >= top + 172 && mouseY < top + 187) {
            if (mouseX >= mx && mouseX < mx + 50) {
                pushUndo();
                writeToActiveFaces(BlockTextureSampler.getLastSampledPixels());
                syncPreviewAtlas();
                return true;
            }
            if (mouseX >= mx + 52 && mouseX < mx + 102) {
                PalettePresets.setSampled(BlockTextureSampler.getLastSampledPalette());
                paletteIdx = PalettePresets.sampledIndex();
                return true;
            }
        }
        if (mouseY >= top + 190 && mouseY < top + 205) {
            if (mouseX >= mx && mouseX < mx + 50) {
                PalettePresets.setSampled(PalettePresets.extractPalette(editingPixels()));
                paletteIdx = PalettePresets.sampledIndex();
                return true;
            }
            if (mouseX >= mx + 52 && mouseX < mx + 102) {
                pushUndo();
                int[] filled = new int[256];
                Arrays.fill(filled, currentArgb());
                writeToActiveFaces(filled);
                syncPreviewAtlas();
                return true;
            }
        }

        // Templates
        if (mouseY >= top + 208 && mouseY < top + 222) {
            for (int i = 0; i < 3; i++) {
                int tx = mx + i * 35;
                if (mouseX >= tx && mouseX < tx + 32) {
                    pushUndo();
                    int[] src = switch (i) {
                        case 0 -> CanvasPresets.makeBrick();
                        case 1 -> CanvasPresets.makeTile();
                        default -> CanvasPresets.makeHeart();
                    };
                    writeToActiveFaces(src);
                    syncPreviewAtlas();
                    return true;
                }
            }
        }

        int rx = left + 270;
        int rw = 144;

        // 9-step Shade Ramp
        if (mouseY >= top + 42 && mouseY < top + 55) {
            int[] ramp = computeShadeRamp(red, green, blue);
            for (int i = 0; i < 9; i++) {
                int sx = rx + i * 16;
                if (mouseX >= sx && mouseX < sx + 15) {
                    pickColor(ramp[i]);
                    return true;
                }
            }
        }

        // Sliders
        int[] sliderYs = {top + 59, top + 74, top + 89};
        for (int c = 0; c < 3; c++) {
            int sy = sliderYs[c];
            if (mouseX >= rx + 12 && mouseX <= rx + rw - 26 && mouseY >= sy && mouseY <= sy + 12) {
                draggingChannel = c;
                updateSlider(c, mouseX, rx + 12, rw - 38);
                return true;
            }
        }

        // Palette switcher
        int psy = top + 105;
        if (mouseY >= psy && mouseY < psy + 13) {
            if (mouseX >= rx && mouseX < rx + 16) {
                paletteIdx = Math.floorMod(paletteIdx - 1, PalettePresets.count());
                return true;
            }
            if (mouseX >= rx + rw - 16 && mouseX < rx + rw) {
                paletteIdx = Math.floorMod(paletteIdx + 1, PalettePresets.count());
                return true;
            }
        }

        // Swatches
        int[] activePal = PalettePresets.colors(paletteIdx);
        for (int i = 0; i < activePal.length; i++) {
            int sc = i % 8;
            int sr = i / 8;
            int sx = rx + sc * 18;
            int sy = top + 121 + sr * 14;
            if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 12) {
                pickColor(activePal[i]);
                return true;
            }
        }

        if (mouseX >= rx && mouseX < rx + rw && mouseY >= top + 153 && mouseY < top + 170) {
            lit = !lit;
            return true;
        }
        if (mouseX >= rx && mouseX < rx + rw && mouseY >= top + 173 && mouseY < top + 190) {
            shadowless = !shadowless;
            return true;
        }

        if (mouseX >= rx && mouseX < rx + rw && mouseY >= top + 196 && mouseY < top + 222) {
            saveAndApply();
            onClose();
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (rotatingPreview) {
            previewYaw = (previewYaw + (float) dragX * 1.2f) % 360.0f;
            previewPitch = Math.max(-85.0f, Math.min(85.0f, previewPitch + (float) dragY * 1.2f));
            return true;
        }
        if (draggingChannel >= 0) {
            updateSlider(draggingChannel, mouseX, left + 270 + 12, 144 - 38);
            return true;
        }
        int cx = left + 8;
        int cy = top + 40;
        if (mouseX >= cx && mouseX < cx + 144 && mouseY >= cy && mouseY < cy + 144) {
            int gx = (int) ((mouseX - cx) / CELL_PX);
            int gy = (int) ((mouseY - cy) / CELL_PX);
            if (movingSelection) {
                int dx = gx - moveLastX;
                int dy = gy - moveLastY;
                if (dx != 0 || dy != 0) {
                    moveSelectionBy(dx, dy);
                    moveLastX = gx;
                    moveLastY = gy;
                    syncPreviewAtlas();
                }
                return true;
            }
            if (draggingShape) {
                shapeEndX = gx;
                shapeEndY = gy;
                if (tool == Tool.SELECT) {
                    selX0 = Math.min(shapeStartX, shapeEndX);
                    selY0 = Math.min(shapeStartY, shapeEndY);
                    selX1 = Math.max(shapeStartX, shapeEndX);
                    selY1 = Math.max(shapeStartY, shapeEndY);
                }
                return true;
            }
            if (painting) {
                if (tool == Tool.SHADE) applyShadeAt(gx, gy, false);
                else applyBrushAt(gx, gy);
                syncPreviewAtlas();
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingShape && (tool == Tool.LINE || tool == Tool.RECT)) {
            int col = currentArgb();
            for (int[] pt : computeShapePoints(tool, shapeStartX, shapeStartY, shapeEndX, shapeEndY)) {
                setPixelActive(pt[0], pt[1], col);
            }
            syncPreviewAtlas();
        }
        draggingChannel = -1;
        painting = false;
        rotatingPreview = false;
        draggingShape = false;
        movingSelection = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean ctrl = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        if (ctrl && keyCode == GLFW.GLFW_KEY_Z) {
            doUndo();
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_Y) {
            doRedo();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && hasSelection) {
            hasSelection = false;
            return true;
        }
        int dx = 0, dy = 0;
        if (keyCode == GLFW.GLFW_KEY_LEFT) dx = -1;
        else if (keyCode == GLFW.GLFW_KEY_RIGHT) dx = 1;
        else if (keyCode == GLFW.GLFW_KEY_UP) dy = -1;
        else if (keyCode == GLFW.GLFW_KEY_DOWN) dy = 1;
        if (dx != 0 || dy != 0) {
            pushUndo();
            if (hasSelection) moveSelectionBy(dx, dy);
            else wrapNudgeActive(dx, dy);
            syncPreviewAtlas();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void doUndo() {
        if (!undoStack.isEmpty()) {
            redoStack.push(cloneFaces());
            restoreFaces(undoStack.pop());
        }
    }

    private void doRedo() {
        if (!redoStack.isEmpty()) {
            undoStack.push(cloneFaces());
            restoreFaces(redoStack.pop());
        }
    }

    private void moveSelectionBy(int dx, int dy) {
        if (!hasSelection) return;
        int w = selX1 - selX0 + 1;
        int h = selY1 - selY0 + 1;
        int bg = currentArgb();
        for (int f = 0; f < 6; f++) {
            if (activeFace >= 0 && f != activeFace) continue;
            int[] src = facePixels[f].clone();
            for (int y = selY0; y <= selY1; y++) {
                for (int x = selX0; x <= selX1; x++) {
                    facePixels[f][y * CANVAS_SIZE + x] = bg;
                }
            }
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int nx = selX0 + x + dx;
                    int ny = selY0 + y + dy;
                    if (nx >= 0 && nx < CANVAS_SIZE && ny >= 0 && ny < CANVAS_SIZE) {
                        facePixels[f][ny * CANVAS_SIZE + nx] = src[(selY0 + y) * CANVAS_SIZE + (selX0 + x)];
                    }
                }
            }
        }
        selX0 = Math.max(0, Math.min(CANVAS_SIZE - 1, selX0 + dx));
        selY0 = Math.max(0, Math.min(CANVAS_SIZE - 1, selY0 + dy));
        selX1 = Math.max(0, Math.min(CANVAS_SIZE - 1, selX1 + dx));
        selY1 = Math.max(0, Math.min(CANVAS_SIZE - 1, selY1 + dy));
    }

    private void wrapNudgeActive(int dx, int dy) {
        for (int f = 0; f < 6; f++) {
            if (activeFace >= 0 && f != activeFace) continue;
            int[] src = facePixels[f].clone();
            for (int y = 0; y < CANVAS_SIZE; y++) {
                for (int x = 0; x < CANVAS_SIZE; x++) {
                    int sx = Math.floorMod(x - dx, CANVAS_SIZE);
                    int sy = Math.floorMod(y - dy, CANVAS_SIZE);
                    facePixels[f][y * CANVAS_SIZE + x] = src[sy * CANVAS_SIZE + sx];
                }
            }
        }
    }

    private void flipActive(boolean horizontal) {
        int x0 = hasSelection ? selX0 : 0;
        int y0 = hasSelection ? selY0 : 0;
        int x1 = hasSelection ? selX1 : CANVAS_SIZE - 1;
        int y1 = hasSelection ? selY1 : CANVAS_SIZE - 1;
        for (int f = 0; f < 6; f++) {
            if (activeFace >= 0 && f != activeFace) continue;
            int[] src = facePixels[f].clone();
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    int sx = horizontal ? (x1 - (x - x0)) : x;
                    int sy = horizontal ? y : (y1 - (y - y0));
                    facePixels[f][y * CANVAS_SIZE + x] = src[sy * CANVAS_SIZE + sx];
                }
            }
        }
    }

    private void rotate90Active() {
        for (int f = 0; f < 6; f++) {
            if (activeFace >= 0 && f != activeFace) continue;
            int[] src = facePixels[f].clone();
            for (int y = 0; y < CANVAS_SIZE; y++) {
                for (int x = 0; x < CANVAS_SIZE; x++) {
                    facePixels[f][x * CANVAS_SIZE + (CANVAS_SIZE - 1 - y)] = src[y * CANVAS_SIZE + x];
                }
            }
        }
    }

    private static List<int[]> computeShapePoints(Tool t, int x0, int y0, int x1, int y1) {
        List<int[]> pts = new ArrayList<>();
        if (t == Tool.LINE) {
            int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
            int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1;
            int err = dx + dy;
            int x = x0, y = y0;
            while (true) {
                pts.add(new int[]{x, y});
                if (x == x1 && y == y1) break;
                int e2 = 2 * err;
                if (e2 >= dy) { err += dy; x += sx; }
                if (e2 <= dx) { err += dx; y += sy; }
            }
        } else if (t == Tool.RECT) {
            int minX = Math.min(x0, x1), maxX = Math.max(x0, x1);
            int minY = Math.min(y0, y1), maxY = Math.max(y0, y1);
            for (int x = minX; x <= maxX; x++) {
                pts.add(new int[]{x, minY});
                if (maxY != minY) pts.add(new int[]{x, maxY});
            }
            for (int y = minY + 1; y < maxY; y++) {
                pts.add(new int[]{minX, y});
                if (maxX != minX) pts.add(new int[]{maxX, y});
            }
        }
        return pts;
    }

    private void saveAndApply() {
        long stamp = System.currentTimeMillis() & 0xFFFFFFL;
        Map<Integer, String> hashToId = new LinkedHashMap<>();
        List<String> faceIds = new ArrayList<>(6);
        List<String> uniqueIds = new ArrayList<>();
        List<List<Integer>> uniquePixels = new ArrayList<>();

        for (int f = 0; f < 6; f++) {
            int h = Arrays.hashCode(facePixels[f]);
            String id = hashToId.get(h);
            if (id == null) {
                id = "custom_" + Long.toHexString(stamp) + "_" + uniqueIds.size();
                hashToId.put(h, id);
                uniqueIds.add(id);
                List<Integer> list = new ArrayList<>(256);
                for (int px : facePixels[f]) list.add(px);
                uniquePixels.add(list);
                DynamicAtlasManager.putTexture(id, facePixels[f]);
            }
            faceIds.add(id);
        }

        PacketDistributor.sendToServer(new SaveTexturePayload(pos, faceIds, uniqueIds, uniquePixels, lit, shadowless));
    }

    private void writeToActiveFaces(int[] src) {
        if (activeFace < 0) {
            for (int f = 0; f < 6; f++) System.arraycopy(src, 0, facePixels[f], 0, 256);
        } else {
            System.arraycopy(src, 0, facePixels[activeFace], 0, 256);
        }
    }

    private void setPixelActive(int x, int y, int col) {
        if (x < 0 || x >= CANVAS_SIZE || y < 0 || y >= CANVAS_SIZE) return;
        for (int f = 0; f < 6; f++) {
            if (activeFace >= 0 && f != activeFace) continue;
            facePixels[f][y * CANVAS_SIZE + x] = col;
            if (mirrorX) facePixels[f][y * CANVAS_SIZE + (CANVAS_SIZE - 1 - x)] = col;
        }
    }

    private void applyBrushAt(int x, int y) {
        int col = currentArgb();
        if (tool == Tool.NOISE) {
            int delta = rng.nextInt(31) - 15;
            col = 0xFF000000 | (clamp255(red + delta) << 16) | (clamp255(green + delta) << 8) | clamp255(blue + delta);
        }
        setPixelActive(x, y, col);
    }

    private void applyShadeAt(int x, int y, boolean lighten) {
        for (int f = 0; f < 6; f++) {
            if (activeFace >= 0 && f != activeFace) continue;
            int argb = facePixels[f][y * CANVAS_SIZE + x];
            int r = (argb >> 16) & 0xFF;
            int g = (argb >> 8) & 0xFF;
            int b = argb & 0xFF;
            float factor = lighten ? 1.12f : 0.88f;
            int nr = clamp255(lighten ? Math.max(r + 8, Math.round(r * factor)) : Math.round(r * factor));
            int ng = clamp255(lighten ? Math.max(g + 8, Math.round(g * factor)) : Math.round(g * factor));
            int nb = clamp255(lighten ? Math.max(b + 8, Math.round(b * factor)) : Math.round(b * factor));
            facePixels[f][y * CANVAS_SIZE + x] = 0xFF000000 | (nr << 16) | (ng << 8) | nb;
        }
    }

    private void applyFloodFill(int x, int y, int target, int replacement) {
        if (activeFace < 0) {
            for (int f = 0; f < 6; f++) floodFill(facePixels[f], x, y, target, replacement);
        } else {
            floodFill(facePixels[activeFace], x, y, target, replacement);
        }
    }

    private static void floodFill(int[] arr, int x, int y, int target, int replacement) {
        if (target == replacement) return;
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{x, y});
        while (!stack.isEmpty()) {
            int[] p = stack.pop();
            int px = p[0], py = p[1];
            if (px < 0 || px >= CANVAS_SIZE || py < 0 || py >= CANVAS_SIZE) continue;
            if (arr[py * CANVAS_SIZE + px] != target) continue;
            arr[py * CANVAS_SIZE + px] = replacement;
            stack.push(new int[]{px + 1, py});
            stack.push(new int[]{px - 1, py});
            stack.push(new int[]{px, py + 1});
            stack.push(new int[]{px, py - 1});
        }
    }

    private void pickColor(int argb) {
        this.red = (argb >> 16) & 0xFF;
        this.green = (argb >> 8) & 0xFF;
        this.blue = argb & 0xFF;
    }

    private void updateSlider(int channel, double mouseX, int bx, int bw) {
        double frac = Math.max(0.0, Math.min(1.0, (mouseX - bx) / (double) bw));
        int val = (int) Math.round(frac * 255.0);
        if (channel == 0) red = val;
        else if (channel == 1) green = val;
        else if (channel == 2) blue = val;
    }
}
