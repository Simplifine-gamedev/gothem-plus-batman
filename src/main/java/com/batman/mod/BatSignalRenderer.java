package com.batman.mod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class BatSignalRenderer {
    private static final Identifier BAT_SIGNAL_TEXTURE = Identifier.of(BatmanMod.MOD_ID, "textures/misc/bat_signal.png");
    private static final List<BlockPos> knownSignals = new ArrayList<>();
    private static int scanCounter = 0;
    private static final int SCAN_INTERVAL = 40; // Scan every 40 frames (~2 seconds)

    public static void addSignal(BlockPos pos) {
        if (!knownSignals.contains(pos)) {
            knownSignals.add(pos.toImmutable());
        }
    }

    public static void removeSignal(BlockPos pos) {
        knownSignals.remove(pos);
    }

    public static void clearAll() {
        knownSignals.clear();
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        World world = client.world;
        if (world == null || client.player == null) return;

        // Only render at night OR in dimensions with fixed time (like Gotham which is always night)
        long time = world.getTimeOfDay() % 24000;
        boolean isNight = time >= 13000 && time <= 23000;
        boolean isDarkDimension = world.getDimension().hasFixedTime();
        if (!isNight && !isDarkDimension) return;

        Camera camera = context.camera();
        Vec3d cameraPos = camera.getPos();
        MatrixStack matrices = context.matrixStack();
        if (matrices == null) return;

        BlockPos playerPos = client.player.getBlockPos();

        // Periodically scan for bat signals nearby (in case list is stale after rejoin)
        scanCounter++;
        if (scanCounter >= SCAN_INTERVAL) {
            scanCounter = 0;
            scanForBatSignals(world, playerPos);
        }

        // Check known signals
        List<BlockPos> toRender = new ArrayList<>();
        for (BlockPos pos : new ArrayList<>(knownSignals)) {
            if (pos.isWithinDistance(playerPos, 200)) {
                try {
                    BlockState state = world.getBlockState(pos);
                    if (state.getBlock() instanceof BatSignalBlock && state.get(BatSignalBlock.ACTIVE)) {
                        toRender.add(pos);
                    }
                } catch (Exception e) {
                    // Block not loaded, skip
                }
            }
        }

        // Render all found signals
        for (BlockPos pos : toRender) {
            try {
                renderBatSignal(matrices, cameraPos, pos, context.tickCounter().getTickDelta(true));
            } catch (Exception e) {
                // Rendering failed, skip
            }
        }
    }

    private static void scanForBatSignals(World world, BlockPos center) {
        // Scan a reasonable area around the player for bat signal blocks
        int range = 64;
        for (int dx = -range; dx <= range; dx += 4) {
            for (int dz = -range; dz <= range; dz += 4) {
                for (int dy = -10; dy <= 30; dy += 2) {
                    BlockPos checkPos = center.add(dx, dy, dz);
                    try {
                        BlockState state = world.getBlockState(checkPos);
                        if (state.getBlock() instanceof BatSignalBlock && state.get(BatSignalBlock.ACTIVE)) {
                            addSignal(checkPos);
                        }
                    } catch (Exception e) {
                        // Ignore
                    }
                }
            }
        }
    }

    private static void renderBatSignal(MatrixStack matrices, Vec3d cameraPos, BlockPos projectorPos, float tickDelta) {
        // First render the light beam from projector
        renderLightBeam(matrices, cameraPos, projectorPos);

        // Now render the bat symbol in the sky using geometry
        matrices.push();

        // Position the bat signal high in the sky above the projector
        double x = projectorPos.getX() + 0.5 - cameraPos.x;
        double y = projectorPos.getY() + 100 - cameraPos.y; // 100 blocks up
        double z = projectorPos.getZ() + 0.5 - cameraPos.z;

        matrices.translate(x, y, z);

        // Fixed horizontal plane - no billboard rotation
        float size = 30.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false); // Don't write to depth buffer, but still test against it
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        Matrix4f matrix = matrices.peek().getPositionMatrix();

        // Draw yellow glowing circle
        int r = 255, g = 220, b = 50;
        int alpha = 200;
        int segments = 32;

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        // Draw filled circle (horizontal XZ plane)
        for (int i = 0; i < segments; i++) {
            float angle1 = (float) (2 * Math.PI * i / segments);
            float angle2 = (float) (2 * Math.PI * (i + 1) / segments);

            float x1 = (float) Math.cos(angle1) * size;
            float z1 = (float) Math.sin(angle1) * size;
            float x2 = (float) Math.cos(angle2) * size;
            float z2 = (float) Math.sin(angle2) * size;

            // Triangle from center to edge
            buffer.vertex(matrix, 0, 0, 0).color(r, g, b, alpha);
            buffer.vertex(matrix, x1, 0, z1).color(r, g, b, alpha / 2);
            buffer.vertex(matrix, x2, 0, z2).color(r, g, b, alpha / 2);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        // Draw black bat silhouette on top
        renderBatSilhouette(matrix, size * 0.6f);

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }

    private static void renderBatSilhouette(Matrix4f matrix, float scale) {
        // Draw a simple bat shape using triangles - black color
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        int r = 0, g = 0, b = 0;
        int alpha = 255;

        // Bat body (center)
        float bodyW = scale * 0.15f;
        float bodyH = scale * 0.4f;

        // Body rectangle as two triangles
        buffer.vertex(matrix, -bodyW, 0, -bodyH).color(r, g, b, alpha);
        buffer.vertex(matrix, bodyW, 0, -bodyH).color(r, g, b, alpha);
        buffer.vertex(matrix, bodyW, 0, bodyH).color(r, g, b, alpha);

        buffer.vertex(matrix, -bodyW, 0, -bodyH).color(r, g, b, alpha);
        buffer.vertex(matrix, bodyW, 0, bodyH).color(r, g, b, alpha);
        buffer.vertex(matrix, -bodyW, 0, bodyH).color(r, g, b, alpha);

        // Left wing
        buffer.vertex(matrix, -bodyW, 0, 0).color(r, g, b, alpha);
        buffer.vertex(matrix, -scale, 0, -scale * 0.3f).color(r, g, b, alpha);
        buffer.vertex(matrix, -scale * 0.5f, 0, scale * 0.2f).color(r, g, b, alpha);

        buffer.vertex(matrix, -bodyW, 0, 0).color(r, g, b, alpha);
        buffer.vertex(matrix, -scale * 0.5f, 0, scale * 0.2f).color(r, g, b, alpha);
        buffer.vertex(matrix, -bodyW, 0, scale * 0.3f).color(r, g, b, alpha);

        // Right wing
        buffer.vertex(matrix, bodyW, 0, 0).color(r, g, b, alpha);
        buffer.vertex(matrix, scale * 0.5f, 0, scale * 0.2f).color(r, g, b, alpha);
        buffer.vertex(matrix, scale, 0, -scale * 0.3f).color(r, g, b, alpha);

        buffer.vertex(matrix, bodyW, 0, 0).color(r, g, b, alpha);
        buffer.vertex(matrix, bodyW, 0, scale * 0.3f).color(r, g, b, alpha);
        buffer.vertex(matrix, scale * 0.5f, 0, scale * 0.2f).color(r, g, b, alpha);

        // Head (top)
        buffer.vertex(matrix, -bodyW * 0.8f, 0, -bodyH).color(r, g, b, alpha);
        buffer.vertex(matrix, 0, 0, -bodyH - scale * 0.15f).color(r, g, b, alpha);
        buffer.vertex(matrix, bodyW * 0.8f, 0, -bodyH).color(r, g, b, alpha);

        // Ears
        buffer.vertex(matrix, -bodyW * 1.2f, 0, -bodyH).color(r, g, b, alpha);
        buffer.vertex(matrix, -bodyW * 0.6f, 0, -bodyH - scale * 0.25f).color(r, g, b, alpha);
        buffer.vertex(matrix, -bodyW * 0.3f, 0, -bodyH).color(r, g, b, alpha);

        buffer.vertex(matrix, bodyW * 0.3f, 0, -bodyH).color(r, g, b, alpha);
        buffer.vertex(matrix, bodyW * 0.6f, 0, -bodyH - scale * 0.25f).color(r, g, b, alpha);
        buffer.vertex(matrix, bodyW * 1.2f, 0, -bodyH).color(r, g, b, alpha);

        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private static void renderLightBeam(MatrixStack matrices, Vec3d cameraPos, BlockPos projectorPos) {
        matrices.push();

        // Position at the projector block
        double x = projectorPos.getX() + 0.5 - cameraPos.x;
        double y = projectorPos.getY() + 1 - cameraPos.y; // Start from top of block
        double z = projectorPos.getZ() + 0.5 - cameraPos.z;

        matrices.translate(x, y, z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false); // Don't write to depth buffer, but still test against it
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        // Cone dimensions
        float radiusBottom = 0.5f;   // Small circle at projector
        float radiusTop = 30.0f;     // Large circle at bat signal (match signal size)
        float height = 99.0f;        // Height to signal

        // Yellow color matching the bat signal texture
        int r = 255, g = 220, b = 50;
        int alphaBottom = 100;
        int alphaTop = 0; // Fade to transparent at top

        // Number of segments around the cone
        int segments = 24;

        // Draw cone surface as quads
        for (int i = 0; i < segments; i++) {
            float angle1 = (float) (2 * Math.PI * i / segments);
            float angle2 = (float) (2 * Math.PI * (i + 1) / segments);

            // Bottom circle points
            float x1Bot = (float) Math.cos(angle1) * radiusBottom;
            float z1Bot = (float) Math.sin(angle1) * radiusBottom;
            float x2Bot = (float) Math.cos(angle2) * radiusBottom;
            float z2Bot = (float) Math.sin(angle2) * radiusBottom;

            // Top circle points
            float x1Top = (float) Math.cos(angle1) * radiusTop;
            float z1Top = (float) Math.sin(angle1) * radiusTop;
            float x2Top = (float) Math.cos(angle2) * radiusTop;
            float z2Top = (float) Math.sin(angle2) * radiusTop;

            // Draw quad for this segment of the cone surface
            buffer.vertex(matrix, x1Bot, 0, z1Bot).color(r, g, b, alphaBottom);
            buffer.vertex(matrix, x1Top, height, z1Top).color(r, g, b, alphaTop);
            buffer.vertex(matrix, x2Top, height, z2Top).color(r, g, b, alphaTop);
            buffer.vertex(matrix, x2Bot, 0, z2Bot).color(r, g, b, alphaBottom);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }
}
