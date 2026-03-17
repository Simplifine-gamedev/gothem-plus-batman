package com.batman.mod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

public class WantedLevelHud implements HudRenderCallback {
    private static final Identifier STAR_TEXTURE = Identifier.of(BatmanMod.MOD_ID, "textures/gui/wanted_star.png");
    private static final int STAR_SIZE = 12; // Display size
    private static final int TEXTURE_SIZE = 16; // Actual texture size
    private static final int MAX_STARS = 5;
    private static final int STAR_SPACING = 2;

    // Toggle for crime arrow visibility
    private static boolean showCrimeArrow = true;

    public static void toggleCrimeArrow() {
        showCrimeArrow = !showCrimeArrow;
    }

    public static boolean isCrimeArrowVisible() {
        return showCrimeArrow;
    }

    @Override
    public void onHudRender(DrawContext drawContext, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        // Only show in Gotham
        if (!client.player.getWorld().getRegistryKey().equals(BatmanMod.GOTHAM_WORLD_KEY)) {
            return;
        }

        int wantedLevel = WantedLevelClientData.getWantedLevel();

        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();

        // Position: top-right corner for stars
        int totalWidth = MAX_STARS * STAR_SIZE + (MAX_STARS - 1) * STAR_SPACING;
        int startX = screenWidth - totalWidth - 10;
        int startY = 10;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Always draw all 5 stars
        for (int i = 0; i < MAX_STARS; i++) {
            int x = startX + i * (STAR_SIZE + STAR_SPACING);

            if (i < wantedLevel) {
                // Filled star (full bright yellow)
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
                drawContext.drawTexture(STAR_TEXTURE, x, startY, STAR_SIZE, STAR_SIZE, 0, 0, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
            } else {
                // Empty star - dark gray outline only
                RenderSystem.setShaderColor(0.2f, 0.2f, 0.2f, 0.6f);
                drawContext.drawTexture(STAR_TEXTURE, x, startY, STAR_SIZE, STAR_SIZE, 0, 0, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
            }
        }

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Draw crime indicator arrow if there's an active crime and arrow is enabled
        BlockPos nearestCrime = CrimeLocationSync.getNearestCrime();
        if (nearestCrime != null && showCrimeArrow) {
            drawCrimeIndicator(drawContext, client, nearestCrime, screenWidth, screenHeight);
        }

        RenderSystem.disableBlend();
    }

    private void drawCrimeIndicator(DrawContext drawContext, MinecraftClient client, BlockPos crimePos, int screenWidth, int screenHeight) {
        double playerX = client.player.getX();
        double playerZ = client.player.getZ();
        float playerYaw = client.player.getYaw();

        // Calculate angle to crime
        double dx = crimePos.getX() - playerX;
        double dz = crimePos.getZ() - playerZ;
        double distance = Math.sqrt(dx * dx + dz * dz);

        // Hide arrow when player is close to the crime (within 30 blocks)
        if (distance < 30) {
            return;
        }

        // Angle from player to crime (in degrees, 0 = south, clockwise)
        double angleToTarget = Math.toDegrees(Math.atan2(-dx, dz));

        // Relative angle (taking player's facing direction into account)
        double relativeAngle = angleToTarget - playerYaw;
        relativeAngle = MathHelper.wrapDegrees(relativeAngle);

        // Arrow position - near top center of screen
        int centerX = screenWidth / 2;
        int centerY = 60;
        int arrowRadius = 50;

        // Calculate arrow tip position based on angle
        double angleRad = Math.toRadians(relativeAngle);
        int arrowTipX = centerX + (int)(Math.sin(angleRad) * arrowRadius);
        int arrowTipY = centerY + (int)(-Math.cos(angleRad) * arrowRadius);

        // Pulsing effect
        long time = System.currentTimeMillis();
        float pulse = 0.7f + 0.3f * (float)Math.sin(time * 0.005);

        // Red color with pulsing alpha
        int alpha = (int)(255 * pulse);
        int arrowColor = (alpha << 24) | 0xFF0000; // Red with pulsing alpha

        // Draw arrow shaft (thicker line)
        int shaftStartX = centerX + (int)(Math.sin(angleRad) * 20);
        int shaftStartY = centerY + (int)(-Math.cos(angleRad) * 20);

        // Draw shaft as multiple parallel lines for thickness
        for (int offset = -2; offset <= 2; offset++) {
            double perpAngle = angleRad + Math.PI / 2;
            int offsetX = (int)(Math.cos(perpAngle) * offset);
            int offsetY = (int)(Math.sin(perpAngle) * offset);

            drawLine(drawContext, shaftStartX + offsetX, shaftStartY + offsetY,
                    arrowTipX - (int)(Math.sin(angleRad) * 12) + offsetX,
                    arrowTipY + (int)(Math.cos(angleRad) * 12) + offsetY, arrowColor);
        }

        // Draw arrowhead (larger triangle)
        double perpAngle = angleRad + Math.PI / 2;
        int headSize = 15;

        // Triangle vertices
        int tipX = arrowTipX;
        int tipY = arrowTipY;
        int baseX = arrowTipX - (int)(Math.sin(angleRad) * headSize);
        int baseY = arrowTipY + (int)(Math.cos(angleRad) * headSize);
        int leftX = baseX + (int)(Math.cos(perpAngle) * headSize * 0.5);
        int leftY = baseY + (int)(Math.sin(perpAngle) * headSize * 0.5);
        int rightX = baseX - (int)(Math.cos(perpAngle) * headSize * 0.5);
        int rightY = baseY - (int)(Math.sin(perpAngle) * headSize * 0.5);

        // Fill the triangle
        fillTriangle(drawContext, tipX, tipY, leftX, leftY, rightX, rightY, arrowColor);

        // Draw "CRIME" text with distance and pulsing effect
        String text = "⚠ CRIME: " + (int)distance + "m";
        int textWidth = client.textRenderer.getWidth(text);
        int textColor = (alpha << 24) | 0xFFFF00; // Yellow with same pulsing alpha
        drawContext.drawText(client.textRenderer, text, centerX - textWidth / 2, centerY - 15, textColor, true);
    }

    private void drawLine(DrawContext drawContext, int x1, int y1, int x2, int y2, int color) {
        // Simple line drawing using Bresenham's algorithm
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            drawContext.fill(x1, y1, x1 + 1, y1 + 1, color);

            if (x1 == x2 && y1 == y2) break;

            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x1 += sx;
            }
            if (e2 < dx) {
                err += dx;
                y1 += sy;
            }
        }
    }

    private void fillTriangle(DrawContext drawContext, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
        // Simple triangle fill using scanline algorithm
        // Sort vertices by Y coordinate
        if (y1 > y2) { int t = y1; y1 = y2; y2 = t; t = x1; x1 = x2; x2 = t; }
        if (y1 > y3) { int t = y1; y1 = y3; y3 = t; t = x1; x1 = x3; x3 = t; }
        if (y2 > y3) { int t = y2; y2 = y3; y3 = t; t = x2; x2 = x3; x3 = t; }

        // Draw horizontal lines to fill the triangle
        for (int y = y1; y <= y3; y++) {
            float alpha1 = y1 != y3 ? (float)(y - y1) / (y3 - y1) : 1;
            int xa = x1 + (int)((x3 - x1) * alpha1);

            int xb;
            if (y < y2) {
                float alpha2 = y1 != y2 ? (float)(y - y1) / (y2 - y1) : 1;
                xb = x1 + (int)((x2 - x1) * alpha2);
            } else {
                float alpha2 = y2 != y3 ? (float)(y - y2) / (y3 - y2) : 1;
                xb = x2 + (int)((x3 - x2) * alpha2);
            }

            int startX = Math.min(xa, xb);
            int endX = Math.max(xa, xb);
            drawContext.fill(startX, y, endX + 1, y + 1, color);
        }
    }

    public static void register() {
        HudRenderCallback.EVENT.register(new WantedLevelHud());
    }
}
