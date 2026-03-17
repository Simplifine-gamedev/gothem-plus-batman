package com.batman.mod;

import net.minecraft.client.model.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;

public class BatmanModel extends EntityModel<BatmanEntity> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart capeTop;
    private final ModelPart capeMid1;
    private final ModelPart capeMid2;
    private final ModelPart capeBottom;

    public BatmanModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.capeTop = root.getChild("cape_top");
        this.capeMid1 = capeTop.getChild("cape_mid1");
        this.capeMid2 = capeMid1.getChild("cape_mid2");
        this.capeBottom = capeMid2.getChild("cape_bottom");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Head with bat ears
        ModelPartData head = root.addChild("head", ModelPartBuilder.create()
            .uv(0, 0).cuboid(-4, -8, -4, 8, 8, 8)
            .uv(16, 32).cuboid(-4, -11, -2, 2, 3, 2)  // left ear
            .uv(0, 48).cuboid(2, -11, -2, 2, 3, 2),   // right ear
            ModelTransform.pivot(0, 0, 0));

        // Body
        root.addChild("body", ModelPartBuilder.create()
            .uv(0, 16).cuboid(-4, 0, -2, 8, 12, 4),
            ModelTransform.pivot(0, 0, 0));

        // Arms - attached to body sides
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

        // Cape segments (parented chain)
        ModelPartData capeTop = root.addChild("cape_top", ModelPartBuilder.create()
            .uv(48, 0).cuboid(-6, 0, 0, 12, 5, 1),
            ModelTransform.pivot(0, 2, 2));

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

    @Override
    public void setAngles(BatmanEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        head.yaw = headYaw * 0.017453292F;
        head.pitch = headPitch * 0.017453292F;

        // Cape always tilts backward, subtle sway
        float angle = entity.capeAngle;
        capeTop.pitch = angle;
        capeMid1.pitch = angle * 0.8f;
        capeMid2.pitch = angle * 0.6f;
        capeBottom.pitch = angle * 0.4f;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        head.render(matrices, vertices, light, overlay, color);
        body.render(matrices, vertices, light, overlay, color);
        leftArm.render(matrices, vertices, light, overlay, color);
        rightArm.render(matrices, vertices, light, overlay, color);
        leftLeg.render(matrices, vertices, light, overlay, color);
        rightLeg.render(matrices, vertices, light, overlay, color);
        capeTop.render(matrices, vertices, light, overlay, color);
    }
}
