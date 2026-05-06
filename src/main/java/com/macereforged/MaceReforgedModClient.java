package com.macereforged;

import com.macereforged.client.SpinningItemEntityRenderer;
import com.macereforged.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class MaceReforgedModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // 旋转渲染器
        EntityRendererRegistry.register(ModEntities.THROWN_MACE, SpinningItemEntityRenderer::new);
    }
}
