package com.batman.mod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.FixedBiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

public class GothamChunkGenerator extends ChunkGenerator {
    public static final MapCodec<GothamChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            RegistryOps.getEntryCodec(BiomeKeys.PLAINS)
        ).apply(instance, instance.stable(GothamChunkGenerator::new))
    );

    private static final int STREET_WIDTH = 5;
    private static final int BLOCK_SIZE = 20;
    private static final int CELL_SIZE = BLOCK_SIZE + STREET_WIDTH;
    private static final int BASE_Y = 64;

    public GothamChunkGenerator(RegistryEntry<Biome> biome) {
        super(new FixedBiomeSource(biome));
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }

    @Override
    public void carve(ChunkRegion chunkRegion, long seed, NoiseConfig noiseConfig, BiomeAccess biomeAccess, StructureAccessor structureAccessor, Chunk chunk, GenerationStep.Carver carverStep) {
    }

    @Override
    public void buildSurface(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk) {
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;

        Random random = new Random((long) chunkX * 341873128712L + (long) chunkZ * 132897987541L);

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = chunkX * 16 + x;
                int worldZ = chunkZ * 16 + z;

                generateColumn(chunk, worldX, worldZ, random);
            }
        }
    }

    private void generateColumn(Chunk chunk, int worldX, int worldZ, Random random) {
        int localX = worldX & 15;
        int localZ = worldZ & 15;

        // Bedrock and stone foundation
        for (int y = 0; y < BASE_Y - 10; y++) {
            if (y == 0) {
                chunk.setBlockState(new BlockPos(localX, y, localZ), Blocks.BEDROCK.getDefaultState(), false);
            } else {
                chunk.setBlockState(new BlockPos(localX, y, localZ), Blocks.STONE.getDefaultState(), false);
            }
        }

        // Wayne Tower takes FULL priority - check actual footprint first (40x40 centered at 0,0)
        int wayneTowerHalf = 20;
        boolean isInWayneTower = worldX >= -wayneTowerHalf && worldX < wayneTowerHalf &&
                                  worldZ >= -wayneTowerHalf && worldZ < wayneTowerHalf;

        if (isInWayneTower) {
            generateWayneTowerColumn(chunk, localX, localZ, worldX, worldZ);
            return;
        }

        // Determine what's at this position for normal city grid
        int cellX = Math.floorDiv(worldX, CELL_SIZE);
        int cellZ = Math.floorDiv(worldZ, CELL_SIZE);
        int inCellX = Math.floorMod(worldX, CELL_SIZE);
        int inCellZ = Math.floorMod(worldZ, CELL_SIZE);

        boolean isStreetX = inCellX < STREET_WIDTH;
        boolean isStreetZ = inCellZ < STREET_WIDTH;
        boolean isStreet = isStreetX || isStreetZ;

        if (isStreet) {
            generateStreetColumn(chunk, localX, localZ, inCellX, inCellZ, isStreetX, isStreetZ);
        } else {
            // Building
            int buildingHeight = getBuildingHeight(cellX, cellZ);
            int buildingType = getBuildingType(cellX, cellZ);
            generateBuildingColumn(chunk, localX, localZ, inCellX - STREET_WIDTH, inCellZ - STREET_WIDTH, buildingHeight, buildingType, cellX, cellZ);
        }
    }

    private int getBuildingHeight(int cellX, int cellZ) {
        // Use cell position as seed for consistent height
        Random r = new Random(cellX * 73856093L ^ cellZ * 19349663L);
        return 30 + r.nextInt(50);
    }

    private int getBuildingType(int cellX, int cellZ) {
        Random r = new Random(cellX * 83492791L ^ cellZ * 47582917L);
        return r.nextInt(13); // 13 different building types
    }

    private void generateWayneTowerColumn(Chunk chunk, int localX, int localZ, int worldX, int worldZ) {
        // Wayne Tower centered at 0,0
        int towerHeight = 280;

        int dx = worldX;
        int dz = worldZ;

        // Ground plaza
        for (int y = BASE_Y - 10; y < BASE_Y; y++) {
            chunk.setBlockState(new BlockPos(localX, y, localZ), Blocks.STONE.getDefaultState(), false);
        }
        chunk.setBlockState(new BlockPos(localX, BASE_Y - 1, localZ), Blocks.POLISHED_BLACKSTONE.getDefaultState(), false);

        // Build tower with setbacks - sizes centered at 0,0
        for (int y = 0; y < towerHeight; y++) {
            int currentSize;
            if (y < 60) currentSize = 40;
            else if (y < 120) currentSize = 34;
            else if (y < 180) currentSize = 28;
            else if (y < 230) currentSize = 22;
            else currentSize = 16;

            int halfSize = currentSize / 2;

            // Check if this column is within the tower at this height
            if (dx >= -halfSize && dx < halfSize && dz >= -halfSize && dz < halfSize) {
                boolean isNorthEdge = dz == -halfSize;
                boolean isSouthEdge = dz == halfSize - 1;
                boolean isWestEdge = dx == -halfSize;
                boolean isEastEdge = dx == halfSize - 1;
                boolean isEdge = isNorthEdge || isSouthEdge || isWestEdge || isEastEdge;
                boolean isCorner = (isWestEdge || isEastEdge) && (isNorthEdge || isSouthEdge);

                BlockState block;
                if (isCorner) {
                    block = Blocks.POLISHED_BLACKSTONE.getDefaultState();
                } else if (isEdge) {
                    // Check if this should be part of "TOWER" text (on south face, at specific height)
                    if (isSouthEdge && y >= 100 && y < 115 && isPartOfTowerText(dx, y - 100)) {
                        block = Blocks.GOLD_BLOCK.getDefaultState();
                    } else if (y % 4 == 1 || y % 4 == 2) {
                        block = Blocks.CYAN_STAINED_GLASS.getDefaultState();
                    } else {
                        block = Blocks.BLACK_CONCRETE.getDefaultState();
                    }
                } else {
                    block = Blocks.AIR.getDefaultState();
                }
                chunk.setBlockState(new BlockPos(localX, BASE_Y + y, localZ), block, false);

                // Roof at each setback level
                if (y == 59 || y == 119 || y == 179 || y == 229) {
                    // Check if this position would be outside the next level's footprint
                    int nextSize = (y == 59) ? 34 : (y == 119) ? 28 : (y == 179) ? 22 : 16;
                    int nextHalf = nextSize / 2;
                    if (dx < -nextHalf || dx >= nextHalf || dz < -nextHalf || dz >= nextHalf) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + y + 1, localZ), Blocks.POLISHED_BLACKSTONE.getDefaultState(), false);
                    }
                }
            }
        }

        // Roof at top
        int topHalf = 8;
        if (dx >= -topHalf && dx < topHalf && dz >= -topHalf && dz < topHalf) {
            chunk.setBlockState(new BlockPos(localX, BASE_Y + towerHeight, localZ), Blocks.POLISHED_BLACKSTONE.getDefaultState(), false);
        }

        // Spire
        if (dx >= -2 && dx <= 2 && dz >= -2 && dz <= 2) {
            for (int s = 0; s < 60; s++) {
                int spireSize = 3 - s / 20;
                if (spireSize < 1) spireSize = 1;
                if (Math.abs(dx) <= spireSize && Math.abs(dz) <= spireSize) {
                    chunk.setBlockState(new BlockPos(localX, BASE_Y + towerHeight + 1 + s, localZ), Blocks.IRON_BLOCK.getDefaultState(), false);
                }
            }
            if (dx == 0 && dz == 0) {
                chunk.setBlockState(new BlockPos(localX, BASE_Y + towerHeight + 62, localZ), Blocks.SEA_LANTERN.getDefaultState(), false);
            }
        }
    }

    // Check if a position should have gold block for "TOWER" text
    // dx is the x position relative to center, letterY is 0-14 (row in the letter pattern)
    private boolean isPartOfTowerText(int dx, int letterY) {
        // "TOWER" text, each letter is 3 wide, 1 space between, centered
        // Total width: 5 letters * 3 + 4 spaces = 19 blocks, centered at 0
        // So starts at dx = -9, ends at dx = 9

        int textX = dx + 9; // Convert to 0-18 range
        if (textX < 0 || textX > 18) return false;

        // Letter patterns (3 wide x 15 tall each, simplified block letters)
        // T: col 0-2, O: col 4-6, W: col 8-10, E: col 12-14, R: col 16-18
        int letterIndex = textX / 4; // Which letter (0-4)
        int col = textX % 4; // Column within letter space (0-3, where 3 is space)

        if (col == 3) return false; // Space between letters

        // Row 0 is bottom, row 14 is top
        int row = letterY;

        return switch (letterIndex) {
            case 0 -> isLetterT(col, row);
            case 1 -> isLetterO(col, row);
            case 2 -> isLetterW(col, row);
            case 3 -> isLetterE(col, row);
            case 4 -> isLetterR(col, row);
            default -> false;
        };
    }

    private boolean isLetterT(int col, int row) {
        // T: top bar at rows 12-14, stem in middle (col 1) for rows 0-11
        if (row >= 12) return true; // Top bar
        return col == 1; // Stem
    }

    private boolean isLetterO(int col, int row) {
        // O: left/right edges, top/bottom bars
        if (row <= 2 || row >= 12) return true; // Top and bottom bars
        return col == 0 || col == 2; // Left and right sides
    }

    private boolean isLetterW(int col, int row) {
        // W: two sides going down, meeting at bottom with middle peak
        if (col == 0 || col == 2) return true; // Left and right always
        if (col == 1 && row <= 4) return true; // Middle V bottom
        return false;
    }

    private boolean isLetterE(int col, int row) {
        // E: left edge, top/middle/bottom bars
        if (col == 0) return true; // Left edge
        if (row <= 2 || row >= 12 || (row >= 6 && row <= 8)) return true; // Top, middle, bottom bars
        return false;
    }

    private boolean isLetterR(int col, int row) {
        // R: left edge, top bar, middle bar, diagonal leg
        if (col == 0) return true; // Left edge
        if (row >= 12) return true; // Top bar
        if (row >= 6 && row <= 8) return col <= 1; // Middle bar (partial)
        if (col == 2 && row >= 9) return true; // Right side of top loop
        if (col == 2 && row < 6) return true; // Diagonal leg
        return false;
    }

    private void generateStreetColumn(Chunk chunk, int localX, int localZ, int inCellX, int inCellZ, boolean isStreetX, boolean isStreetZ) {
        // Foundation
        for (int y = BASE_Y - 10; y < BASE_Y - 1; y++) {
            chunk.setBlockState(new BlockPos(localX, y, localZ), Blocks.STONE.getDefaultState(), false);
        }

        boolean isSidewalk = (isStreetX && (inCellX <= 1 || inCellX >= STREET_WIDTH - 2)) ||
                            (isStreetZ && (inCellZ <= 1 || inCellZ >= STREET_WIDTH - 2));
        boolean isIntersection = isStreetX && isStreetZ;

        if (isSidewalk && !isIntersection) {
            chunk.setBlockState(new BlockPos(localX, BASE_Y - 1, localZ), Blocks.STONE_BRICKS.getDefaultState(), false);
            chunk.setBlockState(new BlockPos(localX, BASE_Y, localZ), Blocks.SMOOTH_STONE_SLAB.getDefaultState(), false);
        } else {
            // Road
            boolean isCenterLine = (isStreetX && inCellX == STREET_WIDTH / 2) || (isStreetZ && inCellZ == STREET_WIDTH / 2);
            if (isCenterLine) {
                chunk.setBlockState(new BlockPos(localX, BASE_Y - 1, localZ), Blocks.YELLOW_CONCRETE.getDefaultState(), false);
            } else {
                chunk.setBlockState(new BlockPos(localX, BASE_Y - 1, localZ), Blocks.GRAY_CONCRETE.getDefaultState(), false);
            }
        }

        // Street lights at corners
        if (inCellX == 1 && inCellZ == 1) {
            for (int h = 0; h < 4; h++) {
                chunk.setBlockState(new BlockPos(localX, BASE_Y + h, localZ), Blocks.IRON_BARS.getDefaultState(), false);
            }
            chunk.setBlockState(new BlockPos(localX, BASE_Y + 4, localZ), Blocks.LANTERN.getDefaultState(), false);
        }
    }

    private void generateBuildingColumn(Chunk chunk, int localX, int localZ, int bx, int bz, int height, int type, int cellX, int cellZ) {
        int buildingSize = BLOCK_SIZE - 2;

        // Foundation and plaza
        for (int y = BASE_Y - 10; y < BASE_Y - 1; y++) {
            chunk.setBlockState(new BlockPos(localX, y, localZ), Blocks.STONE.getDefaultState(), false);
        }
        chunk.setBlockState(new BlockPos(localX, BASE_Y - 1, localZ), Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), false);

        if (bx < 0 || bx >= buildingSize || bz < 0 || bz >= buildingSize) {
            return; // Outside building footprint
        }

        boolean isNorthEdge = bz == 0;
        boolean isSouthEdge = bz == buildingSize - 1;
        boolean isWestEdge = bx == 0;
        boolean isEastEdge = bx == buildingSize - 1;
        boolean isEdge = isNorthEdge || isSouthEdge || isWestEdge || isEastEdge;
        boolean isCorner = (isWestEdge || isEastEdge) && (isNorthEdge || isSouthEdge);

        // Stairwell in NW corner (bx 1-3, bz 1-3)
        boolean isStairwell = bx >= 1 && bx <= 3 && bz >= 1 && bz <= 3;

        // Fire escape on east side (bx == buildingSize-1, bz == 5 or 6)
        boolean isFireEscape = isEastEdge && (bz == 5 || bz == 6);

        BlockState wallBlock = getWallBlock(type);
        BlockState windowBlock = getWindowBlock(type);
        BlockState cornerBlock = getCornerBlock(type);

        for (int y = 0; y < height; y++) {
            int floorLevel = y % 4;
            BlockState block;

            if (isCorner) {
                block = cornerBlock;
            } else if (isEdge) {
                // Fire escape on east wall
                if (isFireEscape) {
                    if (floorLevel == 0) {
                        block = Blocks.IRON_BARS.getDefaultState(); // Platform
                    } else if (bz == 5) {
                        block = Blocks.LADDER.getDefaultState(); // Ladder
                    } else {
                        block = Blocks.IRON_BARS.getDefaultState(); // Railing
                    }
                } else if (floorLevel == 1 || floorLevel == 2) {
                    block = windowBlock;
                } else {
                    block = wallBlock;
                }
            } else if (isStairwell) {
                // Stairwell interior
                if (floorLevel == 0) {
                    // Floor
                    block = Blocks.SMOOTH_STONE.getDefaultState();
                } else if (bx == 2 && bz == 2) {
                    // Center - open shaft
                    block = Blocks.AIR.getDefaultState();
                } else if ((bx == 1 && floorLevel <= 2) || (bx == 3 && floorLevel >= 2)) {
                    // Stairs on alternating sides
                    block = Blocks.STONE_BRICK_STAIRS.getDefaultState();
                } else if (bx == 1 || bx == 3 || bz == 1 || bz == 3) {
                    // Stairwell walls
                    block = Blocks.STONE_BRICKS.getDefaultState();
                } else {
                    block = Blocks.AIR.getDefaultState();
                }
            } else {
                // Interior - floors every 4 blocks
                if (floorLevel == 0 && y > 0) {
                    block = Blocks.SMOOTH_STONE.getDefaultState(); // Floor
                } else {
                    block = Blocks.AIR.getDefaultState();
                }
            }
            chunk.setBlockState(new BlockPos(localX, BASE_Y + y, localZ), block, false);
        }

        // Ground floor entrance (door area on south side)
        if (isSouthEdge && bx >= 7 && bx <= 10) {
            chunk.setBlockState(new BlockPos(localX, BASE_Y, localZ), Blocks.AIR.getDefaultState(), false);
            chunk.setBlockState(new BlockPos(localX, BASE_Y + 1, localZ), Blocks.AIR.getDefaultState(), false);
            chunk.setBlockState(new BlockPos(localX, BASE_Y + 2, localZ), wallBlock, false);
        }

        // Base roof
        chunk.setBlockState(new BlockPos(localX, BASE_Y + height, localZ), wallBlock, false);

        // Different rooftop styles based on type
        generateRooftop(chunk, localX, localZ, bx, bz, height, type, buildingSize, wallBlock);
    }

    private void generateRooftop(Chunk chunk, int localX, int localZ, int bx, int bz, int height, int type, int buildingSize, BlockState wallBlock) {
        int centerX = buildingSize / 2;
        int centerZ = buildingSize / 2;
        int distFromCenter = Math.max(Math.abs(bx - centerX), Math.abs(bz - centerZ));

        switch (type) {
            case 0 -> { // Flat with helipad
                if (distFromCenter <= 3) {
                    chunk.setBlockState(new BlockPos(localX, BASE_Y + height, localZ), Blocks.YELLOW_CONCRETE.getDefaultState(), false);
                }
                if (bx == centerX && bz == centerZ) {
                    chunk.setBlockState(new BlockPos(localX, BASE_Y + height, localZ), Blocks.WHITE_CONCRETE.getDefaultState(), false);
                }
            }
            case 1 -> { // Antenna tower
                if (bx == centerX && bz == centerZ) {
                    for (int h = 1; h <= 15; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.IRON_BARS.getDefaultState(), false);
                    }
                    chunk.setBlockState(new BlockPos(localX, BASE_Y + height + 16, localZ), Blocks.REDSTONE_LAMP.getDefaultState(), false);
                }
            }
            case 2 -> { // Sloped roof
                int roofHeight = (buildingSize / 2) - distFromCenter;
                if (roofHeight > 0) {
                    for (int h = 1; h <= roofHeight; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.BRICKS.getDefaultState(), false);
                    }
                }
            }
            case 3 -> { // Water tower
                if (distFromCenter <= 2 && distFromCenter >= 1) {
                    for (int h = 1; h <= 6; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.OAK_PLANKS.getDefaultState(), false);
                    }
                }
                if (distFromCenter == 0) {
                    chunk.setBlockState(new BlockPos(localX, BASE_Y + height + 1, localZ), Blocks.OAK_FENCE.getDefaultState(), false);
                }
            }
            case 4 -> { // AC units
                if ((bx % 4 == 1 || bx % 4 == 2) && (bz % 4 == 1 || bz % 4 == 2)) {
                    chunk.setBlockState(new BlockPos(localX, BASE_Y + height + 1, localZ), Blocks.IRON_BLOCK.getDefaultState(), false);
                }
            }
            case 5 -> { // Art deco crown
                if (distFromCenter <= 3) {
                    for (int h = 1; h <= 4 - distFromCenter; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.GOLD_BLOCK.getDefaultState(), false);
                    }
                }
            }
            case 6 -> { // Gothic spires on corners
                boolean roofCorner = (bx <= 2 || bx >= buildingSize - 3) && (bz <= 2 || bz >= buildingSize - 3);
                if (roofCorner && distFromCenter >= buildingSize / 2 - 2) {
                    for (int h = 1; h <= 12; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.DEEPSLATE_BRICK_WALL.getDefaultState(), false);
                    }
                }
            }
            case 7 -> { // Dome
                int domeRadius = buildingSize / 2 - 2;
                double dist = Math.sqrt((bx - centerX) * (bx - centerX) + (bz - centerZ) * (bz - centerZ));
                if (dist <= domeRadius) {
                    int domeHeight = (int) Math.sqrt(domeRadius * domeRadius - dist * dist);
                    for (int h = 1; h <= domeHeight; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.SMOOTH_QUARTZ.getDefaultState(), false);
                    }
                }
            }
            case 8 -> { // Pyramid top
                int pyramidHeight = buildingSize / 2 - distFromCenter;
                if (pyramidHeight > 0) {
                    for (int h = 1; h <= pyramidHeight; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.COPPER_BLOCK.getDefaultState(), false);
                    }
                }
            }
            case 9 -> { // Greenhouse
                if (distFromCenter <= 4) {
                    for (int h = 1; h <= 4; h++) {
                        if (distFromCenter == 4 || h == 4) {
                            chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.GREEN_STAINED_GLASS.getDefaultState(), false);
                        }
                    }
                }
            }
            case 10 -> { // Radio tower
                if (bx == centerX && bz == centerZ) {
                    for (int h = 1; h <= 25; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.IRON_BARS.getDefaultState(), false);
                    }
                    chunk.setBlockState(new BlockPos(localX, BASE_Y + height + 26, localZ), Blocks.SEA_LANTERN.getDefaultState(), false);
                }
                // Support wires represented by bars
                if ((bx == centerX - 3 || bx == centerX + 3) && bz == centerZ) {
                    for (int h = 1; h <= 5; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.IRON_BARS.getDefaultState(), false);
                    }
                }
            }
            case 11 -> { // Penthouse
                if (distFromCenter <= 4) {
                    for (int h = 1; h <= 5; h++) {
                        boolean pentEdge = distFromCenter == 4;
                        if (pentEdge) {
                            if (h == 2 || h == 3) {
                                chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.BLUE_STAINED_GLASS.getDefaultState(), false);
                            } else {
                                chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.WHITE_CONCRETE.getDefaultState(), false);
                            }
                        }
                    }
                    // Penthouse roof
                    if (distFromCenter <= 4) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + 6, localZ), Blocks.WHITE_CONCRETE.getDefaultState(), false);
                    }
                }
            }
            case 12 -> { // Industrial chimney
                if (distFromCenter <= 1) {
                    for (int h = 1; h <= 10; h++) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + h, localZ), Blocks.BRICKS.getDefaultState(), false);
                    }
                    // Smoke effect with cobweb at top
                    if (bx == centerX && bz == centerZ) {
                        chunk.setBlockState(new BlockPos(localX, BASE_Y + height + 11, localZ), Blocks.COBWEB.getDefaultState(), false);
                    }
                }
            }
            default -> {} // Flat roof (default)
        }
    }

    private BlockState getWallBlock(int type) {
        return switch (type) {
            case 0 -> Blocks.SMOOTH_QUARTZ.getDefaultState();
            case 1 -> Blocks.POLISHED_ANDESITE.getDefaultState();
            case 2 -> Blocks.BRICKS.getDefaultState();
            case 3 -> Blocks.WHITE_CONCRETE.getDefaultState();
            case 4 -> Blocks.GRAY_CONCRETE.getDefaultState();
            case 5 -> Blocks.DARK_PRISMARINE.getDefaultState();
            case 6 -> Blocks.DEEPSLATE_BRICKS.getDefaultState();
            case 8 -> Blocks.SANDSTONE.getDefaultState();
            case 9 -> Blocks.CALCITE.getDefaultState();
            case 10 -> Blocks.IRON_BLOCK.getDefaultState();
            case 11 -> Blocks.QUARTZ_BLOCK.getDefaultState();
            case 12 -> Blocks.TERRACOTTA.getDefaultState();
            default -> Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
        };
    }

    private BlockState getWindowBlock(int type) {
        return switch (type) {
            case 0 -> Blocks.LIGHT_GRAY_STAINED_GLASS.getDefaultState();
            case 1 -> Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState();
            case 2 -> Blocks.BROWN_STAINED_GLASS.getDefaultState();
            case 3 -> Blocks.CYAN_STAINED_GLASS.getDefaultState();
            case 4 -> Blocks.GRAY_STAINED_GLASS.getDefaultState();
            case 5 -> Blocks.ORANGE_STAINED_GLASS.getDefaultState();
            case 6 -> Blocks.PURPLE_STAINED_GLASS.getDefaultState();
            case 8 -> Blocks.YELLOW_STAINED_GLASS.getDefaultState();
            case 9 -> Blocks.LIME_STAINED_GLASS.getDefaultState();
            case 10 -> Blocks.WHITE_STAINED_GLASS.getDefaultState();
            case 11 -> Blocks.BLUE_STAINED_GLASS.getDefaultState();
            case 12 -> Blocks.RED_STAINED_GLASS.getDefaultState();
            default -> Blocks.BLACK_STAINED_GLASS.getDefaultState();
        };
    }

    private BlockState getCornerBlock(int type) {
        return switch (type) {
            case 0, 1 -> Blocks.POLISHED_DIORITE.getDefaultState();
            case 2 -> Blocks.BRICKS.getDefaultState();
            case 5 -> Blocks.GOLD_BLOCK.getDefaultState();
            case 6 -> Blocks.DEEPSLATE_BRICK_WALL.getDefaultState();
            case 8 -> Blocks.CUT_SANDSTONE.getDefaultState();
            case 9 -> Blocks.CALCITE.getDefaultState();
            case 10 -> Blocks.IRON_BLOCK.getDefaultState();
            case 11 -> Blocks.CHISELED_QUARTZ_BLOCK.getDefaultState();
            case 12 -> Blocks.NETHER_BRICKS.getDefaultState();
            default -> Blocks.STONE_BRICKS.getDefaultState();
        };
    }

    @Override
    public void populateEntities(ChunkRegion region) {
        // Spawn villagers occasionally
        int chunkX = region.getCenterPos().x;
        int chunkZ = region.getCenterPos().z;
        Random random = new Random(chunkX * 341873128712L + chunkZ * 132897987541L + 12345);

        if (random.nextInt(5) == 0) {
            int x = chunkX * 16 + random.nextInt(16);
            int z = chunkZ * 16 + random.nextInt(16);
            // Spawn villager on street level
            // This is handled elsewhere for simplicity
        }
    }

    @Override
    public int getWorldHeight() {
        return 384;
    }

    @Override
    public CompletableFuture<Chunk> populateNoise(Blender blender, NoiseConfig noiseConfig, StructureAccessor structureAccessor, Chunk chunk) {
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getSeaLevel() {
        return 63;
    }

    @Override
    public int getMinimumY() {
        return 0;
    }

    @Override
    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noiseConfig) {
        return BASE_Y;
    }

    @Override
    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noiseConfig) {
        BlockState[] states = new BlockState[world.getHeight()];
        for (int i = 0; i < states.length; i++) {
            if (i < BASE_Y) {
                states[i] = Blocks.STONE.getDefaultState();
            } else {
                states[i] = Blocks.AIR.getDefaultState();
            }
        }
        return new VerticalBlockSample(world.getBottomY(), states);
    }

    @Override
    public void getDebugHudText(List<String> text, NoiseConfig noiseConfig, BlockPos pos) {
        text.add("Gotham City");
    }
}
