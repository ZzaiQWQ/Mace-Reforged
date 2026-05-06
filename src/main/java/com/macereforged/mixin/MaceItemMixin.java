package com.macereforged.mixin;

import com.macereforged.ModSounds;
import com.macereforged.entity.ThrownMaceEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class MaceItemMixin {

    /**
     * 右键开始蓄力（像弓一样长按）
     */
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void macereforged$onUseMace(World world, PlayerEntity user, Hand hand,
                                   CallbackInfoReturnable<TypedActionResult<ItemStack>> cir) {
        ItemStack stack = user.getStackInHand(hand);
        if (!stack.isOf(Items.MACE) || stack.isEmpty()) return;

        // 开始蓄力
        user.setCurrentHand(hand);
        cir.setReturnValue(TypedActionResult.consume(stack));
    }

    /**
     * 最大蓄力时间 = 60 tick（3 秒）
     */
    @Inject(method = "getMaxUseTime", at = @At("HEAD"), cancellable = true)
    private void macereforged$getMaxUseTime(ItemStack stack, LivingEntity user, CallbackInfoReturnable<Integer> cir) {
        if (stack.isOf(Items.MACE)) {
            cir.setReturnValue(72000); // 跟弓一样，不自动停止
        }
    }

    /**
     * 不使用默认动画
     */
    @Inject(method = "getUseAction", at = @At("HEAD"), cancellable = true)
    private void macereforged$getUseAction(ItemStack stack, CallbackInfoReturnable<UseAction> cir) {
        if (stack.isOf(Items.MACE)) {
            cir.setReturnValue(UseAction.NONE); // 自定义旋转动画，不用默认动画
        }
    }

    /**
     * 松手投掷 — 蓄力越久飞得越远伤害越高
     */
    @Inject(method = "onStoppedUsing", at = @At("HEAD"), cancellable = true)
    private void macereforged$onStoppedUsing(ItemStack stack, World world, LivingEntity user,
                                        int remainingUseTicks, CallbackInfo ci) {
        if (!stack.isOf(Items.MACE)) return;
        if (!(user instanceof PlayerEntity player)) return;

        int chargeTime = 72000 - remainingUseTicks;

        // 最少蓄力 5 tick（太短不投掷）
        if (chargeTime < 5) return;

        // 蓄力比例 0.0 ~ 1.0（2 秒满蓄力）
        float power = Math.min(chargeTime / 40.0f, 1.0f);

        // 复制物品
        ItemStack thrownStack = stack.copy();

        // 仅服务端执行投掷逻辑（客户端通过同步自动更新）
        if (!world.isClient()) {
            Hand activeHand = player.getActiveHand();
            boolean isCreative = player.getAbilities().creativeMode;

            // 移除手中物品
            if (!isCreative) {
                player.setStackInHand(activeHand, ItemStack.EMPTY);
            }

            ThrownMaceEntity thrownMace = new ThrownMaceEntity(world, player, thrownStack);

            // 速度：1.5 ~ 3.0，根据蓄力
            float speed = 1.5f + power * 1.5f;
            thrownMace.setVelocity(player, player.getPitch(), player.getYaw(), 0.0f, speed, 0.0f);
            thrownMace.setChargePower(power);
            thrownMace.setPreferredReturnHand(activeHand);

            if (!world.spawnEntity(thrownMace)) {
                if (!isCreative) {
                    player.setStackInHand(activeHand, thrownStack);
                }
                ci.cancel();
                return;
            }

            // 音效 — 蓄力越足声音越大
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.MACE_THROW, SoundCategory.PLAYERS,
                    1.0f, 0.8f + power * 0.4f);

            player.getItemCooldownManager().set(Items.MACE, 40);
        }

        // 取消原方法执行
        ci.cancel();
    }
}
