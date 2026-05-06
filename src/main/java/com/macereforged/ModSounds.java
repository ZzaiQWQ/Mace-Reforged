package com.macereforged;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {
    public static final SoundEvent MACE_THROW = registerSound("mace_throw");
    public static final SoundEvent MACE_RETURN = registerSound("mace_return");
    public static final SoundEvent MACE_HIT = registerSound("mace_hit");

    private static SoundEvent registerSound(String name) {
        Identifier id = Identifier.of(MaceReforgedMod.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void registerSounds() {
        MaceReforgedMod.LOGGER.info("Registering sounds for " + MaceReforgedMod.MOD_ID);
    }
}
