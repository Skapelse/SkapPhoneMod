package com.example.iphonemod;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PhoneMod implements ModInitializer {
    public static final String MOD_ID = "iphonemod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // Common (server-safe) init. Networking comes in a later stage.
        LOGGER.info("iPhone Mod loaded");
    }
}
