package com.batman.mod;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class WantedLevelManager {
    private static final Map<UUID, Integer> wantedLevels = new HashMap<>();
    private static final Map<UUID, Integer> cooldownTimers = new HashMap<>();
    private static final int MAX_WANTED_LEVEL = 5;
    private static final int COOLDOWN_TICKS = 1200; // 1 minute to decrease wanted level
    private static final Random random = new Random();

    // Police spawned per wanted level
    private static final int[] POLICE_PER_LEVEL = {0, 2, 3, 4, 5, 7};

    public static void onPoliceHit(ServerWorld world, PlayerEntity player) {
        if (player == null) return;

        UUID playerId = player.getUuid();
        int currentLevel = wantedLevels.getOrDefault(playerId, 0);
        int newLevel = Math.min(currentLevel + 1, MAX_WANTED_LEVEL);

        setWantedLevel(world, player, newLevel);

        // Spawn reinforcement police
        spawnReinforcementPolice(world, player, 2);
    }

    public static void onPoliceKilled(ServerWorld world, PlayerEntity player) {
        if (player == null) return;

        UUID playerId = player.getUuid();
        int currentLevel = wantedLevels.getOrDefault(playerId, 0);
        int newLevel = Math.min(currentLevel + 2, MAX_WANTED_LEVEL);

        setWantedLevel(world, player, newLevel);

        // Spawn more reinforcement police for killing
        spawnReinforcementPolice(world, player, 3);
    }

    private static void setWantedLevel(ServerWorld world, PlayerEntity player, int level) {
        UUID playerId = player.getUuid();
        wantedLevels.put(playerId, level);
        cooldownTimers.put(playerId, 0); // Reset cooldown

        // Send packet to client to update HUD
        if (player instanceof ServerPlayerEntity serverPlayer) {
            WantedLevelPacket.sendToPlayer(serverPlayer, level);
        }
    }

    private static final int CELL_SIZE = 25; // From GothamChunkGenerator
    private static final int STREET_WIDTH = 5;
    private static final int SPAWN_Y = 65; // Street surface is at 63-64, entities spawn on top

    private static void spawnReinforcementPolice(ServerWorld world, PlayerEntity player, int count) {
        for (int i = 0; i < count; i++) {
            BlockPos streetPos = findNearbyStreetPosition(world, player.getBlockPos(), 15 + random.nextInt(20));
            if (streetPos != null) {
                PoliceEntity police = BatmanMod.POLICE_ENTITY.create(world);
                if (police != null) {
                    police.refreshPositionAndAngles(
                        streetPos.getX() + 0.5,
                        streetPos.getY(),
                        streetPos.getZ() + 0.5,
                        random.nextFloat() * 360, 0
                    );
                    world.spawnEntity(police);
                }
            }
        }
    }

    private static BlockPos findNearbyStreetPosition(ServerWorld world, BlockPos center, int maxDistance) {
        // Try to find a street position near the center
        for (int attempt = 0; attempt < 20; attempt++) {
            int offsetX = random.nextInt(maxDistance * 2) - maxDistance;
            int offsetZ = random.nextInt(maxDistance * 2) - maxDistance;

            // Ensure minimum distance
            if (Math.abs(offsetX) < 10) offsetX = offsetX < 0 ? -15 : 15;
            if (Math.abs(offsetZ) < 10) offsetZ = offsetZ < 0 ? -15 : 15;

            int worldX = center.getX() + offsetX;
            int worldZ = center.getZ() + offsetZ;

            // Check if this is a street position
            if (isStreetPosition(worldX, worldZ)) {
                return new BlockPos(worldX, SPAWN_Y, worldZ);
            }

            // Snap to nearest street
            BlockPos snapped = snapToStreet(worldX, worldZ);
            if (snapped != null) {
                return snapped;
            }
        }
        return null;
    }

    private static boolean isStreetPosition(int worldX, int worldZ) {
        // Skip Wayne Tower area
        if (Math.abs(worldX) < 25 && Math.abs(worldZ) < 25) {
            return false;
        }

        int inCellX = Math.floorMod(worldX, CELL_SIZE);
        int inCellZ = Math.floorMod(worldZ, CELL_SIZE);
        return inCellX < STREET_WIDTH || inCellZ < STREET_WIDTH;
    }

    private static BlockPos snapToStreet(int worldX, int worldZ) {
        // Snap to the nearest street intersection
        int cellX = Math.floorDiv(worldX, CELL_SIZE);
        int cellZ = Math.floorDiv(worldZ, CELL_SIZE);

        // Street position is at the start of each cell
        int streetX = cellX * CELL_SIZE + 2; // Center of street
        int streetZ = cellZ * CELL_SIZE + 2;

        // Skip Wayne Tower
        if (Math.abs(streetX) < 25 && Math.abs(streetZ) < 25) {
            streetX = streetX < 0 ? -30 : 30;
        }

        return new BlockPos(streetX, SPAWN_Y, streetZ);
    }

    public static void tick(ServerWorld world) {
        // Only run in Gotham
        if (!world.getRegistryKey().equals(BatmanMod.GOTHAM_WORLD_KEY)) {
            return;
        }

        // Update cooldowns and decrease wanted levels
        for (ServerPlayerEntity player : world.getPlayers()) {
            UUID playerId = player.getUuid();
            int currentLevel = wantedLevels.getOrDefault(playerId, 0);

            if (currentLevel > 0) {
                int cooldown = cooldownTimers.getOrDefault(playerId, 0);
                cooldown++;

                if (cooldown >= COOLDOWN_TICKS) {
                    // Decrease wanted level
                    int newLevel = currentLevel - 1;
                    wantedLevels.put(playerId, newLevel);
                    cooldownTimers.put(playerId, 0);

                    // Send packet to client to update HUD
                    WantedLevelPacket.sendToPlayer(player, newLevel);
                } else {
                    cooldownTimers.put(playerId, cooldown);
                }
            }
        }
    }

    public static int getWantedLevel(PlayerEntity player) {
        if (player == null) return 0;
        return wantedLevels.getOrDefault(player.getUuid(), 0);
    }

    public static void clearWantedLevel(PlayerEntity player) {
        if (player == null) return;
        wantedLevels.remove(player.getUuid());
        cooldownTimers.remove(player.getUuid());

        // Send packet to client to update HUD
        if (player instanceof ServerPlayerEntity serverPlayer) {
            WantedLevelPacket.sendToPlayer(serverPlayer, 0);
        }
    }
}
