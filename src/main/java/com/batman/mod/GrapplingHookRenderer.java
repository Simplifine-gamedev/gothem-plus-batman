package com.batman.mod;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class GrapplingHookRenderer extends EntityRenderer<GrapplingHookEntity> {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/entity/lead_knot.png");

    public GrapplingHookRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public void render(GrapplingHookEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        Entity owner = entity.getOwner();
        if (owner == null) return;

        matrices.push();

        // Draw the hook (small cube)
        VertexConsumer vertexConsumer = vertexConsumers.getBuffer(RenderLayer.getEntitySolid(TEXTURE));
        float size = 0.15f;
        MatrixStack.Entry entry = matrices.peek();

        // Simple cube for hook
        drawCube(vertexConsumer, entry, -size, -size, -size, size, size, size, light);

        matrices.pop();

        // Draw the rope
        matrices.push();

        Vec3d hookPos = entity.getLerpedPos(tickDelta);
        Vec3d ownerPos = owner.getLerpedPos(tickDelta).add(0, owner.getEyeHeight(owner.getPose()) - 0.3, 0);

        double dx = ownerPos.x - hookPos.x;
        double dy = ownerPos.y - hookPos.y;
        double dz = ownerPos.z - hookPos.z;

        VertexConsumer ropeConsumer = vertexConsumers.getBuffer(RenderLayer.getLineStrip());

        int segments = 16;
        for (int i = 0; i <= segments; i++) {
            float t = (float) i / segments;
            float x = (float) (dx * t);
            float y = (float) (dy * t);
            float z = (float) (dz * t);

            // Add slight sag to rope
            float sag = MathHelper.sin(t * MathHelper.PI) * 0.3f * (1.0f - (entity.isAttached() ? 0.8f : 0.0f));
            y -= sag;

            ropeConsumer.vertex(matrices.peek(), x, y, z)
                    .color(50, 50, 50, 255)
                    .normal(matrices.peek(), 0, 1, 0);
        }

        matrices.pop();

        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    private void drawCube(VertexConsumer consumer, MatrixStack.Entry entry,
                          float x1, float y1, float z1, float x2, float y2, float z2, int light) {
        Matrix4f matrix = entry.getPositionMatrix();

        // Front face
        consumer.vertex(entry, x1, y1, z2).color(100, 100, 100, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, 1);
        consumer.vertex(entry, x2, y1, z2).color(100, 100, 100, 255).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, 1);
        consumer.vertex(entry, x2, y2, z2).color(100, 100, 100, 255).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, 1);
        consumer.vertex(entry, x1, y2, z2).color(100, 100, 100, 255).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, 1);

        // Back face
        consumer.vertex(entry, x2, y1, z1).color(80, 80, 80, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, -1);
        consumer.vertex(entry, x1, y1, z1).color(80, 80, 80, 255).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, -1);
        consumer.vertex(entry, x1, y2, z1).color(80, 80, 80, 255).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, -1);
        consumer.vertex(entry, x2, y2, z1).color(80, 80, 80, 255).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 0, -1);

        // Top face
        consumer.vertex(entry, x1, y2, z1).color(120, 120, 120, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
        consumer.vertex(entry, x1, y2, z2).color(120, 120, 120, 255).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
        consumer.vertex(entry, x2, y2, z2).color(120, 120, 120, 255).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
        consumer.vertex(entry, x2, y2, z1).color(120, 120, 120, 255).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);

        // Bottom face
        consumer.vertex(entry, x1, y1, z2).color(60, 60, 60, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, -1, 0);
        consumer.vertex(entry, x1, y1, z1).color(60, 60, 60, 255).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, -1, 0);
        consumer.vertex(entry, x2, y1, z1).color(60, 60, 60, 255).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, -1, 0);
        consumer.vertex(entry, x2, y1, z2).color(60, 60, 60, 255).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, -1, 0);

        // Right face
        consumer.vertex(entry, x2, y1, z2).color(90, 90, 90, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1, 0, 0);
        consumer.vertex(entry, x2, y1, z1).color(90, 90, 90, 255).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1, 0, 0);
        consumer.vertex(entry, x2, y2, z1).color(90, 90, 90, 255).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1, 0, 0);
        consumer.vertex(entry, x2, y2, z2).color(90, 90, 90, 255).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1, 0, 0);

        // Left face
        consumer.vertex(entry, x1, y1, z1).color(90, 90, 90, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1, 0, 0);
        consumer.vertex(entry, x1, y1, z2).color(90, 90, 90, 255).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1, 0, 0);
        consumer.vertex(entry, x1, y2, z2).color(90, 90, 90, 255).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1, 0, 0);
        consumer.vertex(entry, x1, y2, z1).color(90, 90, 90, 255).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1, 0, 0);
    }

    @Override
    public Identifier getTexture(GrapplingHookEntity entity) {
        return TEXTURE;
    }
}
