package com.example.iphonemod.client;

import com.example.iphonemod.PhoneMod;
import com.example.iphonemod.client.camera.CameraManager;
import com.example.iphonemod.client.ui.PhoneScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class PhoneClient implements ClientModInitializer {
    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        // VERIFY: 1.21.9+ requires a KeyMapping.Category object; 1.21.11 uses Identifier (ex-ResourceLocation).
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(PhoneMod.MOD_ID, "main"));

        // VERIFY: older Fabric API names this KeyBindingHelper.registerKeyBinding
        openKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.iphonemod.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) {
                if (mc.screen == null && mc.player != null) {
                    mc.setScreen(new PhoneScreen());
                }
            }
        });

        // VERIFY: this must fire after the 3D world is drawn into the main target but BEFORE the GUI.
        // If this event differs in your Fabric API version, a mixin into GameRenderer is the fallback.
        WorldRenderEvents.END_MAIN.register(ctx -> CameraManager.get().onWorldRendered());
    }
}
