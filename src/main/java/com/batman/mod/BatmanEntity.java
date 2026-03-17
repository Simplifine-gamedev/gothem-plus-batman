package com.batman.mod;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.world.World;

public class BatmanEntity extends PathAwareEntity {
    public float capeAngle = 0;
    public float prevCapeAngle = 0;

    public BatmanEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    public void tick() {
        super.tick();
        prevCapeAngle = capeAngle;
        // Cape sways BACKWARD only (positive = backward, never forward through body)
        // Oscillates between 0.1 and 0.4 radians backward
        capeAngle = 0.15f + (float) Math.sin(age * 0.05) * 0.1f;
    }
}
