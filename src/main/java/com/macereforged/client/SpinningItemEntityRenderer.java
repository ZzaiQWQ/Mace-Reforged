package com.macereforged.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * 自定义渲染器 — 让投掷的重锤在空中旋转
 * 每次投掷随机选择 3 种旋转模式之一
 */
public class SpinningItemEntityRenderer<T extends ThrownItemEntity> extends EntityRenderer<T> {

    private final ItemRenderer itemRenderer;

    public SpinningItemEntityRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.itemRenderer = MinecraftClient.getInstance().getItemRenderer();
    }

    @Override
    public void render(T entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();

        // 放大物品
        matrices.scale(1.5f, 1.5f, 1.5f);

        float age = entity.age + tickDelta;

        // 用实体 UUID 的 hashCode 决定旋转模式（真随机）
        int mode = Math.floorMod(entity.getUuid().hashCode(), 3);

        switch (mode) {
            case 0 -> {
                // 模式 1：横向旋转 — 像回旋镖一样水平高速旋转
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(age * 36.0f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
            }
            case 1 -> {
                // 模式 2：竖向翻转 — 锤子头尾翻转，像真正投掷的锤子
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(age * 32.0f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(20.0f));
            }
            case 2 -> {
                // 模式 3：混合旋转 — 横向 + 竖向同时转，不规则翻滚
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(age * 28.0f));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(age * 12.0f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(15.0f));
            }
        }

        // 获取要渲染的物品
        ItemStack stack = ((FlyingItemEntity) entity).getStack();

        // 渲染物品
        this.itemRenderer.renderItem(
                stack,
                ModelTransformationMode.FIXED,
                light,
                OverlayTexture.DEFAULT_UV,
                matrices,
                vertexConsumers,
                entity.getWorld(),
                entity.getId()
        );

        matrices.pop();

        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(T entity) {
        return Identifier.ofVanilla("textures/item/mace.png");
    }
}
