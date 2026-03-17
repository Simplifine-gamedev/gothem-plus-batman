package com.batman.mod;

import net.minecraft.client.model.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;

public class BatmanPlayerModel<T extends LivingEntity> extends BipedEntityModel<T> {
    private final ModelPart leftEar;
    private final ModelPart rightEar;
    private final ModelPart capeTop;
    private final ModelPart capeMid1;
    private final ModelPart capeMid2;
    private final ModelPart capeBottom;

    private float capeAngle = 0;
    private int tick = 0;

    public BatmanPlayerModel(ModelPart root) {
        super(root);
        this.leftEar = root.getChild("left_ear");
        this.rightEar = root.getChild("right_ear");
        this.capeTop = root.getChild("cape_top");
        this.capeMid1 = capeTop.getChild("cape_mid1");
        this.capeMid2 = capeMid1.getChild("cape_mid2");
        this.capeBottom = capeMid2.getChild("cape_bottom");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = BipedEntityModel.getModelData(Dilation.NONE, 0.0F);
        ModelPartData root = modelData.getRoot();

        // Bat ears on head
        root.addChild("left_ear", ModelPartBuilder.create()
            .uv(16, 32).cuboid(-4, -11, -2, 2, 3, 2),
            ModelTransform.pivot(0, 0, 0));

        root.addChild("right_ear", ModelPartBuilder.create()
            .uv(0, 48).cuboid(2, -11, -2, 2, 3, 2),
            ModelTransform.pivot(0, 0, 0));

        // Cape segments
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
    public void setAngles(T entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

        // Ears follow head
        leftEar.yaw = head.yaw;
        leftEar.pitch = head.pitch;
        rightEar.yaw = head.yaw;
        rightEar.pitch = head.pitch;

        // Cape animation - backward only, very subtle
        tick++;
        capeAngle = 0.15f + (float) Math.sin(tick * 0.05) * 0.1f;
        capeTop.pitch = capeAngle;
        capeMid1.pitch = capeAngle * 0.8f;
        capeMid2.pitch = capeAngle * 0.6f;
        capeBottom.pitch = capeAngle * 0.4f;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        super.render(matrices, vertices, light, overlay, color);
        leftEar.render(matrices, vertices, light, overlay, color);
        rightEar.render(matrices, vertices, light, overlay, color);
        capeTop.render(matrices, vertices, light, overlay, color);
    }
}
