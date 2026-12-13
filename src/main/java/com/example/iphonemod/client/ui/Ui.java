package com.example.iphonemod.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/** Small drawing helpers (rounded rects, hit-testing). */
public final class Ui {
    private Ui() {}

    public static final int WHITE = 0xFFFFFFFF;
    public static final int BLACK = 0xFF000000;
    public static final int GRAY = 0xFF8E8E93;
    public static final int YELLOW = 0xFFFFD60A;

    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int inset = 0;
            if (i < r) inset = corner(r, i);
            else if (i >= h - r) inset = corner(r, h - 1 - i);
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
        }
    }

    private static int corner(int r, int i) {
        double d = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(Math.max(0, r * r - d * d)));
    }

    public static boolean in(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    public static int alpha(int argb, float a) {
        int al = Math.max(0, Math.min(255, (int) (a * 255)));
        return (al << 24) | (argb & 0xFFFFFF);
    }
}
