package com.batman.mod;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public record WantedLevelPacket(int level) implements CustomPayload {
    public static final CustomPayload.Id<WantedLevelPacket> ID = new CustomPayload.Id<>(Identifier.of(BatmanMod.MOD_ID, "wanted_level"));
    public static final PacketCodec<RegistryByteBuf, WantedLevelPacket> CODEC = PacketCodec.tuple(
        PacketCodecs.INTEGER, WantedLevelPacket::level,
        WantedLevelPacket::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    public static void sendToPlayer(ServerPlayerEntity player, int level) {
        ServerPlayNetworking.send(player, new WantedLevelPacket(level));
    }
}
