package com.canvascraft.command;

import com.canvascraft.platform.CanvasPlatform;
import com.canvascraft.block.CanvasBlockEntity;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ShowcaseCommand {
    private static final String[] PRESETS = {
            "preset_heart", "preset_smiley", "preset_vent", "preset_tile",
            "preset_brick", "preset_caution", "preset_rune", "preset_window"
    };

    private ShowcaseCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("canvascraft")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("showcase")
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            ServerLevel level = src.getLevel();
                            BlockPos base = BlockPos.containing(src.getPosition());
                            buildShowcase(level, new BlockPos(base.getX(), -60, base.getZ() + 8));
                            src.sendSuccess(() -> Component.literal("CanvasCraft Pixel Art Showcase built!"), true);
                            return 1;
                        })));
    }

    public static void buildShowcase(ServerLevel level, BlockPos origin) {
        BlockState frame = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState canvas = CanvasPlatform.canvasBlock().defaultBlockState();

        // 4 columns x 2 rows of 2x2 canvas blocks inside a deepslate frame (13x7)
        int w = 13;
        int h = 7;
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                level.setBlockAndUpdate(origin.offset(x - w / 2, y, 0), frame);
            }
        }

        for (int i = 0; i < PRESETS.length; i++) {
            int col = i % 4;
            int row = 1 - (i / 4); // top row (i=0..3): normal shaded; bottom row (i=4..7): TrueAnti shadowless + lit
            int px = (col * 3 + 1) - w / 2;
            int py = row * 3 + 1;
            boolean shadowless = (i >= 4);
            boolean lit = (i >= 4);
            String tex = PRESETS[i];

            for (int dx = 0; dx < 2; dx++) {
                for (int dy = 0; dy < 2; dy++) {
                    BlockPos p = origin.offset(px + dx, py + dy, 0);
                    level.setBlockAndUpdate(p, canvas);
                    if (level.getBlockEntity(p) instanceof CanvasBlockEntity be) {
                        if (i == 0) {
                            // Multi-face showcase block: N/S=Heart, W/E=Caution, D=Tile, U=Vent
                            be.applySettings(new String[]{
                                    "preset_heart", "preset_heart", "preset_caution",
                                    "preset_caution", "preset_tile", "preset_vent"
                            }, lit, shadowless);
                        } else {
                            be.applySettings(tex, lit, shadowless);
                        }
                    }
                }
            }
        }
    }
}
