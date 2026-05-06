package com.macereforged;

import com.macereforged.entity.ModEntities;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MaceReforgedMod implements ModInitializer {
    public static final String MOD_ID = "macereforged";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Mace Reforged loaded!");
        ModEntities.registerEntities();
        ModSounds.registerSounds();
    }
}
