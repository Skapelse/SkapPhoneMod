package com.example.iphonemod.client.ui;

import com.example.iphonemod.client.camera.CameraManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Tilted, held-phone overlay. The world stays visible behind it.
 * The phone is drawn in phone-local coordinates (270x560) under a 2D rotate+scale transform;
 * mouse input is mapped back with the inverse transform.
 *
 * NOTE: GuiGraphics only supports 2D transforms, so the tilt is a rotation, not a true perspective skew.
 */
public class PhoneScreen extends Screen {
    private static final int W = 270, H = 560, BEZEL = 8;
    private static final double ANGLE = 0.08; // radians, clockwise tilt

    private enum Page { LOCK, HOME, CAMERA, APP }

    private record App(String name, int color, String letter, boolean ready) {}

    private static final App[] APPS = {
            new App("FaceTime", 0xFF34C759, "F", false), new App("Calendar", 0xFFFFFFFF, "C", false),
            new App("Photos", 0xFFFF9F0A, "P", false),   new App("Camera", 0xFF8E8E93, "Ca", true),
            new App("Messages", 0xFF30D158, "M", false), new App("Phone", 0xFF34C759, "T", false),
            new App("Clock", 0xFF1C1C1E, "Cl", false),   new App("Compass", 0xFF1C1C1E, "Co", false),
            new App("Settings", 0xFF8E8E93, "S", false), new App("App Store", 0xFF0A84FF, "A", false),
            new App("Contacts", 0xFFAEAEB2, "Ct", false), new App("Share", 0xFF0A84FF, "Sh", false),
    };
    private static final int[] DOCK = {5, 4, 3, 8}; // indices into APPS

    private Page page = Page.LOCK;
    private App openApp;
    private final CameraApp camera = new CameraApp();

    private double ox, oy, scale;

    public PhoneScreen() { super(Component.literal("Phone")); }

    @Override public boolean isPauseScreen() { return false; }

    // Keep the world visible: no blur/dim background.
    @Override public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    private void layout() {
        scale = Math.min(this.height * 0.92 / H, 1.6);
        ox = this.width - W * scale - this.width * 0.04 - 40;
        oy = this.height * 0.04 + 10;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        layout();
        Font font = this.font;
        g.pose().pushMatrix();
        g.pose().translate((float) ox, (float) oy);
        g.pose().rotate((float) ANGLE);
        g.pose().scale((float) scale, (float) scale);

        // Body + screen
        Ui.rrect(g, -2, -2, W + 4, H + 4, 40, 0xFF3A3A3C);          // titanium-ish edge
        Ui.rrect(g, 0, 0, W, H, 38, 0xFF000000);                      // frame
        Ui.rrect(g, BEZEL, BEZEL, W - 2 * BEZEL, H - 2 * BEZEL, 30, 0xFF000000);

        switch (page) {
            case LOCK -> drawLock(g, font);
            case HOME -> drawHome(g, font);
            case CAMERA -> { camera.draw(g, font); }
            case APP -> drawPlaceholder(g, font);
        }

        // Status bar (over every page) + dynamic island + home indicator
        drawStatusBar(g, font);
        Ui.rrect(g, 95, 14, 80, 22, 11, 0xFF000000);
        Ui.rrect(g, 85, 536, 100, 5, 2, page == Page.CAMERA || page == Page.APP || page == Page.HOME ? 0xCCFFFFFF : 0x88FFFFFF);

        g.pose().popMatrix();
    }

    private void drawStatusBar(GuiGraphics g, Font font) {
        String t = LocalTime.now().format(DateTimeFormatter.ofPattern("H:mm"));
        g.drawString(font, t, 28, 22, Ui.WHITE, false);
        // signal bars
        for (int i = 0; i < 4; i++) g.fill(190 + i * 4, 30 - i * 2, 192 + i * 4, 32, Ui.WHITE);
        g.drawString(font, "Wi", 210, 22, Ui.WHITE, false);
        Ui.rrect(g, 228, 22, 22, 10, 3, 0xFFFFFFFF);
        Ui.rrect(g, 230, 24, 18, 6, 2, 0xFF000000);
        Ui.rrect(g, 230, 24, 14, 6, 2, 0xFFFFFFFF);
    }

    private void drawWallpaper(GuiGraphics g) {
        int top = 0xFF1B2A49, bot = 0xFF6A3D7C;
        g.fillGradient(BEZEL, BEZEL, W - BEZEL, H - BEZEL, top, bot);
    }

    private void drawLock(GuiGraphics g, Font font) {
        drawWallpaper(g);
        LocalTime now = LocalTime.now();
        g.drawCenteredString(font, now.format(DateTimeFormatter.ofPattern("EEEE")).length() > 0 ? "Sunday" : "", W / 2, 70, Ui.alpha(Ui.WHITE, 0.8f));
        g.pose().pushMatrix();
        g.pose().translate(W / 2f, 90f);
        g.pose().scale(4f, 4f);
        g.drawCenteredString(font, now.format(DateTimeFormatter.ofPattern("H:mm")), 0, 0, Ui.WHITE);
        g.pose().popMatrix();
        g.drawCenteredString(font, "Click anywhere to unlock", W / 2, 470, Ui.alpha(Ui.WHITE, 0.7f));
    }

    private void drawHome(GuiGraphics g, Font font) {
        drawWallpaper(g);
        for (int i = 0; i < APPS.length; i++) {
            int col = i % 4, row = i / 4;
            drawIcon(g, font, APPS[i], 20 + col * 60, 70 + row * 82);
        }
        // page dots
        g.fill(124, 440, 128, 444, Ui.WHITE);
        g.fill(134, 440, 138, 444, Ui.alpha(Ui.WHITE, 0.4f));
        // dock
        Ui.rrect(g, 16, 460, W - 32, 66, 24, 0x55FFFFFF);
        for (int i = 0; i < DOCK.length; i++) {
            drawIcon(g, font, APPS[DOCK[i]], 22 + i * 60, 466, false);
        }
    }

    private void drawIcon(GuiGraphics g, Font font, App a, int x, int y) { drawIcon(g, font, a, x, y, true); }

    private void drawIcon(GuiGraphics g, Font font, App a, int x, int y, boolean label) {
        Ui.rrect(g, x, y, 48, 48, 12, a.color());
        int tc = a.color() == 0xFFFFFFFF ? 0xFF000000 : Ui.WHITE;
        g.drawCenteredString(font, a.letter(), x + 24, y + 20, tc);
        if (label) g.drawCenteredString(font, a.name(), x + 24, y + 54, Ui.WHITE);
    }

    private void drawPlaceholder(GuiGraphics g, Font font) {
        g.fill(BEZEL, BEZEL, W - BEZEL, H - BEZEL, 0xFF1C1C1E);
        g.drawCenteredString(font, openApp == null ? "" : openApp.name(), W / 2, 200, Ui.WHITE);
        g.drawCenteredString(font, "Not implemented yet", W / 2, 220, Ui.GRAY);
    }

    // ---- input -------------------------------------------------------------

    private double[] toLocal(double mx, double my) {
        double dx = mx - ox, dy = my - oy;
        double c = Math.cos(ANGLE), s = Math.sin(ANGLE);
        return new double[]{(dx * c + dy * s) / scale, (-dx * s + dy * c) / scale};
    }

    // VERIFY: 1.21.9+ passes event objects (MouseButtonEvent, KeyEvent) instead of raw doubles/ints.
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        layout();
        double[] l = toLocal(event.x(), event.y());
        double lx = l[0], ly = l[1];
        if (!Ui.in(lx, ly, 0, 0, W, H)) {
            return super.mouseClicked(event, doubleClick);
        }
        // Home indicator = go home from anywhere
        if (Ui.in(lx, ly, 60, 524, 150, 30)) {
            goHome();
            return true;
        }
        switch (page) {
            case LOCK -> page = Page.HOME;
            case HOME -> clickHome(lx, ly);
            case CAMERA -> camera.click(lx, ly);
            case APP -> {}
        }
        return true;
    }

    private void clickHome(double lx, double ly) {
        for (int i = 0; i < APPS.length; i++) {
            int col = i % 4, row = i / 4;
            if (Ui.in(lx, ly, 20 + col * 60, 70 + row * 82, 48, 48)) { open(APPS[i]); return; }
        }
        for (int i = 0; i < DOCK.length; i++) {
            if (Ui.in(lx, ly, 22 + i * 60, 466, 48, 48)) { open(APPS[DOCK[i]]); return; }
        }
    }

    private void open(App a) {
        openApp = a;
        page = a.name().equals("Camera") ? Page.CAMERA : Page.APP;
    }

    private void goHome() {
        if (page == Page.CAMERA) camera.onLeave();
        page = page == Page.LOCK ? Page.LOCK : Page.HOME;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_P) { onClose(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        camera.onLeave();
        CameraManager.get().shutdown();
        super.removed();
    }
}
