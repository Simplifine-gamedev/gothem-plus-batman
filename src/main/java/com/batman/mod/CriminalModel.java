package com.batman.mod;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.BipedEntityModel;

public class CriminalModel extends BipedEntityModel<CriminalEntity> {
    public CriminalModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Head with eye mask
        root.addChild("head", ModelPartBuilder.create()
            .uv(0, 0).cuboid(-4, -8, -4, 8, 8, 8),
            ModelTransform.pivot(0, 0, 0));

        // Empty hat (required by BipedEntityModel)
        root.addChild("hat", ModelPartBuilder.create(), ModelTransform.NONE);

        // Body (striped outfit)
        root.addChild("body", ModelPartBuilder.create()
            .uv(0, 16).cuboid(-4, 0, -2, 8, 12, 4),
            ModelTransform.pivot(0, 0, 0));

        // Arms (striped) - right arm pivot at (-5, 2, 0)
        root.addChild("right_arm", ModelPartBuilder.create()
            .uv(24, 16).cuboid(-3, -2, -2, 4, 12, 4),
            ModelTransform.pivot(-5, 2, 0));

        // Left arm pivot at (5, 2, 0)
        root.addChild("left_arm", ModelPartBuilder.create()
            .uv(24, 16).cuboid(-1, -2, -2, 4, 12, 4),
            ModelTransform.pivot(5, 2, 0));

        // Legs (striped) - right leg pivot at (-2, 12, 0)
        root.addChild("right_leg", ModelPartBuilder.create()
            .uv(0, 32).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(-2, 12, 0));

        // Left leg pivot at (2, 12, 0)
        root.addChild("left_leg", ModelPartBuilder.create()
            .uv(0, 32).cuboid(-2, 0, -2, 4, 12, 4),
            ModelTransform.pivot(2, 12, 0));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
