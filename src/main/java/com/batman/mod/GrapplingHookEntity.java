package com.batman.mod;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class GrapplingHookEntity extends PersistentProjectileEntity {
    private boolean attached = false;
    private int pullTicks = 0;
    private static final int MAX_PULL_TICKS = 60;

    public GrapplingHookEntity(EntityType<? extends GrapplingHookEntity> entityType, World world) {
        super(entityType, world);
        this.pickupType = PickupPermission.DISALLOWED;
    }

    public GrapplingHookEntity(World world, LivingEntity owner) {
        super(BatmanMod.GRAPPLING_HOOK_ENTITY, owner, world, new ItemStack(Items.ARROW), null);
        this.pickupType = PickupPermission.DISALLOWED;
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        attached = true;
        // Play sound
        this.playSound(net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, 1.0f, 1.0f);
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        // Don't damage entities, just attach
        attached = true;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.getWorld().isClient && attached) {
            pullTicks++;

            if (this.getOwner() instanceof PlayerEntity player) {
                Vec3d hookPos = this.getPos();
                Vec3d playerPos = player.getPos();
                double distance = hookPos.distanceTo(playerPos);

                if (distance > 1.5) {
                    // Calculate pull direction
                    Vec3d direction = hookPos.subtract(playerPos).normalize();

                    // Pull speed increases as we get closer
                    double speed = Math.min(1.5, 0.8 + (1.0 / distance));

                    // Set player velocity toward hook
                    Vec3d velocity = direction.multiply(speed);
                    player.setVelocity(velocity);
                    player.velocityModified = true;

                    // Mark player as grappling for animation
                    player.fallDistance = 0;
                } else {
                    // Arrived! Give a boost upward and forward
                    Vec3d lookDir = player.getRotationVector();
                    player.setVelocity(lookDir.x * 0.5, 0.6, lookDir.z * 0.5);
                    player.velocityModified = true;
                    player.fallDistance = 0;

                    // Play arrival sound
                    this.playSound(net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.5f, 1.2f);

                    this.discard();
                }
            }

            // Timeout safety
            if (pullTicks > MAX_PULL_TICKS) {
                this.discard();
            }
        }

        // Discard if in air too long without attaching
        if (!attached && this.age > 40) {
            this.discard();
        }
    }

    @Override
    protected ItemStack getDefaultItemStack() {
        return new ItemStack(Items.ARROW);
    }

    public boolean isAttached() {
        return attached;
    }
}
