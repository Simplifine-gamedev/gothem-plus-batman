package com.batman.mod;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import java.util.Random;

public class GothamCityGenerator {
    private static final Random random = new Random();

    public static void generateCity(ServerWorld world, BlockPos center, int radius) {
        int blockSize = 18;
        int streetWidth = 5;
        int baseY = center.getY();

        // First: Create the massive central Wayne Tower
        createWayneTower(world, center.getX() - 10, baseY, center.getZ() - 10, 20);

        for (int bx = -radius; bx <= radius; bx++) {
            for (int bz = -radius; bz <= radius; bz++) {
                // Skip center block where Wayne Tower is
                if (bx >= -1 && bx <= 1 && bz >= -1 && bz <= 1) continue;

                int startX = center.getX() + bx * (blockSize + streetWidth);
                int startZ = center.getZ() + bz * (blockSize + streetWidth);

                // First: fill entire block area with ground (prevents gaps)
                fillBlockGround(world, startX - streetWidth, startZ - streetWidth, blockSize + streetWidth * 2, blockSize + streetWidth * 2, baseY);

                // Streets
                createStreet(world, startX - streetWidth, startZ - streetWidth, blockSize + streetWidth * 2, streetWidth, baseY);
                createStreet(world, startX - streetWidth, startZ - streetWidth, streetWidth, blockSize + streetWidth * 2, baseY);

                // Pick random building type (now 10 types)
                int buildingType = random.nextInt(10);
                int height = 25 + random.nextInt(55);

                switch (buildingType) {
                    case 0 -> createEmpireStateStyle(world, startX, baseY, startZ, blockSize - 2, height);
                    case 1 -> createChryslerStyle(world, startX, baseY, startZ, blockSize - 2, height);
                    case 2 -> createFlatironStyle(world, startX, baseY, startZ, blockSize - 2, height);
                    case 3 -> createModernGlassTower(world, startX, baseY, startZ, blockSize - 2, height);
                    case 4 -> createBrutalistTower(world, startX, baseY, startZ, blockSize - 2, height);
                    case 5 -> createArtDecoTower(world, startX, baseY, startZ, blockSize - 2, height);
                    case 6 -> createPantheonStyle(world, startX, baseY, startZ, blockSize - 2);
                    case 7 -> createTwinTowers(world, startX, baseY, startZ, blockSize - 2, height);
                    case 8 -> createCylindricalTower(world, startX, baseY, startZ, blockSize - 2, height);
                    default -> createGothicTower(world, startX, baseY, startZ, blockSize - 2, height);
                }

                // Spawn more civilians
                for (int c = 0; c < 2; c++) {
                    if (random.nextInt(2) == 0) {
                        int offsetX = random.nextInt(streetWidth) - streetWidth / 2;
                        int offsetZ = random.nextInt(streetWidth) - streetWidth / 2;
                        spawnCivilian(world, startX + offsetX, baseY, startZ + offsetZ);
                    }
                }
            }
        }
    }

    private static void fillBlockGround(ServerWorld world, int x, int z, int width, int depth, int y) {
        // Fill entire block area with solid ground to prevent gaps
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                // Foundation layers
                for (int fy = -10; fy < 0; fy++) {
                    world.setBlockState(new BlockPos(x + dx, y + fy, z + dz), Blocks.STONE.getDefaultState(), 2);
                }
                // Surface - concrete plaza around buildings
                world.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), 2);
            }
        }
    }

    private static void createStreet(ServerWorld world, int x, int z, int width, int depth, int y) {
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                // Clear air above street
                for (int cy = 0; cy < 120; cy++) {
                    world.setBlockState(new BlockPos(x + dx, y + cy, z + dz), Blocks.AIR.getDefaultState(), 2);
                }

                // Foundation under street (solid ground)
                for (int fy = -10; fy < -1; fy++) {
                    world.setBlockState(new BlockPos(x + dx, y + fy, z + dz), Blocks.STONE.getDefaultState(), 2);
                }

                // Sidewalks on edges (raised by 1 block)
                boolean isSidewalk = dx <= 1 || dx >= width - 2 || dz <= 1 || dz >= depth - 2;

                if (isSidewalk) {
                    // Sidewalk surface (raised)
                    world.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE_BRICKS.getDefaultState(), 2);
                    world.setBlockState(new BlockPos(x + dx, y, z + dz), Blocks.SMOOTH_STONE_SLAB.getDefaultState(), 2);
                } else {
                    // Road surface
                    world.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.GRAY_CONCRETE.getDefaultState(), 2);

                    // Yellow center line
                    if ((dx == width / 2 || dz == depth / 2)) {
                        world.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
                    }
                }

                // Street lights on sidewalk corners
                if ((dx == 1 || dx == width - 2) && (dz == 1 || dz == depth - 2)) {
                    for (int h = 1; h < 5; h++) {
                        world.setBlockState(new BlockPos(x + dx, y + h, z + dz), Blocks.IRON_BARS.getDefaultState(), 2);
                    }
                    world.setBlockState(new BlockPos(x + dx, y + 5, z + dz), Blocks.LANTERN.getDefaultState(), 2);
                }
            }
        }
    }

    // Pantheon - classical columns with dome
    private static void createPantheonStyle(ServerWorld world, int x, int y, int z, int size) {
        int height = 20;

        // Base platform
        for (int dx = -2; dx < size + 2; dx++) {
            for (int dz = -2; dz < size + 2; dz++) {
                world.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.SMOOTH_QUARTZ.getDefaultState(), 2);
                world.setBlockState(new BlockPos(x + dx, y, z + dz), Blocks.QUARTZ_BLOCK.getDefaultState(), 2);
            }
        }

        // Columns around perimeter
        for (int dx = 0; dx < size; dx += 3) {
            for (int cy = 1; cy < height - 3; cy++) {
                world.setBlockState(new BlockPos(x + dx, y + cy, z), Blocks.QUARTZ_PILLAR.getDefaultState(), 2);
                world.setBlockState(new BlockPos(x + dx, y + cy, z + size - 1), Blocks.QUARTZ_PILLAR.getDefaultState(), 2);
            }
        }
        for (int dz = 0; dz < size; dz += 3) {
            for (int cy = 1; cy < height - 3; cy++) {
                world.setBlockState(new BlockPos(x, y + cy, z + dz), Blocks.QUARTZ_PILLAR.getDefaultState(), 2);
                world.setBlockState(new BlockPos(x + size - 1, y + cy, z + dz), Blocks.QUARTZ_PILLAR.getDefaultState(), 2);
            }
        }

        // Entablature (top beam)
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + height - 3, z + dz), Blocks.CHISELED_QUARTZ_BLOCK.getDefaultState(), 2);
            }
        }

        // Dome
        int cx = x + size / 2;
        int cz = z + size / 2;
        int domeRadius = size / 2 - 1;
        for (int dy = 0; dy < domeRadius; dy++) {
            int layerRadius = (int) Math.sqrt(domeRadius * domeRadius - dy * dy);
            for (int dx = -layerRadius; dx <= layerRadius; dx++) {
                for (int dz = -layerRadius; dz <= layerRadius; dz++) {
                    if (dx * dx + dz * dz <= layerRadius * layerRadius) {
                        world.setBlockState(new BlockPos(cx + dx, y + height - 2 + dy, cz + dz), Blocks.SMOOTH_QUARTZ.getDefaultState(), 2);
                    }
                }
            }
        }

        // Interior floor
        for (int dx = 1; dx < size - 1; dx++) {
            for (int dz = 1; dz < size - 1; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + 1, z + dz), Blocks.POLISHED_GRANITE.getDefaultState(), 2);
            }
        }
    }

    // Twin Towers style
    private static void createTwinTowers(ServerWorld world, int x, int y, int z, int size, int height) {
        int towerSize = size / 2 - 1;

        // Tower 1
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < towerSize; dx++) {
                for (int dz = 0; dz < towerSize; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + cy, z + dz);
                    boolean isEdge = dx == 0 || dx == towerSize - 1 || dz == 0 || dz == towerSize - 1;
                    if (isEdge) {
                        if (cy % 3 == 1) {
                            world.setBlockState(pos, Blocks.BLACK_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        // Tower 1 roof
        for (int dx = 0; dx < towerSize; dx++) {
            for (int dz = 0; dz < towerSize; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + height, z + dz), Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), 2);
            }
        }

        // Tower 2
        int t2x = x + towerSize + 2;
        int t2z = z + towerSize + 2;
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < towerSize; dx++) {
                for (int dz = 0; dz < towerSize; dz++) {
                    BlockPos pos = new BlockPos(t2x + dx, y + cy, t2z + dz);
                    boolean isEdge = dx == 0 || dx == towerSize - 1 || dz == 0 || dz == towerSize - 1;
                    if (isEdge) {
                        if (cy % 3 == 1) {
                            world.setBlockState(pos, Blocks.BLACK_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        // Tower 2 roof
        for (int dx = 0; dx < towerSize; dx++) {
            for (int dz = 0; dz < towerSize; dz++) {
                world.setBlockState(new BlockPos(t2x + dx, y + height, t2z + dz), Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), 2);
            }
        }

        // Skybridge connecting them
        int bridgeY = y + height / 2;
        for (int dx = towerSize; dx < towerSize + 2; dx++) {
            for (int dz = towerSize; dz < towerSize + 2; dz++) {
                for (int bh = 0; bh < 4; bh++) {
                    world.setBlockState(new BlockPos(x + dx, bridgeY + bh, z + dz), Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), 2);
                }
            }
        }
    }

    // Cylindrical tower
    private static void createCylindricalTower(ServerWorld world, int x, int y, int z, int size, int height) {
        int cx = x + size / 2;
        int cz = z + size / 2;
        int radius = size / 2 - 1;

        for (int cy = 0; cy < height; cy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist <= radius && dist >= radius - 1) {
                        BlockPos pos = new BlockPos(cx + dx, y + cy, cz + dz);
                        if (cy % 4 == 1 || cy % 4 == 2) {
                            world.setBlockState(pos, Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.WHITE_CONCRETE.getDefaultState(), 2);
                        }
                    } else if (dist < radius - 1) {
                        world.setBlockState(new BlockPos(cx + dx, y + cy, cz + dz), Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        // Solid roof
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) {
                    world.setBlockState(new BlockPos(cx + dx, y + height, cz + dz), Blocks.WHITE_CONCRETE.getDefaultState(), 2);
                }
            }
        }

        // Antenna
        for (int s = 0; s < 8; s++) {
            world.setBlockState(new BlockPos(cx, y + height + 1 + s, cz), Blocks.IRON_BARS.getDefaultState(), 2);
        }
    }

    // Gothic tower with pointed arches
    private static void createGothicTower(ServerWorld world, int x, int y, int z, int size, int height) {
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < size; dx++) {
                for (int dz = 0; dz < size; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + cy, z + dz);
                    boolean isEdge = dx == 0 || dx == size - 1 || dz == 0 || dz == size - 1;
                    boolean isCorner = (dx == 0 || dx == size - 1) && (dz == 0 || dz == size - 1);

                    if (isCorner) {
                        world.setBlockState(pos, Blocks.DEEPSLATE_BRICK_WALL.getDefaultState(), 2);
                    } else if (isEdge) {
                        // Gothic pointed windows
                        if (cy % 6 == 2 || cy % 6 == 3 || cy % 6 == 4) {
                            if ((dx + dz) % 3 == 0) {
                                world.setBlockState(pos, Blocks.PURPLE_STAINED_GLASS.getDefaultState(), 2);
                            } else {
                                world.setBlockState(pos, Blocks.DEEPSLATE_BRICKS.getDefaultState(), 2);
                            }
                        } else {
                            world.setBlockState(pos, Blocks.DEEPSLATE_BRICKS.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        // Solid roof
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + height, z + dz), Blocks.DEEPSLATE_BRICKS.getDefaultState(), 2);
            }
        }

        // Gothic spires on corners
        for (int corner = 0; corner < 4; corner++) {
            int cx = (corner % 2 == 0) ? x : x + size - 1;
            int cz = (corner < 2) ? z : z + size - 1;
            for (int s = 0; s < 12; s++) {
                world.setBlockState(new BlockPos(cx, y + height + 1 + s, cz), Blocks.DEEPSLATE_BRICK_WALL.getDefaultState(), 2);
            }
            world.setBlockState(new BlockPos(cx, y + height + 13, cz), Blocks.POINTED_DRIPSTONE.getDefaultState(), 2);
        }

        // Central spire
        int cx = x + size / 2;
        int cz = z + size / 2;
        for (int s = 0; s < 20; s++) {
            world.setBlockState(new BlockPos(cx, y + height + 1 + s, cz), Blocks.DEEPSLATE_BRICK_WALL.getDefaultState(), 2);
        }
    }

    // Empire State style
    private static void createEmpireStateStyle(ServerWorld world, int x, int y, int z, int size, int height) {
        int currentSize = size;
        int currentX = x;
        int currentZ = z;

        for (int cy = 0; cy < height; cy++) {
            if (cy == height / 3 || cy == height * 2 / 3) {
                for (int dx = 0; dx < currentSize; dx++) {
                    for (int dz = 0; dz < currentSize; dz++) {
                        world.setBlockState(new BlockPos(currentX + dx, y + cy, currentZ + dz), Blocks.SMOOTH_QUARTZ.getDefaultState(), 2);
                    }
                }
                currentSize -= 2;
                currentX += 1;
                currentZ += 1;
                if (currentSize < 4) currentSize = 4;
            }

            for (int dx = 0; dx < currentSize; dx++) {
                for (int dz = 0; dz < currentSize; dz++) {
                    BlockPos pos = new BlockPos(currentX + dx, y + cy, currentZ + dz);
                    boolean isEdge = dx == 0 || dx == currentSize - 1 || dz == 0 || dz == currentSize - 1;
                    if (isEdge) {
                        if (cy % 4 == 1 || cy % 4 == 2) {
                            world.setBlockState(pos, Blocks.LIGHT_GRAY_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.SMOOTH_QUARTZ.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        for (int dx = 0; dx < currentSize; dx++) {
            for (int dz = 0; dz < currentSize; dz++) {
                world.setBlockState(new BlockPos(currentX + dx, y + height, currentZ + dz), Blocks.SMOOTH_QUARTZ.getDefaultState(), 2);
            }
        }
        int cx = currentX + currentSize / 2;
        int cz = currentZ + currentSize / 2;
        for (int s = 0; s < 15; s++) {
            world.setBlockState(new BlockPos(cx, y + height + 1 + s, cz), Blocks.IRON_BLOCK.getDefaultState(), 2);
        }
    }

    // Chrysler style
    private static void createChryslerStyle(ServerWorld world, int x, int y, int z, int size, int height) {
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < size; dx++) {
                for (int dz = 0; dz < size; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + cy, z + dz);
                    boolean isEdge = dx == 0 || dx == size - 1 || dz == 0 || dz == size - 1;
                    boolean isCorner = (dx == 0 || dx == size - 1) && (dz == 0 || dz == size - 1);
                    if (isCorner) {
                        world.setBlockState(pos, Blocks.POLISHED_DIORITE.getDefaultState(), 2);
                    } else if (isEdge) {
                        if (cy % 3 == 1) {
                            world.setBlockState(pos, Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.POLISHED_ANDESITE.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + height, z + dz), Blocks.POLISHED_ANDESITE.getDefaultState(), 2);
            }
        }
        int cx = x + size / 2;
        int cz = z + size / 2;
        for (int layer = 0; layer < 8; layer++) {
            int crownSize = 4 - layer / 2;
            for (int dx = -crownSize; dx <= crownSize; dx++) {
                for (int dz = -crownSize; dz <= crownSize; dz++) {
                    world.setBlockState(new BlockPos(cx + dx, y + height + 1 + layer, cz + dz), Blocks.PRISMARINE_BRICKS.getDefaultState(), 2);
                }
            }
        }
        for (int s = 0; s < 10; s++) {
            world.setBlockState(new BlockPos(cx, y + height + 9 + s, cz), Blocks.LIGHTNING_ROD.getDefaultState(), 2);
        }
    }

    // Flatiron style
    private static void createFlatironStyle(ServerWorld world, int x, int y, int z, int size, int height) {
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < size; dx++) {
                for (int dz = 0; dz < size; dz++) {
                    if (dx + dz > size + 2) continue;
                    BlockPos pos = new BlockPos(x + dx, y + cy, z + dz);
                    boolean isEdge = dx == 0 || dz == 0 || dx + dz >= size;
                    if (isEdge) {
                        if (cy % 4 == 1 || cy % 4 == 2) {
                            world.setBlockState(pos, Blocks.BROWN_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.BRICKS.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                if (dx + dz <= size + 2) {
                    world.setBlockState(new BlockPos(x + dx, y + height, z + dz), Blocks.BRICKS.getDefaultState(), 2);
                }
            }
        }
    }

    // Modern glass tower
    private static void createModernGlassTower(ServerWorld world, int x, int y, int z, int size, int height) {
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < size; dx++) {
                for (int dz = 0; dz < size; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + cy, z + dz);
                    boolean isEdge = dx == 0 || dx == size - 1 || dz == 0 || dz == size - 1;
                    if (isEdge) {
                        if ((cy + dx + dz) % 3 == 0) {
                            world.setBlockState(pos, Blocks.BLUE_STAINED_GLASS.getDefaultState(), 2);
                        } else if ((cy + dx + dz) % 3 == 1) {
                            world.setBlockState(pos, Blocks.CYAN_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                        if (cy % 5 == 0 && cy > 0) {
                            world.setBlockState(pos, Blocks.WHITE_CONCRETE.getDefaultState(), 2);
                        }
                    }
                }
            }
        }
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + height, z + dz), Blocks.WHITE_CONCRETE.getDefaultState(), 2);
            }
        }
        int cx = x + size / 2;
        int cz = z + size / 2;
        world.setBlockState(new BlockPos(cx - 1, y + height, cz), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
        world.setBlockState(new BlockPos(cx + 1, y + height, cz), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
        world.setBlockState(new BlockPos(cx, y + height, cz), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
        world.setBlockState(new BlockPos(cx - 1, y + height, cz - 1), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
        world.setBlockState(new BlockPos(cx + 1, y + height, cz - 1), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
        world.setBlockState(new BlockPos(cx - 1, y + height, cz + 1), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
        world.setBlockState(new BlockPos(cx + 1, y + height, cz + 1), Blocks.YELLOW_CONCRETE.getDefaultState(), 2);
    }

    // Brutalist tower
    private static void createBrutalistTower(ServerWorld world, int x, int y, int z, int size, int height) {
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < size; dx++) {
                for (int dz = 0; dz < size; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + cy, z + dz);
                    boolean isEdge = dx == 0 || dx == size - 1 || dz == 0 || dz == size - 1;
                    if (isEdge) {
                        if (cy % 5 == 2 && (dx + dz) % 4 == 0) {
                            world.setBlockState(pos, Blocks.GRAY_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.GRAY_CONCRETE.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
            if (cy % 10 == 0 && cy > 0) {
                for (int dx = -1; dx <= size; dx++) {
                    world.setBlockState(new BlockPos(x + dx, y + cy, z - 1), Blocks.GRAY_CONCRETE.getDefaultState(), 2);
                    world.setBlockState(new BlockPos(x + dx, y + cy, z + size), Blocks.GRAY_CONCRETE.getDefaultState(), 2);
                }
            }
        }
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + height, z + dz), Blocks.GRAY_CONCRETE.getDefaultState(), 2);
            }
        }
        world.setBlockState(new BlockPos(x + 2, y + height + 1, z + 2), Blocks.IRON_BLOCK.getDefaultState(), 2);
        world.setBlockState(new BlockPos(x + size - 3, y + height + 1, z + size - 3), Blocks.IRON_BLOCK.getDefaultState(), 2);
    }

    // Art Deco tower
    private static void createArtDecoTower(ServerWorld world, int x, int y, int z, int size, int height) {
        for (int cy = 0; cy < height; cy++) {
            for (int dx = 0; dx < size; dx++) {
                for (int dz = 0; dz < size; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + cy, z + dz);
                    boolean isEdge = dx == 0 || dx == size - 1 || dz == 0 || dz == size - 1;
                    boolean isCorner = (dx == 0 || dx == size - 1) && (dz == 0 || dz == size - 1);
                    if (isCorner) {
                        if (cy % 6 < 2) {
                            world.setBlockState(pos, Blocks.GOLD_BLOCK.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.DARK_PRISMARINE.getDefaultState(), 2);
                        }
                    } else if (isEdge) {
                        if (cy % 4 == 1 || cy % 4 == 2) {
                            world.setBlockState(pos, Blocks.ORANGE_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.DARK_PRISMARINE.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                world.setBlockState(new BlockPos(x + dx, y + height, z + dz), Blocks.DARK_PRISMARINE.getDefaultState(), 2);
            }
        }
        int cx = x + size / 2;
        int cz = z + size / 2;
        for (int layer = 0; layer < 5; layer++) {
            for (int dx = -2 + layer / 2; dx <= 2 - layer / 2; dx++) {
                for (int dz = -2 + layer / 2; dz <= 2 - layer / 2; dz++) {
                    world.setBlockState(new BlockPos(cx + dx, y + height + 1 + layer, cz + dz), Blocks.GOLD_BLOCK.getDefaultState(), 2);
                }
            }
        }
    }

    private static void spawnCivilian(ServerWorld world, int x, int y, int z) {
        var villager = EntityType.VILLAGER.create(world);
        if (villager != null) {
            villager.refreshPositionAndAngles(x, y, z, random.nextFloat() * 360, 0);
            world.spawnEntity(villager);
        }
    }

    // Massive Wayne Tower - the tallest building in Gotham
    private static void createWayneTower(ServerWorld world, int x, int y, int z, int size) {
        int height = 200; // Very tall!

        // Fill ground around tower
        for (int dx = -5; dx < size + 5; dx++) {
            for (int dz = -5; dz < size + 5; dz++) {
                for (int fy = -10; fy < 0; fy++) {
                    world.setBlockState(new BlockPos(x + dx, y + fy, z + dz), Blocks.STONE.getDefaultState(), 2);
                }
                world.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.POLISHED_BLACKSTONE.getDefaultState(), 2);
            }
        }

        // Main tower structure - tapers as it goes up
        int currentSize = size;
        int currentX = x;
        int currentZ = z;

        for (int cy = 0; cy < height; cy++) {
            // Taper the building at certain heights
            if (cy == height / 4 || cy == height / 2 || cy == height * 3 / 4) {
                // Setback ledge
                for (int dx = 0; dx < currentSize; dx++) {
                    for (int dz = 0; dz < currentSize; dz++) {
                        world.setBlockState(new BlockPos(currentX + dx, y + cy, currentZ + dz), Blocks.POLISHED_BLACKSTONE.getDefaultState(), 2);
                    }
                }
                currentSize -= 2;
                currentX += 1;
                currentZ += 1;
                if (currentSize < 6) currentSize = 6;
            }

            for (int dx = 0; dx < currentSize; dx++) {
                for (int dz = 0; dz < currentSize; dz++) {
                    BlockPos pos = new BlockPos(currentX + dx, y + cy, currentZ + dz);
                    boolean isEdge = dx == 0 || dx == currentSize - 1 || dz == 0 || dz == currentSize - 1;
                    boolean isCorner = (dx == 0 || dx == currentSize - 1) && (dz == 0 || dz == currentSize - 1);

                    if (isCorner) {
                        // Dark pillars on corners
                        world.setBlockState(pos, Blocks.POLISHED_BLACKSTONE.getDefaultState(), 2);
                    } else if (isEdge) {
                        // Windows pattern
                        if (cy % 4 == 1 || cy % 4 == 2) {
                            world.setBlockState(pos, Blocks.CYAN_STAINED_GLASS.getDefaultState(), 2);
                        } else {
                            world.setBlockState(pos, Blocks.BLACK_CONCRETE.getDefaultState(), 2);
                        }
                    } else {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        // Solid roof
        for (int dx = 0; dx < currentSize; dx++) {
            for (int dz = 0; dz < currentSize; dz++) {
                world.setBlockState(new BlockPos(currentX + dx, y + height, currentZ + dz), Blocks.POLISHED_BLACKSTONE.getDefaultState(), 2);
            }
        }

        // Spire on top
        int cx = currentX + currentSize / 2;
        int cz = currentZ + currentSize / 2;
        for (int s = 0; s < 40; s++) {
            world.setBlockState(new BlockPos(cx, y + height + 1 + s, cz), Blocks.IRON_BLOCK.getDefaultState(), 2);
        }
        // Beacon light at the very top
        world.setBlockState(new BlockPos(cx, y + height + 41, cz), Blocks.SEA_LANTERN.getDefaultState(), 2);

        // "WAYNE" lettering hint with glowstone on one side (just decorative lights)
        for (int i = 0; i < 5; i++) {
            world.setBlockState(new BlockPos(currentX, y + height - 10 + i, currentZ + currentSize / 2), Blocks.GLOWSTONE.getDefaultState(), 2);
            world.setBlockState(new BlockPos(currentX + currentSize - 1, y + height - 10 + i, currentZ + currentSize / 2), Blocks.GLOWSTONE.getDefaultState(), 2);
        }
    }
}
