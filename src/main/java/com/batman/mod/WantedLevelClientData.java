package com.batman.mod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class WantedLevelClientData {
    private static int clientWantedLevel = 0;

    public static int getWantedLevel() {
        return clientWantedLevel;
    }

    public static void setWantedLevel(int level) {
        clientWantedLevel = level;
    }

    public static void registerReceiver() {
        ClientPlayNetworking.registerGlobalReceiver(WantedLevelPacket.ID, (payload, context) -> {
            context.client().execute(() -> {
                clientWantedLevel = payload.level();
            });
        });
    }
}
