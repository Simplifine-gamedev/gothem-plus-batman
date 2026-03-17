package com.batman.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

public class BatmanModClient implements ClientModInitializer {
    // Model layers for police and criminal
    public static final EntityModelLayer POLICE_LAYER = new EntityModelLayer(Identifier.of(BatmanMod.MOD_ID, "police"), "main");
    public static final EntityModelLayer CRIMINAL_LAYER = new EntityModelLayer(Identifier.of(BatmanMod.MOD_ID, "criminal"), "main");

    // Keybinding for toggling crime arrow
    private static KeyBinding toggleCrimeArrowKey;

    // Track last dimension to detect dimension changes
    private static RegistryKey<World> lastDimension = null;

    @Override
    public void onInitializeClient() {
        // Register Batman entity renderers
        EntityRendererRegistry.register(BatmanMod.BATMAN_ENTITY, BatmanRenderer::new);
        EntityRendererRegistry.register(BatmanMod.GRAPPLING_HOOK_ENTITY, GrapplingHookRenderer::new);

        // Register Police and Criminal entity renderers
        EntityRendererRegistry.register(BatmanMod.POLICE_ENTITY, PoliceRenderer::new);
        EntityRendererRegistry.register(BatmanMod.CRIMINAL_ENTITY, CriminalRenderer::new);

        // Register Smoke Grenade entity renderer (renders as the item)
        EntityRendererRegistry.register(BatmanMod.SMOKE_GRENADE_ENTITY, FlyingItemEntityRenderer::new);

        // Register model layers
        EntityModelLayerRegistry.registerModelLayer(POLICE_LAYER, PoliceModel::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(CRIMINAL_LAYER, CriminalModel::getTexturedModelData);

        // Register bat signal sky renderer
        WorldRenderEvents.AFTER_TRANSLUCENT.register(BatSignalRenderer::render);

        // Register wanted level HUD
        WantedLevelHud.register();

        // Register packet receiver for wanted level sync
        WantedLevelClientData.registerReceiver();

        // Register packet receiver for crime location sync
        CrimeLocationPacket.registerClientReceiver();

        // Register keybinding for toggling crime arrow (V key)
        toggleCrimeArrowKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.batman.toggle_crime_arrow",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "category.batman"
        ));

        // Register client tick for crime location scanning and keybinding checks
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Check for dimension changes and clear crime locations
            if (client.player != null && client.world != null) {
                RegistryKey<World> currentDimension = client.world.getRegistryKey();
                if (lastDimension != null && !lastDimension.equals(currentDimension)) {
                    // Dimension changed - clear all crime locations
                    CrimeLocationSync.clear();
                    BatSignalRenderer.clearAll();
                }
                lastDimension = currentDimension;
            }

            CrimeLocationSync.tick();

            // Check if toggle key was pressed
            while (toggleCrimeArrowKey.wasPressed()) {
                WantedLevelHud.toggleCrimeArrow();
                if (client.player != null) {
                    client.player.sendMessage(
                        net.minecraft.text.Text.literal("Crime Arrow: " +
                            (WantedLevelHud.isCrimeArrowVisible() ? "§aON" : "§cOFF")),
                        true // Show as action bar
                    );
                }
            }
        });
    }
}
