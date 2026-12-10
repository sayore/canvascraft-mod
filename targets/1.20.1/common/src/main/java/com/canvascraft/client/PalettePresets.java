package com.canvascraft.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PalettePresets {
    private static final String[] NAMES = {
            "Classic", "Pastel", "Cyber", "Wood & Stone", "Retro 8-Bit", "Neon", "Sampled"
    };

    private static final int[][] PRESETS = {
            // 0: Classic
            {
                    0xFFFFFFFF, 0xFFD87F33, 0xFFB24CD8, 0xFF6699D8,
                    0xFFE5E533, 0xFF7FCC19, 0xFFF27FA5, 0xFF4C4C4C,
                    0xFF999999, 0xFF4C7F99, 0xFF7F3FB2, 0xFF334CB2,
                    0xFF664C33, 0xFF667F33, 0xFF993333, 0xFF191919
            },
            // 1: Pastel
            {
                    0xFFFFF5F7, 0xFFFFD6E0, 0xFFFFE5B4, 0xFFFFFACD,
                    0xFFD4F5DD, 0xFFC7EEFF, 0xFFD9D2FF, 0xFFF3D1FF,
                    0xFFE2B8C9, 0xFFE8C39E, 0xFFA3D9B1, 0xFF95C8E8,
                    0xFFB4A7D6, 0xFFC9A0DC, 0xFF9E9E9E, 0xFF5C5470
            },
            // 2: Cyber
            {
                    0xFF050814, 0xFF0F172A, 0xFF1E293B, 0xFF334155,
                    0xFF00F5D4, 0xFF00BBF9, 0xFF3A86FF, 0xFF8338EC,
                    0xFFFF006E, 0xFFFB5607, 0xFFFFBE0B, 0xFF72EFDD,
                    0xFF4CC9F0, 0xFFF72585, 0xFFB5179E, 0xFFE2E8F0
            },
            // 3: Wood & Stone
            {
                    0xFFF5EFE6, 0xFFD6C7B2, 0xFFB89B72, 0xFF9C7A54,
                    0xFF7D5A3C, 0xFF5C4028, 0xFF3D2817, 0xFF26190E,
                    0xFFCBD5E1, 0xFF94A3B8, 0xFF64748B, 0xFF475569,
                    0xFF334155, 0xFF1E293B, 0xFF84A98C, 0xFF52796F
            },
            // 4: Retro 8-Bit (PICO-8 inspired)
            {
                    0xFF000000, 0xFF1D2B53, 0xFF7E2553, 0xFF008751,
                    0xFFAB5236, 0xFF5F574F, 0xFFC2C3C7, 0xFFFFF1E8,
                    0xFFFF004D, 0xFFFFA300, 0xFFFFEC27, 0xFF00E436,
                    0xFF29ADFF, 0xFF83769C, 0xFFFF77A8, 0xFFFFCCAA
            },
            // 5: Neon
            {
                    0xFF0A0A0F, 0xFF1A1A2E, 0xFFFF1E56, 0xFFFFAC41,
                    0xFFFAFF00, 0xFF08FF08, 0xFF00FFD1, 0xFF00A8FF,
                    0xFF6C5CE7, 0xFFD63031, 0xFFE84393, 0xFF00CEC9,
                    0xFF55EFC4, 0xFFFDCB6E, 0xFFA29BFE, 0xFFFFFFFF
            },
            // 6: Sampled (dynamic slot)
            {
                    0xFFC29D62, 0xFFB49056, 0xFFA27F48, 0xFF8F6E3C,
                    0xFF7C5E31, 0xFF6B4F27, 0xFFD4B278, 0xFF5A411E,
                    0xFF94A3B8, 0xFF64748B, 0xFF475569, 0xFF334155,
                    0xFFE2E8F0, 0xFF1E293B, 0xFF0F172A, 0xFFFFFFFF
            }
    };

    private PalettePresets() {}

    public static int count() {
        return NAMES.length;
    }

    public static int sampledIndex() {
        return NAMES.length - 1;
    }

    public static String name(int idx) {
        return NAMES[Math.floorMod(idx, NAMES.length)];
    }

    public static int[] colors(int idx) {
        return PRESETS[Math.floorMod(idx, PRESETS.length)];
    }

    public static void setSampled(int[] colors16) {
        if (colors16 == null || colors16.length < 16) return;
        System.arraycopy(colors16, 0, PRESETS[sampledIndex()], 0, 16);
    }

    public static int[] extractPalette(int[] argb256) {
        Map<Integer, int[]> buckets = new HashMap<>(); // bucketKey -> {count, bestArgb}
        for (int argb : argb256) {
            int a = (argb >>> 24) & 0xFF;
            if (a < 16) continue;
            int r = (argb >>> 16) & 0xFF;
            int g = (argb >>> 8) & 0xFF;
            int b = argb & 0xFF;
            int key = ((r >> 3) << 10) | ((g >> 3) << 5) | (b >> 3);
            int[] entry = buckets.get(key);
            if (entry == null) {
                buckets.put(key, new int[]{1, 0xFF000000 | (r << 16) | (g << 8) | b});
            } else {
                entry[0]++;
            }
        }

        List<int[]> sorted = new ArrayList<>(buckets.values());
        sorted.sort((x, y) -> Integer.compare(y[0], x[0]));

        int[] out = new int[16];
        for (int i = 0; i < 16; i++) {
            out[i] = i < sorted.size() ? sorted.get(i)[1] : (i == 0 ? 0xFFFFFFFF : out[i - 1]);
        }
        return out;
    }
}
