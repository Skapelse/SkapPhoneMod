package com.example.iphonemod.client.camera;

import com.example.iphonemod.PhoneMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.Screenshot;
import net.minecraft.resources.Identifier;
import net.minecraft.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Rear camera prototype.
 *
 * Reads back the main render target right after the world pass (before GUI/phone are drawn),
 * so the phone can never appear in its own feed. Throttled to ~12 fps.
 * Zoom >= 1x is a digital crop. TRUE 0.5x needs a second world pass (stage 2, not implemented).
 */
public final class CameraManager {
    public static final Identifier TEX_ID = Identifier.fromNamespaceAndPath(PhoneMod.MOD_ID, "camera_feed");
    private static final CameraManager INSTANCE = new CameraManager();
    private static final long INTERVAL_MS = 80; // ~12 fps

    public static CameraManager get() { return INSTANCE; }

    private boolean active;
    private boolean pending;
    private long lastCapture;
    private NativeImage frame;
    private boolean dirty;
    private DynamicTexture tex;
    private int texW, texH;

    public void setActive(boolean a) { this.active = a; }

    /** Called from the world-render event (render thread). */
    public void onWorldRendered() {
        if (!active || pending) return;
        long now = Util.getMillis();
        if (now - lastCapture < INTERVAL_MS) return;
        lastCapture = now;
        pending = true;
        Minecraft mc = Minecraft.getInstance();
        try {
            // VERIFY signature in 1.21.11: takeScreenshot(RenderTarget, Consumer<NativeImage>)
            Screenshot.takeScreenshot(mc.getMainRenderTarget(), img -> {
                if (frame != null) frame.close();
                frame = img;      // we own it now
                dirty = true;
                pending = false;
            });
        } catch (Throwable t) {
            pending = false;
            PhoneMod.LOGGER.error("Camera capture failed", t);
            active = false;
        }
    }

    /** Uploads the newest frame to the GPU texture. Call from the GUI render. Returns true if a frame exists. */
    public boolean updateTexture() {
        if (frame == null) return false;
        if (dirty) {
            Minecraft mc = Minecraft.getInstance();
            if (tex == null || texW != frame.getWidth() || texH != frame.getHeight()) {
                releaseTexture();
                texW = frame.getWidth();
                texH = frame.getHeight();
                tex = new DynamicTexture(() -> "iphonemod camera", texW, texH, false);
                mc.getTextureManager().register(TEX_ID, tex);
            }
            tex.getPixels().copyFrom(frame);
            tex.upload();
            dirty = false;
        }
        return true;
    }

    public int width() { return texW; }
    public int height() { return texH; }

    /** Source rectangle {x, y, w, h} in frame pixels for a viewfinder aspect and zoom (>=1). */
    public static int[] region(int tw, int th, float zoom, float aspect) {
        float cw, ch;
        if ((float) tw / th > aspect) { ch = th; cw = ch * aspect; } else { cw = tw; ch = cw / aspect; }
        cw /= Math.max(1f, zoom);
        ch /= Math.max(1f, zoom);
        int x = Math.round((tw - cw) / 2f), y = Math.round((th - ch) / 2f);
        return new int[]{x, y, Math.round(cw), Math.round(ch)};
    }

    /** Saves the current frame (cropped to the viewfinder) as a PNG. Returns the file or null. */
    public Path savePhoto(float zoom, float aspect) {
        if (frame == null) return null;
        try {
            Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("iphone_mod").resolve("photos");
            Files.createDirectories(dir);
            String name = "IMG_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".png";
            Path out = dir.resolve(name);
            int[] r = region(frame.getWidth(), frame.getHeight(), zoom, aspect);
            try (NativeImage crop = new NativeImage(r[2], r[3], false)) {
                frame.copyRect(crop, r[0], r[1], 0, 0, r[2], r[3], false, false);
                crop.writeToFile(out);
            }
            return out;
        } catch (Exception e) {
            PhoneMod.LOGGER.error("Saving photo failed", e);
            return null;
        }
    }

    public void releaseTexture() {
        if (tex != null) {
            Minecraft.getInstance().getTextureManager().release(TEX_ID);
            tex = null;
        }
    }

    public void shutdown() {
        active = false;
        if (frame != null) { frame.close(); frame = null; }
        releaseTexture();
    }
}
