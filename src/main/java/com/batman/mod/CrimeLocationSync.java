package com.batman.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-side tracking of crime locations for the HUD indicator.
 * Directly managed - locations added when crime spawns, removed when resolved.
 */
public class CrimeLocationSync {
    private static final List<BlockPos> crimeLocations = new ArrayList<>();

    /**
     * Called each client tick - no longer doing heavy scanning
     */
    public static void tick() {
        // No heavy scanning needed - we receive locations directly
    }

    /**
     * Get the nearest crime location to the player
     */
    public static BlockPos getNearestCrime() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || crimeLocations.isEmpty()) return null;

        BlockPos playerPos = client.player.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (BlockPos crime : new ArrayList<>(crimeLocations)) {
            double dist = playerPos.getSquaredDistance(crime);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = crime;
            }
        }

        return nearest;
    }

    /**
     * Add a crime location directly
     */
    public static void addCrime(BlockPos pos) {
        if (!crimeLocations.contains(pos)) {
            crimeLocations.add(pos.toImmutable());
        }
    }

    /**
     * Remove a crime location (when crime is resolved)
     */
    public static void removeCrime(BlockPos pos) {
        crimeLocations.remove(pos);
    }

    /**
     * Clear all crime locations
     */
    public static void clear() {
        crimeLocations.clear();
    }

    /**
     * Get all crime locations (for debugging)
     */
    public static List<BlockPos> getAllCrimes() {
        return new ArrayList<>(crimeLocations);
    }
}
