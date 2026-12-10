package com.canvascraft.data;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CanvasPresets {
    private CanvasPresets() {}

    public static Map<String, int[]> createBuiltInPresets() {
        Map<String, int[]> map = new LinkedHashMap<>();
        map.put("default_canvas", makeDefaultCanvas());
        map.put("preset_heart", makeHeart());
        map.put("preset_smiley", makeSmiley());
        map.put("preset_vent", makeVent());
        map.put("preset_tile", makeTile());
        map.put("preset_brick", makeBrick());
        map.put("preset_caution", makeCaution());
        map.put("preset_rune", makeRune());
        map.put("preset_window", makeWindow());
        return map;
    }

    public static int[] makeDefaultCanvas() {
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean border = x == 0 || x == 15 || y == 0 || y == 15;
                boolean checker = ((x + y) & 1) == 0;
                p[y * 16 + x] = border ? 0xFFD0D8E4 : (checker ? 0xFFF5F7FA : 0xFFE9EEF5);
            }
        }
        return p;
    }

    public static int[] makeHeart() {
        String[] rows = {
                "................",
                "................",
                "..RRRR....RRRR..",
                ".RRRRRR..RRRRRR.",
                ".RRWWWRRRRRRRRR.",
                ".RRWWRRRRRRRRRR.",
                ".RRRRRRRRRRRRRR.",
                "..RRRRRRRRRRRR..",
                "...RRRRRRRRRR...",
                "....RRRRRRRR....",
                ".....RRRRRR.....",
                "......RRRR......",
                ".......RR.......",
                "................",
                "................",
                "................"
        };
        return fromAscii(rows, 0xFF1A1522, Map.of('R', 0xFFFF2A55, 'W', 0xFFFFB8C8));
    }

    public static int[] makeSmiley() {
        String[] rows = {
                "................",
                "....YYYYYYYY....",
                "..YYYYYYYYYYYY..",
                ".YYYYYYYYYYYYYY.",
                ".YYYYYYYYYYYYYY.",
                "YYYYYKKYYKKYYYYY",
                "YYYYYKKYYKKYYYYY",
                "YYYYYYYYYYYYYYYY",
                "YYYYYYYYYYYYYYYY",
                "YYYKKYYYYYYKKYYY",
                "YYYYKKYYYYKKYYYY",
                ".YYYYKKKKKKYYYY.",
                ".YYYYYYYYYYYYYY.",
                "..YYYYYYYYYYYY..",
                "....YYYYYYYY....",
                "................"
        };
        return fromAscii(rows, 0xFF1F2430, Map.of('Y', 0xFFFFD426, 'K', 0xFF1A1A1A));
    }

    public static int[] makeVent() {
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean frame = x == 0 || x == 15 || y == 0 || y == 15;
                boolean slat = (y >= 2 && y <= 13) && (y % 2 == 0) && x >= 2 && x <= 13;
                p[y * 16 + x] = frame ? 0xFF4A5568 : (slat ? 0xFF1A202C : 0xFF718096);
            }
        }
        return p;
    }

    public static int[] makeTile() {
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean grout = x == 0 || y == 0 || x == 8 || y == 8;
                boolean alt = ((x / 8) + (y / 8)) % 2 == 0;
                p[y * 16 + x] = grout ? 0xFF334155 : (alt ? 0xFF38BDF8 : 0xFFE0F2FE);
            }
        }
        return p;
    }

    public static int[] makeBrick() {
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean mortarY = y % 4 == 0;
                int offset = ((y / 4) % 2 == 0) ? 0 : 4;
                boolean mortarX = (x + offset) % 8 == 0;
                p[y * 16 + x] = (mortarY || mortarX) ? 0xFFCBD5E1 : ((x + y) % 5 == 0 ? 0xFFB91C1C : 0xFFDC2626);
            }
        }
        return p;
    }

    public static int[] makeCaution() {
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean stripe = ((x + y) / 4) % 2 == 0;
                p[y * 16 + x] = stripe ? 0xFFFACC15 : 0xFF18181B;
            }
        }
        return p;
    }

    public static int[] makeRune() {
        String[] rows = {
                "................",
                ".CCCCCCCCCCCCCC.",
                ".C............C.",
                ".C....CCCC....C.",
                ".C...C....C...C.",
                ".C..C..CC..C..C.",
                ".C..C.CCCC.C..C.",
                ".C....CCCC....C.",
                ".C....CCCC....C.",
                ".C..C.CCCC.C..C.",
                ".C..C..CC..C..C.",
                ".C...C....C...C.",
                ".C....CCCC....C.",
                ".C............C.",
                ".CCCCCCCCCCCCCC.",
                "................"
        };
        return fromAscii(rows, 0xFF0F0A1E, Map.of('C', 0xFF22D3EE));
    }

    public static int[] makeWindow() {
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean frame = x == 0 || x == 15 || y == 0 || y == 15 || x == 7 || x == 8 || y == 7 || y == 8;
                boolean glint = (x + y == 5) || (x + y == 18);
                p[y * 16 + x] = frame ? 0xFF3F2E21 : (glint ? 0xFFE0F7FA : 0xFF38BDF8);
            }
        }
        return p;
    }

    private static int[] fromAscii(String[] rows, int bg, Map<Character, Integer> palette) {
        int[] p = new int[256];
        for (int y = 0; y < 16; y++) {
            String r = rows[y];
            for (int x = 0; x < 16; x++) {
                char c = r.charAt(x);
                p[y * 16 + x] = palette.getOrDefault(c, bg);
            }
        }
        return p;
    }
}
