package com.batman.mod;

import net.minecraft.client.model.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;

public class PoliceModel extends BipedEntityModel<PoliceEntity> {
    private final ModelPart policeHat;
    private final ModelPart hatBrim;

    public PoliceModel(ModelPart root) {
        super(root);
        this.policeHat = root.getChild("police_hat");
        this.hatBrim = root.getChild("hat_brim");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Standard humanoid head at pivot (0, 0, 0)
        root.addChild("head", ModelPartBuilder.create()
            .uv(0, 0).cuboid(-4, -8, -4, 8, 8, 8),
            ModelTransform.pivot(0, 0, 0));

        // Empty hat (required by BipedEntityModel but we use our own)
        root.addChild("hat", ModelPartBuilder.create(), ModelTransform.NONE);

        // Police hat sits on top of head
        root.addChild("police_hat", ModelPartBuilder.create()
            .uv(32, 0).cuboid(-4, -12, -4, 8, 4, 8),
            ModelTransform.pivot(0, 0, 0));

        root.addChild("hat_brim", ModelPartBuilder.create()
            .uv(32, 12).cuboid(-5, -8.5F, -5, 10, 1, 10),
            ModelTransform.pivot(0, 0, 0));

        // Body at pivot (0, 0, 0), cuboid from y=0 to y=12
        root.addChild("body", ModelPartBuilder.create()
            .uv(0, 16).cuboid(-4, 0, -2, 8, 12, 4),
            ModelTransform.pivot(0, 0, 0));

        // Right arm pivot at (-5, 2, 0)
        root.addChild("right_arm", ModelPartBuilder.create()
            .uv(24, 16).cuboid(-3, -2, -2, 4, 12, 4),
            ModelTransform.pivot(-5, 2, 0));

        // Left arm pivot at (5, 2, 0)
        root.addChild("left_arm", ModelPartBuilder.create()
            .uv(24, 16).cuboid(-1, -2, -2, 4, 12, 4),
            ModelTransform.pivot(5, 2, 0));

        // Right leg pivot at (-2, 12, 0)
        root.addChild("right_leg", ModelPartBuilder.create()
            .uv(0, 32).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(-2, 12, 0));

        // Left leg pivot at (2, 12, 0)
        root.addChild("left_leg", ModelPartBuilder.create()
            .uv(0, 32).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(2, 12, 0));

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(PoliceEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

        // Hat follows head
        policeHat.yaw = head.yaw;
        policeHat.pitch = head.pitch;
        hatBrim.yaw = head.yaw;
        hatBrim.pitch = head.pitch;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        super.render(matrices, vertices, light, overlay, color);
        policeHat.render(matrices, vertices, light, overlay, color);
        hatBrim.render(matrices, vertices, light, overlay, color);
    }
}
