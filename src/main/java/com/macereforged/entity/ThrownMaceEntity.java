package com.macereforged.entity;

import com.macereforged.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class ThrownMaceEntity extends ThrownItemEntity {

    // 飞行阶段
    private static final int MIN_OUTGOING_TICKS = 10; // 最短飞行 (蓄力最小)
    private static final int MAX_OUTGOING_TICKS = 30; // 最长飞行 (满蓄力)
    private static final float RETURN_SPEED = 1.5f; // 回旋速度
    private static final float PICKUP_DISTANCE = 1.5f; // 回收距离
    private static final float DAMAGE = 15.0f; // 命中伤害
    private static final int MAX_LIFETIME = 200; // 最大存活时间（防止卡住）
    private static final int RETURN_SOUND_LEAD_TICKS = 20; // 提前约 1 秒播回旋音

    private boolean returning = false; // 是否进入回旋阶段
    private ItemStack maceStack = ItemStack.EMPTY; // 存储原始 Mace 物品栈
    private int flightTicks = 0; // 飞行计时
    private float chargePower = 1.0f; // 蓄力功率 0.0~1.0
    private Hand preferredReturnHand = Hand.MAIN_HAND; // 优先回到投掷时所用的手
    private boolean returnSoundPlayed = false; // 回旋提示音是否已播放
    private boolean returnSoundDecided = false; // 是否已判断这次回旋要不要播提示音
    private boolean returnSoundEligible = false; // 这次回旋是否有足够时间播完整提示音

    public ThrownMaceEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public ThrownMaceEntity(World world, LivingEntity owner, ItemStack stack) {
        super(ModEntities.THROWN_MACE, owner, world);
        this.maceStack = stack.copy();
        this.setItem(this.maceStack.isEmpty() ? new ItemStack(Items.MACE) : this.maceStack.copy());
    }

    @Override
    protected Item getDefaultItem() {
        return Items.MACE;
    }

    /**
     * 设置蓄力功率（影响伤害）
     */
    public void setChargePower(float power) {
        this.chargePower = Math.min(Math.max(power, 0.0f), 1.0f);
    }

    public void setPreferredReturnHand(Hand hand) {
        this.preferredReturnHand = hand == Hand.OFF_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
    }

    @Override
    public void tick() {
        super.tick();
        flightTicks++;

        // 超时保护：超过最大存活时间就回收
        if (flightTicks > MAX_LIFETIME) {
            returnMaceToOwner();
            this.discard();
            return;
        }

        // 飞出阶段到时间后 → 自动进入回旋（距离根据蓄力时间）
        int outgoingTicks = MIN_OUTGOING_TICKS + (int) ((MAX_OUTGOING_TICKS - MIN_OUTGOING_TICKS) * chargePower);
        if (!returning && flightTicks >= outgoingTicks) {
            returning = true;
        }

        // 回旋阶段：朝玩家飞回
        if (returning) {
            if (getOwner() instanceof PlayerEntity owner && owner.isAlive()) {
                Vec3d toOwner = owner.getEyePos().subtract(this.getPos());
                double distance = toOwner.length();

                // 到达回收距离 → 回收
                if (distance < PICKUP_DISTANCE) {
                    returnMaceToOwner();
                    this.discard();
                    return;
                }

                evaluateReturnSound(distance);
                playReturnApproachSound(distance);

                // 调整速度朝向玩家
                Vec3d direction = toOwner.normalize().multiply(RETURN_SPEED);
                this.setVelocity(direction);
                this.velocityModified = true;

            } else {
                // 主人不在了，直接掉落物品
                if (!this.getWorld().isClient()) {
                    ItemStack droppedStack = maceStack.isEmpty() ? new ItemStack(Items.MACE) : maceStack.copy();
                    this.dropStack(droppedStack);
                }
                this.discard();
                return;
            }
        }

        // 粒子特效 — 客户端
        if (this.getWorld().isClient()) {
            spawnFlightParticles();
        }
    }

    /**
     * 飞行时的电弧粒子效果
     */
    private void spawnFlightParticles() {
        World world = this.getWorld();
        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();

        // 主粒子 — 末地烛粒子（蓝紫色光点）
        for (int i = 0; i < 3; i++) {
            double offsetX = (world.getRandom().nextDouble() - 0.5) * 0.5;
            double offsetY = (world.getRandom().nextDouble() - 0.5) * 0.5;
            double offsetZ = (world.getRandom().nextDouble() - 0.5) * 0.5;
            world.addParticle(ParticleTypes.END_ROD,
                    x + offsetX, y + offsetY, z + offsetZ,
                    0, 0, 0);
        }

        // 电弧粒子 — 灵魂火焰
        if (flightTicks % 2 == 0) {
            world.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    x, y, z,
                    (world.getRandom().nextDouble() - 0.5) * 0.1,
                    (world.getRandom().nextDouble() - 0.5) * 0.1,
                    (world.getRandom().nextDouble() - 0.5) * 0.1);
        }

        // 回旋阶段增加更多粒子
        if (returning && flightTicks % 3 == 0) {
            world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    x + (world.getRandom().nextDouble() - 0.5) * 0.8,
                    y + (world.getRandom().nextDouble() - 0.5) * 0.8,
                    z + (world.getRandom().nextDouble() - 0.5) * 0.8,
                    0, 0, 0);
        }
    }

    /**
     * 命中实体 — 造成伤害 + 召唤闪电
     * 回旋阶段命中投掷者时直接回收，不造成伤害
     */
    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        // 如果命中的是投掷者自己 → 直接回收，不造成伤害
        if (entityHitResult.getEntity() == this.getOwner()) {
            returnMaceToOwner();
            this.discard();
            return;
        }

        // 不调用 super.onEntityHit — 完全自定义伤害逻辑

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            // 伤害根据蓄力功率：7.5 ~ 15
            float actualDamage = DAMAGE * (0.5f + chargePower * 0.5f);
            entityHitResult.getEntity().damage(
                    this.getDamageSources().thrown(this, this.getOwner()),
                    actualDamage);

            // 在目标位置召唤闪电
            LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(serverWorld);
            if (lightning != null) {
                lightning.refreshPositionAfterTeleport(
                        entityHitResult.getEntity().getX(),
                        entityHitResult.getEntity().getY(),
                        entityHitResult.getEntity().getZ());
                serverWorld.spawnEntity(lightning);
            }

            // 播放雷鸣音效
            serverWorld.playSound(null,
                    entityHitResult.getEntity().getX(),
                    entityHitResult.getEntity().getY(),
                    entityHitResult.getEntity().getZ(),
                    ModSounds.MACE_HIT,
                    SoundCategory.PLAYERS,
                    1.0f, 1.0f);
        }

        // 命中后进入回旋
        this.returning = true;
    }

    /**
     * 命中方块 — 进入回旋阶段
     */
    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        // 不调用 super，避免被移除
        // 播放撞击音效
        if (!this.getWorld().isClient()) {
            this.getWorld().playSound(null,
                    blockHitResult.getPos().x,
                    blockHitResult.getPos().y,
                    blockHitResult.getPos().z,
                    SoundEvents.BLOCK_ANVIL_LAND,
                    SoundCategory.PLAYERS,
                    0.5f, 1.2f);
        }

        // 产生撞击粒子
        if (this.getWorld().isClient()) {
            for (int i = 0; i < 8; i++) {
                this.getWorld().addParticle(ParticleTypes.ELECTRIC_SPARK,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.5,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.5,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.5,
                        (this.random.nextDouble() - 0.5) * 0.3,
                        this.random.nextDouble() * 0.2,
                        (this.random.nextDouble() - 0.5) * 0.3);
            }
        }

        // 进入回旋
        this.returning = true;
    }

    /**
     * 将 Mace 还给玩家（仅服务端执行，防止重复）
     */
    private boolean returned = false;

    private void returnMaceToOwner() {
        if (this.getWorld().isClient())
            return;
        if (returned)
            return; // 防止重复归还
        returned = true;

        if (this.getOwner() instanceof PlayerEntity player) {
            // 创造模式不需要归还（手中还有）
            if (player.getAbilities().creativeMode) {
                // 只播放音效
                this.getWorld().playSound(null,
                        player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_TRIDENT_RETURN,
                        SoundCategory.PLAYERS,
                        2.0f, 1.0f);
                return;
            }

            ItemStack toReturn = maceStack.isEmpty() ? new ItemStack(Items.MACE) : maceStack.copy();
            Hand fallbackHand = preferredReturnHand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;

            // 优先回到投掷时所用的手
            if (player.getStackInHand(preferredReturnHand).isEmpty()) {
                player.setStackInHand(preferredReturnHand, toReturn);
            } else if (player.getStackInHand(fallbackHand).isEmpty()) {
                player.setStackInHand(fallbackHand, toReturn);
            } else {
                // 手都满了，尝试放入背包
                if (!player.getInventory().insertStack(toReturn)) {
                    player.dropItem(toReturn, false);
                }
            }

            // 播放回收音效
            this.getWorld().playSound(null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_TRIDENT_RETURN,
                    SoundCategory.PLAYERS,
                    2.0f, 1.0f);
        }
    }

    private void playReturnApproachSound(double distanceToOwner) {
        if (this.getWorld().isClient() || returnSoundPlayed || !returnSoundEligible) {
            return;
        }

        int ticksUntilPickup = estimateTicksUntilPickup(distanceToOwner);
        if (ticksUntilPickup > RETURN_SOUND_LEAD_TICKS) {
            return;
        }

        if (!(this.getOwner() instanceof PlayerEntity player)) {
            return;
        }

        returnSoundPlayed = true;
        this.getWorld().playSound(null,
                player.getX(), player.getY(), player.getZ(),
                ModSounds.MACE_RETURN,
                SoundCategory.PLAYERS,
                1.5f, 1.0f);
    }

    private void evaluateReturnSound(double distanceToOwner) {
        if (returnSoundDecided || this.getWorld().isClient()) {
            return;
        }

        returnSoundDecided = true;
        returnSoundEligible = estimateTicksUntilPickup(distanceToOwner) >= RETURN_SOUND_LEAD_TICKS;
    }

    private int estimateTicksUntilPickup(double distanceToOwner) {
        double remainingDistance = Math.max(0.0, distanceToOwner - PICKUP_DISTANCE);
        return (int) Math.ceil(remainingDistance / RETURN_SPEED);
    }

    @Override
    protected double getGravity() {
        // 飞行中降低重力，回旋时无重力
        return returning ? 0.0 : 0.01;
    }

    @Override
    public void writeCustomDataToNbt(net.minecraft.nbt.NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putFloat("ChargePower", chargePower);
        nbt.putBoolean("Returning", returning);
        nbt.putInt("FlightTicks", flightTicks);
        nbt.putBoolean("Returned", returned);
        nbt.putBoolean("PreferredOffHand", preferredReturnHand == Hand.OFF_HAND);
        nbt.putBoolean("ReturnSoundPlayed", returnSoundPlayed);
        nbt.putBoolean("ReturnSoundDecided", returnSoundDecided);
        nbt.putBoolean("ReturnSoundEligible", returnSoundEligible);
        if (!maceStack.isEmpty()) {
            nbt.put("MaceStack", maceStack.encode(this.getRegistryManager()));
        }
    }

    @Override
    public void readCustomDataFromNbt(net.minecraft.nbt.NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        chargePower = nbt.getFloat("ChargePower");
        returning = nbt.getBoolean("Returning");
        flightTicks = nbt.getInt("FlightTicks");
        returned = nbt.getBoolean("Returned");
        preferredReturnHand = nbt.getBoolean("PreferredOffHand") ? Hand.OFF_HAND : Hand.MAIN_HAND;
        returnSoundPlayed = nbt.getBoolean("ReturnSoundPlayed");
        returnSoundDecided = nbt.getBoolean("ReturnSoundDecided");
        returnSoundEligible = nbt.getBoolean("ReturnSoundEligible");
        if (nbt.contains("MaceStack")) {
            maceStack = ItemStack.fromNbt(this.getRegistryManager(), nbt.get("MaceStack"))
                    .orElse(new ItemStack(Items.MACE));
            this.setItem(maceStack.copy());
        }
    }
}
