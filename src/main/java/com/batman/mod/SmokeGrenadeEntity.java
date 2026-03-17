package com.batman.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;

public class SmokeGrenadeEntity extends ThrownItemEntity {
    private static final double SMOKE_RADIUS = 6.0;
    private static final int EFFECT_DURATION = 160; // 8 seconds (20 ticks per second)

    public SmokeGrenadeEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public SmokeGrenadeEntity(World world, LivingEntity owner) {
        super(BatmanMod.SMOKE_GRENADE_ENTITY, owner, world);
    }

    @Override
    protected Item getDefaultItem() {
        return BatmanMod.SMOKE_GRENADE_ITEM;
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);

        if (!this.getWorld().isClient) {
            // Play hissing sound
            this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 0.8F);

            // Create smoke cloud and apply effects
            createSmokeCloud();
            applyEffectsToNearbyEntities();

            this.discard();
        }
    }

    private void createSmokeCloud() {
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            // Spawn lots of smoke particles
            for (int i = 0; i < 100; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * SMOKE_RADIUS * 2;
                double offsetY = this.random.nextDouble() * 3;
                double offsetZ = (this.random.nextDouble() - 0.5) * SMOKE_RADIUS * 2;

                serverWorld.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ,
                    1, 0.1, 0.1, 0.1, 0.01);
            }

            // Also spawn cloud particles for density
            for (int i = 0; i < 50; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * SMOKE_RADIUS * 2;
                double offsetY = this.random.nextDouble() * 2;
                double offsetZ = (this.random.nextDouble() - 0.5) * SMOKE_RADIUS * 2;

                serverWorld.spawnParticles(ParticleTypes.CLOUD,
                    this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ,
                    1, 0.2, 0.1, 0.2, 0.02);
            }
        }
    }

    private void applyEffectsToNearbyEntities() {
        Box area = new Box(
            this.getX() - SMOKE_RADIUS, this.getY() - 2, this.getZ() - SMOKE_RADIUS,
            this.getX() + SMOKE_RADIUS, this.getY() + 4, this.getZ() + SMOKE_RADIUS
        );

        List<Entity> entities = this.getWorld().getOtherEntities(this.getOwner(), area);

        for (Entity entity : entities) {
            if (entity instanceof LivingEntity living) {
                // Don't affect the thrower (Batman)
                if (entity == this.getOwner()) continue;

                // Apply blindness - can't see
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, EFFECT_DURATION, 0));

                // Apply slowness - stumbling around
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, EFFECT_DURATION, 2));

                // Apply weakness - can't fight effectively (coughing)
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, EFFECT_DURATION, 1));

                // Apply nausea for disorientation
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, EFFECT_DURATION, 0));

                // Clear their target if they're a mob (stops them from attacking)
                if (entity instanceof MobEntity mob) {
                    mob.setTarget(null);
                }
            }
        }
    }
}
