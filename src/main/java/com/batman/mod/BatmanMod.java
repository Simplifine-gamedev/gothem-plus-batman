package com.batman.mod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BatmanMod implements ModInitializer {
    public static final String MOD_ID = "batman";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // Batman Entity
    public static final EntityType<BatmanEntity> BATMAN_ENTITY = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "batman"),
        EntityType.Builder.create(BatmanEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.8f)
            .build()
    );

    // Grappling Hook Entity
    public static final EntityType<GrapplingHookEntity> GRAPPLING_HOOK_ENTITY = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "grappling_hook"),
        EntityType.Builder.<GrapplingHookEntity>create(GrapplingHookEntity::new, SpawnGroup.MISC)
            .dimensions(0.25f, 0.25f)
            .maxTrackingRange(64)
            .trackingTickInterval(1)
            .build()
    );

    // Grappling Gun Item
    public static final Item GRAPPLING_GUN = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "grappling_gun"),
        new GrapplingGunItem(new Item.Settings().maxCount(1))
    );

    // Smoke Grenade Item
    public static final Item SMOKE_GRENADE_ITEM = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "smoke_grenade"),
        new SmokeGrenadeItem(new Item.Settings().maxCount(16))
    );

    // Smoke Grenade Entity
    public static final EntityType<SmokeGrenadeEntity> SMOKE_GRENADE_ENTITY = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "smoke_grenade"),
        EntityType.Builder.<SmokeGrenadeEntity>create(SmokeGrenadeEntity::new, SpawnGroup.MISC)
            .dimensions(0.25f, 0.25f)
            .maxTrackingRange(64)
            .trackingTickInterval(10)
            .build()
    );

    // Bat Signal Block
    public static final Block BAT_SIGNAL_BLOCK = Registry.register(
        Registries.BLOCK,
        Identifier.of(MOD_ID, "bat_signal"),
        new BatSignalBlock(AbstractBlock.Settings.create().strength(2.0f).luminance(state -> state.get(BatSignalBlock.ACTIVE) ? 15 : 0))
    );

    public static final Item BAT_SIGNAL_ITEM = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "bat_signal"),
        new BlockItem(BAT_SIGNAL_BLOCK, new Item.Settings())
    );

    // Police Entity
    public static final EntityType<PoliceEntity> POLICE_ENTITY = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "police"),
        EntityType.Builder.create(PoliceEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.95f)
            .build()
    );

    // Criminal Entity
    public static final EntityType<CriminalEntity> CRIMINAL_ENTITY = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "criminal"),
        EntityType.Builder.create(CriminalEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.8f)
            .build()
    );

    // Gotham Dimension
    public static final RegistryKey<World> GOTHAM_WORLD_KEY = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(MOD_ID, "gotham"));

    @Override
    public void onInitialize() {
        // Register chunk generator
        Registry.register(Registries.CHUNK_GENERATOR, Identifier.of(MOD_ID, "gotham"), GothamChunkGenerator.CODEC);
        LOGGER.info("Batman Mod initialized!");

        // Register entity attributes
        FabricDefaultAttributeRegistry.register(BATMAN_ENTITY, BatmanEntity.createMobAttributes());
        FabricDefaultAttributeRegistry.register(POLICE_ENTITY, PoliceEntity.createPoliceAttributes());
        FabricDefaultAttributeRegistry.register(CRIMINAL_ENTITY, CriminalEntity.createCriminalAttributes());

        // Register network packets
        WantedLevelPacket.register();
        CrimeLocationPacket.register();

        // Register crime event tick handler
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world instanceof ServerWorld serverWorld) {
                CrimeEventManager.tick(serverWorld);
            }
        });

        // Add items to creative menu
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(content -> {
            content.add(GRAPPLING_GUN);
            content.add(BAT_SIGNAL_ITEM);
            content.add(SMOKE_GRENADE_ITEM);
        });

        // Register /gotham command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("gotham")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> {
                    return generateCity(context.getSource(), 6); // Bigger default city
                })
                .then(CommandManager.argument("size", IntegerArgumentType.integer(1, 15))
                    .executes(context -> {
                        int size = IntegerArgumentType.getInteger(context, "size");
                        return generateCity(context.getSource(), size);
                    })
                )
            );

            // Command to give grappling gun
            dispatcher.register(CommandManager.literal("grapple")
                .executes(context -> {
                    var player = context.getSource().getPlayer();
                    if (player != null) {
                        player.giveItemStack(new net.minecraft.item.ItemStack(GRAPPLING_GUN));
                        context.getSource().sendFeedback(() -> Text.literal("Grappling gun acquired!"), false);
                    }
                    return 1;
                })
            );

            // Command to give bat signal
            dispatcher.register(CommandManager.literal("batsignal")
                .executes(context -> {
                    var player = context.getSource().getPlayer();
                    if (player != null) {
                        player.giveItemStack(new net.minecraft.item.ItemStack(BAT_SIGNAL_ITEM));
                        context.getSource().sendFeedback(() -> Text.literal("Bat Signal projector acquired! Place it and right-click to activate (works at night)."), false);
                    }
                    return 1;
                })
            );

            // Command to give smoke grenades
            dispatcher.register(CommandManager.literal("smoke")
                .executes(context -> {
                    var player = context.getSource().getPlayer();
                    if (player != null) {
                        player.giveItemStack(new net.minecraft.item.ItemStack(SMOKE_GRENADE_ITEM, 8));
                        context.getSource().sendFeedback(() -> Text.literal("Smoke grenades acquired! Right-click to throw - blinds and stuns enemies for 8 seconds."), false);
                    }
                    return 1;
                })
            );

            // Command to trigger a crime event
            dispatcher.register(CommandManager.literal("crime")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> {
                    ServerWorld world = context.getSource().getWorld();
                    if (world.getRegistryKey().equals(GOTHAM_WORLD_KEY)) {
                        // Clear old events first to avoid "too many" message
                        CrimeEventManager.clearAllEvents(world);
                        boolean success = CrimeEventManager.triggerCrimeEvent(world);
                        if (success) {
                            context.getSource().sendFeedback(() -> Text.literal("Crime event triggered! Look for the Bat Signal in the sky!"), true);
                        } else {
                            context.getSource().sendError(Text.literal("Too many active crime events! Wait for some to resolve."));
                        }
                    } else {
                        context.getSource().sendError(Text.literal("Crime events only occur in Gotham! Use /gothamworld first."));
                    }
                    return 1;
                })
            );

            // Command to spawn criminals near player
            dispatcher.register(CommandManager.literal("spawncriminals")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> {
                    var player = context.getSource().getPlayer();
                    if (player != null) {
                        ServerWorld world = (ServerWorld) player.getWorld();
                        net.minecraft.util.math.BlockPos playerPos = player.getBlockPos();

                        // Spawn 5 criminals around the player
                        for (int i = 0; i < 5; i++) {
                            double angle = (i / 5.0) * Math.PI * 2;
                            double x = playerPos.getX() + Math.cos(angle) * 5;
                            double z = playerPos.getZ() + Math.sin(angle) * 5;

                            CriminalEntity criminal = CRIMINAL_ENTITY.create(world);
                            if (criminal != null) {
                                criminal.refreshPositionAndAngles(x, playerPos.getY(), z, (float)(Math.random() * 360), 0);
                                world.spawnEntity(criminal);
                            }
                        }
                        context.getSource().sendFeedback(() -> Text.literal("Spawned 5 criminals around you!"), false);
                    }
                    return 1;
                })
            );

            // Command to clear wanted level
            dispatcher.register(CommandManager.literal("clearwanted")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> {
                    var player = context.getSource().getPlayer();
                    if (player != null) {
                        WantedLevelManager.clearWantedLevel(player);
                        context.getSource().sendFeedback(() -> Text.literal("Wanted level cleared!"), false);
                    }
                    return 1;
                })
            );

            // Command to teleport to Gotham dimension
            dispatcher.register(CommandManager.literal("gothamworld")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> {
                    var player = context.getSource().getPlayer();
                    if (player != null) {
                        ServerWorld gothamWorld = context.getSource().getServer().getWorld(GOTHAM_WORLD_KEY);
                        if (gothamWorld != null) {
                            player.teleport(gothamWorld, 0, 70, 0, player.getYaw(), player.getPitch());
                            context.getSource().sendFeedback(() -> Text.literal("Welcome to Gotham City!"), false);
                        } else {
                            context.getSource().sendError(Text.literal("Gotham dimension not found! Make sure the datapack is loaded."));
                        }
                    }
                    return 1;
                })
            );
        });
    }

    private static int generateCity(ServerCommandSource source, int size) {
        ServerWorld world = source.getWorld();
        BlockPos pos = BlockPos.ofFloored(source.getPosition());

        source.sendFeedback(() -> Text.literal("Generating Gotham City... This may take a moment."), true);

        GothamCityGenerator.generateCity(world, pos, size);

        source.sendFeedback(() -> Text.literal("Gotham City generated! Size: " + (size * 2 + 1) + "x" + (size * 2 + 1) + " blocks"), true);
        return 1;
    }
}
