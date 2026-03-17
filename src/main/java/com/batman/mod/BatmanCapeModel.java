package com.batman.mod;

import net.minecraft.client.model.*;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;

public class BatmanCapeModel extends EntityModel<AbstractClientPlayerEntity> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart leftEar;
    private final ModelPart rightEar;
    private final ModelPart capeTop;
    private final ModelPart capeMid1;
    private final ModelPart capeMid2;
    private final ModelPart capeBottom;

    private int tick = 0;

    public BatmanCapeModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.leftEar = root.getChild("left_ear");
        this.rightEar = root.getChild("right_ear");
        this.capeTop = root.getChild("cape_top");
        this.capeMid1 = capeTop.getChild("cape_mid1");
        this.capeMid2 = capeMid1.getChild("cape_mid2");
        this.capeBottom = capeMid2.getChild("cape_bottom");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Full Batman body - head with mask and white eyes
        root.addChild("head", ModelPartBuilder.create()
            .uv(0, 0).cuboid(-4, -8, -4, 8, 8, 8),
            ModelTransform.pivot(0, 0, 0));

        // Bat ears
        root.addChild("left_ear", ModelPartBuilder.create()
            .uv(16, 32).cuboid(-4, -12, -2, 2, 4, 2),
            ModelTransform.pivot(0, 0, 0));

        root.addChild("right_ear", ModelPartBuilder.create()
            .uv(0, 48).cuboid(2, -12, -2, 2, 4, 2),
            ModelTransform.pivot(0, 0, 0));

        // Body with bat symbol
        root.addChild("body", ModelPartBuilder.create()
            .uv(0, 16).cuboid(-4, 0, -2, 8, 12, 4),
            ModelTransform.pivot(0, 0, 0));

        // Arms
        root.addChild("left_arm", ModelPartBuilder.create()
            .uv(32, 0).cuboid(-3, -2, -2, 4, 12, 4),
            ModelTransform.pivot(-5, 2, 0));

        root.addChild("right_arm", ModelPartBuilder.create()
            .uv(0, 32).cuboid(-1, -2, -2, 4, 12, 4),
            ModelTransform.pivot(5, 2, 0));

        // Legs
        root.addChild("left_leg", ModelPartBuilder.create()
            .uv(16, 38).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(-2, 12, 0));

        root.addChild("right_leg", ModelPartBuilder.create()
            .uv(32, 38).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(2, 12, 0));

        // Cape segments
        ModelPartData capeTop = root.addChild("cape_top", ModelPartBuilder.create()
            .uv(48, 0).cuboid(-6, 0, 0, 12, 5, 1),
            ModelTransform.pivot(0, 0, 2));

        ModelPartData capeMid1 = capeTop.addChild("cape_mid1", ModelPartBuilder.create()
            .uv(24, 24).cuboid(-6, 0, 0, 12, 6, 1),
            ModelTransform.pivot(0, 5, 0));

        ModelPartData capeMid2 = capeMid1.addChild("cape_mid2", ModelPartBuilder.create()
            .uv(24, 31).cuboid(-6, 0, 0, 12, 6, 1),
            ModelTransform.pivot(0, 6, 0));

        capeMid2.addChild("cape_bottom", ModelPartBuilder.create()
            .uv(24, 16).cuboid(-6, 0, 0, 12, 7, 1),
            ModelTransform.pivot(0, 6, 0));

        return TexturedModelData.of(modelData, 128, 128);
    }

    private boolean wasGrappling = false;
    private int grappleCooldown = 0;

    @Override
    public void setAngles(AbstractClientPlayerEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        // Check if player is grappling (moving through air with significant velocity)
        double velocitySquared = entity.getVelocity().lengthSquared();
        boolean inAir = !entity.isOnGround();
        boolean movingFast = velocitySquared > 0.3;

        // Add hysteresis to prevent flickering - once grappling, stay in grapple mode longer
        if (inAir && movingFast) {
            wasGrappling = true;
            grappleCooldown = 10; // Stay in grapple mode for 10 ticks after conditions no longer met
        } else if (grappleCooldown > 0) {
            grappleCooldown--;
        } else {
            wasGrappling = false;
        }

        boolean isGrappling = wasGrappling;
        float grappleIntensity = isGrappling ? (float) Math.min(1.0, Math.sqrt(velocitySquared)) : 0;

        // Head rotation
        head.yaw = headYaw * 0.017453292F;
        head.pitch = headPitch * 0.017453292F;
        leftEar.yaw = head.yaw;
        leftEar.pitch = head.pitch;
        rightEar.yaw = head.yaw;
        rightEar.pitch = head.pitch;

        if (isGrappling) {
            // Flying pose - arms forward, legs back
            float flyAngle = grappleIntensity * 0.8f;

            // Body tilts forward based on vertical velocity
            float verticalTilt = (float) Math.atan2(entity.getVelocity().y,
                Math.sqrt(entity.getVelocity().x * entity.getVelocity().x + entity.getVelocity().z * entity.getVelocity().z));
            float bodyTilt = -verticalTilt * 0.5f;
            body.pitch = bodyTilt;

            // Arms reach forward
            leftArm.pitch = -flyAngle - 1.2f;
            rightArm.pitch = -flyAngle - 1.2f;
            leftArm.roll = 0.3f;
            rightArm.roll = -0.3f;

            // Legs trail behind - add body tilt to keep them connected
            leftLeg.pitch = flyAngle * 0.5f + bodyTilt;
            rightLeg.pitch = flyAngle * 0.5f + bodyTilt;
            // Adjust leg pivot to follow body
            leftLeg.pivotY = 12 - (float)(Math.sin(bodyTilt) * 6);
            rightLeg.pivotY = 12 - (float)(Math.sin(bodyTilt) * 6);
            leftLeg.pivotZ = (float)(Math.sin(bodyTilt) * 2);
            rightLeg.pivotZ = (float)(Math.sin(bodyTilt) * 2);

            // Cape billows dramatically
            float capeAngle = 0.8f + grappleIntensity * 0.5f;
            capeTop.pitch = capeAngle;
            capeMid1.pitch = capeAngle * 0.9f;
            capeMid2.pitch = capeAngle * 0.8f;
            capeBottom.pitch = capeAngle * 0.7f;
        } else {
            // Normal walking animation
            body.pitch = 0;

            // Reset leg pivots to default
            leftLeg.pivotY = 12;
            rightLeg.pivotY = 12;
            leftLeg.pivotZ = 0;
            rightLeg.pivotZ = 0;

            // Arm swing
            leftArm.pitch = (float) Math.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;
            rightArm.pitch = (float) Math.cos(limbAngle * 0.6662F + Math.PI) * 1.4F * limbDistance;
            leftArm.roll = 0;
            rightArm.roll = 0;

            // Leg swing
            leftLeg.pitch = (float) Math.cos(limbAngle * 0.6662F + Math.PI) * 1.4F * limbDistance;
            rightLeg.pitch = (float) Math.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;

            // Cape animation - backward only
            tick++;
            float capeAngle = 0.15f + (float) Math.sin(tick * 0.05) * 0.1f;
            capeTop.pitch = capeAngle;
            capeMid1.pitch = capeAngle * 0.8f;
            capeMid2.pitch = capeAngle * 0.6f;
            capeBottom.pitch = capeAngle * 0.4f;
        }
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        head.render(matrices, vertices, light, overlay, color);
        leftEar.render(matrices, vertices, light, overlay, color);
        rightEar.render(matrices, vertices, light, overlay, color);
        body.render(matrices, vertices, light, overlay, color);
        leftArm.render(matrices, vertices, light, overlay, color);
        rightArm.render(matrices, vertices, light, overlay, color);
        leftLeg.render(matrices, vertices, light, overlay, color);
        rightLeg.render(matrices, vertices, light, overlay, color);
        capeTop.render(matrices, vertices, light, overlay, color);
    }
}
