package com.canvascraft.neoforge;

import com.canvascraft.client.BlockTextureSampler;
import com.canvascraft.client.PixelEditorScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.io.File;

public class VisualTestRunner {
    private enum Stage {
        INIT,
        CREATING_WORLD,
        WAIT_WORLD,
        RUN_SHOWCASE,
        SHOT_1_GALLERY,
        SHOT_2_EDITOR,
        DONE
    }

    private Stage stage = Stage.INIT;
    private int waitTicks = 0;

    @SubscribeEvent
    public void onScreenInit(ScreenEvent.Init.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getScreen() instanceof AccessibilityOnboardingScreen) {
            mc.options.onboardAccessibility = false;
            mc.options.save();
            mc.setScreen(new TitleScreen());
        } else if (stage == Stage.INIT && event.getScreen() instanceof TitleScreen) {
            mc.options.pauseOnLostFocus = false;
            mc.options.tutorialStep = TutorialSteps.NONE;
            mc.getTutorial().stop();
            mc.options.save();
            stage = Stage.CREATING_WORLD;
            waitTicks = 10;
        }
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (stage) {
            case CREATING_WORLD -> {
                stage = Stage.WAIT_WORLD;
                String worldName = "canvascraft_visual_test_" + System.currentTimeMillis();
                mc.createWorldOpenFlows().createFreshLevel(
                        worldName,
                        new net.minecraft.world.level.LevelSettings(
                                worldName,
                                net.minecraft.world.level.GameType.CREATIVE,
                                false,
                                net.minecraft.world.Difficulty.PEACEFUL,
                                true,
                                new net.minecraft.world.level.GameRules(),
                                net.minecraft.world.level.WorldDataConfiguration.DEFAULT
                        ),
                        new net.minecraft.world.level.levelgen.WorldOptions(12345L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT)
                                .value()
                                .createWorldDimensions(),
                        mc.screen
                );
            }
            case WAIT_WORLD -> {
                if (mc.player != null && mc.level != null && mc.screen == null) {
                    stage = Stage.RUN_SHOWCASE;
                    waitTicks = 20;
                }
            }
            case RUN_SHOWCASE -> {
                if (mc.player != null) {
                    mc.player.connection.sendCommand("tp @s 0 -57 0");
                    mc.player.connection.sendCommand("canvascraft showcase");
                    mc.player.connection.sendCommand("time set noon");
                    mc.options.hideGui = true;
                    stage = Stage.SHOT_1_GALLERY;
                    waitTicks = 30;
                }
            }
            case SHOT_1_GALLERY -> {
                if (mc.player != null) {
                    mc.player.setPos(0.5, -56.5, -2.5);
                    mc.player.setYRot(0.0f);
                    mc.player.setXRot(2.0f);
                    takeShot(mc, "canvascraft_01_gallery.png");
                    mc.options.hideGui = false;
                    BlockTextureSampler.sampleBlock(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
                    // Open PixelEditorScreen on the Heart preset block at (-5, -56, 8)
                    PixelEditorScreen.openFor(new BlockPos(-5, -56, 8));
                    stage = Stage.SHOT_2_EDITOR;
                    waitTicks = 15;
                }
            }
            case SHOT_2_EDITOR -> {
                takeShot(mc, "canvascraft_02_pixel_editor.png");
                stage = Stage.DONE;
                mc.stop();
            }
            default -> {}
        }
    }

    private static void takeShot(Minecraft mc, String fileName) {
        File dir = new File(mc.gameDirectory, "screenshots");
        if (!dir.exists()) dir.mkdirs();
        Screenshot.grab(mc.gameDirectory, fileName, mc.getMainRenderTarget(), msg -> {});
    }
}
