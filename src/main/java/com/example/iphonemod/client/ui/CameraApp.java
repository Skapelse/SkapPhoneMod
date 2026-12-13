package com.example.iphonemod.client.ui;

import com.example.iphonemod.PhoneMod;
import com.example.iphonemod.client.camera.CameraManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;

import java.nio.file.Path;

/** Camera app UI. All coordinates are phone-local (screen is 270 x 560). */
public final class CameraApp {
    static final int VF_X = 8, VF_Y = 70, VF_W = 254, VF_H = 330;

    private float zoom = 1f;
    private boolean video = false;   // video mode UI only; recording not implemented yet
    private boolean front = false;   // front camera not implemented yet (stage 2)
    private long flashStart = -10_000;
    private String toast = "";
    private long toastAt;

    public void draw(GuiGraphics g, Font font) {
        CameraManager cam = CameraManager.get();
        cam.setActive(!front);

        // Top bar icons (visual only for now)
        circle(g, 28, 52, 12, 0xFF2C2C2E);
        circle(g, 62, 52, 12, 0x66FFD60A);
        circle(g, 135, 52, 12, 0xFF2C2C2E);

        // Viewfinder
        Ui.rrect(g, VF_X, VF_Y, VF_W, VF_H, 0, 0xFF111111);
        if (front) {
            g.drawCenteredString(font, "Front camera: not implemented yet", VF_X + VF_W / 2, VF_Y + VF_H / 2 - 4, Ui.GRAY);
        } else if (cam.updateTexture()) {
            int[] r = CameraManager.region(cam.width(), cam.height(), Math.max(1f, zoom), (float) VF_W / VF_H);
            // VERIFY: blit overload (pipeline, id, x, y, u, v, w, h, regionW, regionH, texW, texH)
            g.blit(RenderPipelines.GUI_TEXTURED, CameraManager.TEX_ID,
                    VF_X, VF_Y, (float) r[0], (float) r[1], VF_W, VF_H, r[2], r[3], cam.width(), cam.height());
        } else {
            g.drawCenteredString(font, "Waiting for camera...", VF_X + VF_W / 2, VF_Y + VF_H / 2 - 4, Ui.GRAY);
        }

        // Zoom pill
        Ui.rrect(g, 72, 366, 130, 24, 12, 0x99000000);
        zoomBtn(g, font, 0.5f, "0.5x", 92);
        zoomBtn(g, font, 1f, "1x", 137);
        zoomBtn(g, font, 2f, "2x", 182);
        if (zoom < 1f) g.drawCenteredString(font, "0.5x = wide pass (stage 2), showing 1x", VF_X + VF_W / 2, VF_Y + 6, 0xFFFFAA00);

        // Mode selector
        g.drawCenteredString(font, "PHOTO", 100, 415, video ? Ui.GRAY : Ui.YELLOW);
        g.drawCenteredString(font, "VIDEO", 170, 415, video ? Ui.YELLOW : Ui.GRAY);

        // Shutter
        circle(g, 135, 480, 32, 0xFFFFFFFF);
        circle(g, 135, 480, 27, 0xFF000000);
        circle(g, 135, 480, 25, video ? 0xFFFF3B30 : 0xFFFFFFFF);

        // Flip button
        circle(g, 225, 480, 20, 0xFF2C2C2E);
        g.drawCenteredString(font, "⟲", 225, 476, Ui.WHITE);

        // Toast
        if (!toast.isEmpty() && System.currentTimeMillis() - toastAt < 2000) {
            g.drawCenteredString(font, toast, 135, 440, Ui.WHITE);
        }

        // Flash effect
        long dt = System.currentTimeMillis() - flashStart;
        if (dt < 250) {
            g.fill(VF_X, VF_Y, VF_X + VF_W, VF_Y + VF_H, Ui.alpha(0xFFFFFF, 1f - dt / 250f));
        }
    }

    private void zoomBtn(GuiGraphics g, Font font, float z, String label, int cx) {
        boolean sel = Math.abs(zoom - z) < 0.01f;
        if (sel) circle(g, cx, 378, 11, 0x66FFFFFF);
        g.drawCenteredString(font, label, cx, 374, sel ? Ui.YELLOW : Ui.WHITE);
    }

    private static void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        Ui.rrect(g, cx - r, cy - r, r * 2, r * 2, r, color);
    }

    /** @return true if the click was consumed */
    public boolean click(double lx, double ly) {
        if (Ui.in(lx, ly, 72, 366, 130, 24)) {
            if (lx < 114) zoom = 0.5f; else if (lx < 160) zoom = 1f; else zoom = 2f;
            return true;
        }
        if (Ui.in(lx, ly, 70, 405, 60, 20)) { video = false; return true; }
        if (Ui.in(lx, ly, 140, 405, 60, 20)) { video = true; say("Video recording: not implemented yet"); return true; }
        if (Math.hypot(lx - 135, ly - 480) < 32) { shutter(); return true; }
        if (Math.hypot(lx - 225, ly - 480) < 22) { front = !front; return true; }
        return false;
    }

    private void shutter() {
        if (video) { say("Video recording: not implemented yet"); return; }
        if (front) { say("Front camera not implemented yet"); return; }
        Path p = CameraManager.get().savePhoto(Math.max(1f, zoom), (float) VF_W / VF_H);
        if (p != null) {
            flashStart = System.currentTimeMillis();
            say("Saved " + p.getFileName());
        } else {
            say("No frame yet");
        }
    }

    private void say(String s) { toast = s; toastAt = System.currentTimeMillis(); PhoneMod.LOGGER.info(s); }

    public void onLeave() { CameraManager.get().setActive(false); }
}
