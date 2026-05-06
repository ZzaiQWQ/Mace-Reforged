package com.macereforged.entity;

import com.macereforged.MaceReforgedMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static final EntityType<ThrownMaceEntity> THROWN_MACE = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MaceReforgedMod.MOD_ID, "thrown_mace"),
            EntityType.Builder.<ThrownMaceEntity>create(ThrownMaceEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5f, 0.5f)
                    .maxTrackingRange(64)
                    .trackingTickInterval(1)
                    .build()
    );

    public static void registerEntities() {
        MaceReforgedMod.LOGGER.info("Registering entities for " + MaceReforgedMod.MOD_ID);
    }
}
