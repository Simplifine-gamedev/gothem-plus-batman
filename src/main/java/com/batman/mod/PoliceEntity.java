package com.batman.mod;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

public class PoliceEntity extends PathAwareEntity {
    private boolean hasBeenHitByPlayer = false;

    public PoliceEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof PlayerEntity player && !hasBeenHitByPlayer) {
            hasBeenHitByPlayer = true;
            if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
                WantedLevelManager.onPoliceHit(serverWorld, player);
            }
        }
        return super.damage(source, amount);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (damageSource.getAttacker() instanceof PlayerEntity player) {
            if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
                WantedLevelManager.onPoliceKilled(serverWorld, player);
            }
        }
        super.onDeath(damageSource);
    }

    @Override
    protected void initGoals() {
        // Fight criminals
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.2D, false));
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.8D));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        // Target criminals
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, CriminalEntity.class, true));
    }

    public static DefaultAttributeContainer.Builder createPoliceAttributes() {
        return MobEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0D)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3D)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0D)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 35.0D);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false; // Don't despawn during crime events
    }
}
