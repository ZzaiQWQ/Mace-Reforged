package com.macereforged.mixin.client;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 客户端 Mixin — 蓄力时让重锤在手上旋转
 * 像雷神抓着锤柄尾巴，锤头在前面画圈甩
 */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    /**
     * 注入到 renderItem 调用之前（此时手的位置已确定），
     * 添加旋转让锤子在手上转圈
     */
    @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void macereforged$spinMaceInHand(
            AbstractClientPlayerEntity player,
            float tickDelta,
            float pitch,
            Hand hand,
            float swingProgress,
            ItemStack item,
            float equipProgress,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci) {

        if (!item.isOf(Items.MACE))
            return;
        if (!player.isUsingItem())
            return;
        if (player.getActiveHand() != hand)
            return;

        int chargeTime = player.getItemUseTime();
        if (chargeTime <= 0)
            return;

        float age = chargeTime + tickDelta;

        // 旋转速度越来越快
        float spinSpeed = 6.0f + chargeTime * 2.5f;
        spinSpeed = Math.min(spinSpeed, 600.0f);
        float angle = age * spinSpeed;

        // 直角三角形效果：最小角（手柄底部）固定，斜边（锤子）绕直角边（Y轴）旋转
        // 1. 把结果放回正确位置
        matrices.translate(0.0, -0.4, 0.0);
        // 2. 倾斜 25 度（斜边角度，不是水平）
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-25.0f));
        // 3. 绕 Y 轴旋转（锤头画圆锥）
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(angle));
        // 4. 手柄底部移到旋转中心（原点）
        matrices.translate(0.0, 0.4, 0.0);
    }
}
