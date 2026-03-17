package com.batman.mod;

import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CrimeEventManager {
    private static final List<CrimeEvent> activeEvents = new ArrayList<>();
    private static int tickCounter = 0;
    private static int patrolSpawnCounter = 0;
    private static final int SPAWN_INTERVAL = 6000; // Check every 5 minutes (6000 ticks)
    private static final int PATROL_SPAWN_INTERVAL = 200; // Spawn patrol police every 10 seconds
    private static final int EVENT_DURATION = 12000; // Events last 10 minutes
    private static final Random random = new Random();

    public static void tick(ServerWorld world) {
        // Only run in Gotham dimension
        if (!world.getRegistryKey().equals(BatmanMod.GOTHAM_WORLD_KEY)) {
            return;
        }

        tickCounter++;
        patrolSpawnCounter++;

        // Update wanted level manager
        WantedLevelManager.tick(world);

        // Update existing events
        List<CrimeEvent> toRemove = new ArrayList<>();
        for (CrimeEvent event : activeEvents) {
            event.tick();
            if (event.isResolved() || event.getDuration() > EVENT_DURATION) {
                // Deactivate bat signal
                deactivateBatSignal(world, event.getBatSignalPos());
                // Broadcast crime removal to clients
                CrimeLocationPacket.broadcastToAll(world, event.getCrimePos(), false);
                toRemove.add(event);
            }
        }
        activeEvents.removeAll(toRemove);

        // Spawn new crime events periodically
        if (tickCounter >= SPAWN_INTERVAL && activeEvents.size() < 3) {
            tickCounter = 0;
            spawnCrimeEvent(world);
        }

        // Spawn patrol police around players
        if (patrolSpawnCounter >= PATROL_SPAWN_INTERVAL) {
            patrolSpawnCounter = 0;
            spawnPatrolPolice(world);
        }
    }

    private static final int CELL_SIZE = 25; // From GothamChunkGenerator
    private static final int STREET_WIDTH = 5;
    private static final int SPAWN_Y = 65; // Street surface is at 63-64, entities spawn on top

    private static void spawnPatrolPolice(ServerWorld world) {
        // Spawn patrol police near each player, but not too close
        for (var player : world.getPlayers()) {
            // Random chance to spawn patrol (70%)
            if (random.nextFloat() > 0.7f) continue;

            // Count existing police near player (don't overspawn)
            long nearbyPolice = world.getEntitiesByType(BatmanMod.POLICE_ENTITY,
                player.getBoundingBox().expand(60), e -> true).size();
            if (nearbyPolice >= 15) continue;

            // Find a street position to spawn
            BlockPos streetPos = findStreetPosition(world, player.getBlockX(), player.getBlockZ());
            if (streetPos == null) continue;

            // Spawn 2-3 patrol police together
            int patrolSize = 2 + random.nextInt(2);
            for (int i = 0; i < patrolSize; i++) {
                PoliceEntity police = BatmanMod.POLICE_ENTITY.create(world);
                if (police != null) {
                    int offsetX = (i % 2) * 2;
                    int offsetZ = (i / 2) * 2;
                    police.refreshPositionAndAngles(streetPos.getX() + 0.5 + offsetX, streetPos.getY(), streetPos.getZ() + 0.5 + offsetZ, random.nextFloat() * 360, 0);
                    world.spawnEntity(police);
                }
            }
        }
    }

    private static BlockPos findStreetPosition(ServerWorld world, int playerX, int playerZ) {
        // Try to find a street position at a reasonable distance from player
        for (int attempt = 0; attempt < 15; attempt++) {
            int distance = 25 + random.nextInt(40); // 25-65 blocks away
            double angle = random.nextDouble() * Math.PI * 2;

            int targetX = playerX + (int)(Math.cos(angle) * distance);
            int targetZ = playerZ + (int)(Math.sin(angle) * distance);

            // Skip Wayne Tower area
            if (Math.abs(targetX) < 25 && Math.abs(targetZ) < 25) {
                continue;
            }

            // Snap to street grid
            int cellX = Math.floorDiv(targetX, CELL_SIZE);
            int cellZ = Math.floorDiv(targetZ, CELL_SIZE);

            // Position in the middle of the street
            int streetX = cellX * CELL_SIZE + 2;
            int streetZ = cellZ * CELL_SIZE + 2;

            // Skip if still in Wayne Tower
            if (Math.abs(streetX) < 25 && Math.abs(streetZ) < 25) {
                continue;
            }

            return new BlockPos(streetX, SPAWN_Y, streetZ);
        }
        return null;
    }

    public static boolean triggerCrimeEvent(ServerWorld world) {
        if (activeEvents.size() >= 3) {
            return false; // Too many active events
        }
        spawnCrimeEvent(world);
        return true;
    }

    private static void spawnCrimeEvent(ServerWorld world) {
        // Find a random location in the city (away from Wayne Tower center)
        int range = 150;
        int x = random.nextInt(range * 2) - range;
        int z = random.nextInt(range * 2) - range;

        // Skip if too close to Wayne Tower
        if (Math.abs(x) < 30 && Math.abs(z) < 30) {
            x += (x > 0 ? 50 : -50);
        }

        // Snap to street grid for better spawning
        int cellX = Math.floorDiv(x, CELL_SIZE);
        int cellZ = Math.floorDiv(z, CELL_SIZE);
        x = cellX * CELL_SIZE + 2; // Center of street
        z = cellZ * CELL_SIZE + 2;

        // Find ground level - streets surface is at y=63-64, entities spawn on top
        int y = SPAWN_Y;
        BlockPos crimePos = new BlockPos(x, y, z);

        // Place bat signal on nearby building rooftop
        BlockPos signalPos = findBatSignalPosition(world, crimePos);
        if (signalPos != null) {
            // Place and activate bat signal
            world.setBlockState(signalPos, BatmanMod.BAT_SIGNAL_BLOCK.getDefaultState().with(BatSignalBlock.ACTIVE, true));
            BatSignalRenderer.addSignal(signalPos);

            // Spawn police and criminals AT STREET LEVEL where crime is happening
            CrimeEvent event = new CrimeEvent(crimePos, signalPos);

            int numCriminals = 6 + random.nextInt(4); // 6-9 criminals
            int numPolice = 3 + random.nextInt(2); // 3-4 police to fight criminals

            for (int i = 0; i < numCriminals; i++) {
                spawnCriminal(world, crimePos, i);
            }

            for (int i = 0; i < numPolice; i++) {
                spawnPolice(world, crimePos, i);
            }

            activeEvents.add(event);

            // Notify all players about the crime and sync location to client
            for (var player : world.getPlayers()) {
                player.sendMessage(Text.literal("CRIME IN PROGRESS at X:" + crimePos.getX() + " Z:" + crimePos.getZ() + " - Look for the Bat Signal!")
                    .formatted(Formatting.RED, Formatting.BOLD), false);
            }

            // Broadcast crime location to all clients for HUD indicator
            CrimeLocationPacket.broadcastToAll(world, crimePos, true);

            // Log the crime location for debugging
            BatmanMod.LOGGER.info("Crime event spawned at street level: " + crimePos + ", bat signal at: " + signalPos);
            BatmanMod.LOGGER.info("Spawned " + numCriminals + " criminals and " + numPolice + " police");
        }
    }

    private static BlockPos findBatSignalPosition(ServerWorld world, BlockPos crimePos) {
        // Find a rooftop nearby for the bat signal
        for (int dx = -15; dx <= 15; dx += 5) {
            for (int dz = -15; dz <= 15; dz += 5) {
                for (int dy = 30; dy <= 80; dy += 5) {
                    BlockPos checkPos = crimePos.add(dx, dy, dz);
                    if (world.isAir(checkPos) && !world.isAir(checkPos.down())) {
                        return checkPos;
                    }
                }
            }
        }
        // Fallback - just place it above crime location
        return crimePos.up(50);
    }

    private static void spawnCriminal(ServerWorld world, BlockPos center, int index) {
        int offsetX = (index % 3 - 1) * 3;
        int offsetZ = (index / 3 - 1) * 3;
        BlockPos spawnPos = center.add(offsetX, 0, offsetZ);

        CriminalEntity criminal = BatmanMod.CRIMINAL_ENTITY.create(world);
        if (criminal != null) {
            criminal.refreshPositionAndAngles(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, random.nextFloat() * 360, 0);
            world.spawnEntity(criminal);
            BatmanMod.LOGGER.info("Spawned criminal at " + spawnPos);
        } else {
            BatmanMod.LOGGER.error("Failed to create criminal entity!");
        }
    }

    private static void spawnPolice(ServerWorld world, BlockPos center, int index) {
        // Spawn police closer to criminals so they engage immediately
        int offsetX = (index % 3 - 1) * 4 + 6;  // 2, 6, 10 on X
        int offsetZ = (index / 3) * 4 - 2;       // Slightly offset on Z
        BlockPos spawnPos = center.add(offsetX, 0, offsetZ);

        PoliceEntity police = BatmanMod.POLICE_ENTITY.create(world);
        if (police != null) {
            police.refreshPositionAndAngles(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, random.nextFloat() * 360, 0);
            world.spawnEntity(police);
            BatmanMod.LOGGER.info("Spawned police at " + spawnPos);
        } else {
            BatmanMod.LOGGER.error("Failed to create police entity!");
        }
    }

    private static void deactivateBatSignal(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BatSignalBlock) {
            world.setBlockState(pos, state.with(BatSignalBlock.ACTIVE, false));
            BatSignalRenderer.removeSignal(pos);
        }
    }

    public static List<CrimeEvent> getActiveEvents() {
        return new ArrayList<>(activeEvents);
    }

    public static void clearAllEvents(ServerWorld world) {
        // Deactivate all bat signals and clear events
        for (CrimeEvent event : activeEvents) {
            deactivateBatSignal(world, event.getBatSignalPos());
            CrimeLocationPacket.broadcastToAll(world, event.getCrimePos(), false);
        }
        activeEvents.clear();
        tickCounter = 0;
        patrolSpawnCounter = 0;
        BatmanMod.LOGGER.info("Cleared all crime events");
    }

    public static class CrimeEvent {
        private final BlockPos crimePos;
        private final BlockPos batSignalPos;
        private int duration = 0;
        private boolean resolved = false;

        public CrimeEvent(BlockPos crimePos, BlockPos batSignalPos) {
            this.crimePos = crimePos;
            this.batSignalPos = batSignalPos;
        }

        public void tick() {
            duration++;
        }

        public BlockPos getCrimePos() {
            return crimePos;
        }

        public BlockPos getBatSignalPos() {
            return batSignalPos;
        }

        public int getDuration() {
            return duration;
        }

        public boolean isResolved() {
            return resolved;
        }

        public void setResolved(boolean resolved) {
            this.resolved = resolved;
        }
    }
}
