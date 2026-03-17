package com.batman.mod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record CrimeLocationPacket(int x, int y, int z, boolean add) implements CustomPayload {
    public static final Identifier PACKET_ID = Identifier.of(BatmanMod.MOD_ID, "crime_location");
    public static final Id<CrimeLocationPacket> ID = new Id<>(PACKET_ID);

    public static final PacketCodec<RegistryByteBuf, CrimeLocationPacket> CODEC = PacketCodec.tuple(
        PacketCodecs.INTEGER, CrimeLocationPacket::x,
        PacketCodecs.INTEGER, CrimeLocationPacket::y,
        PacketCodecs.INTEGER, CrimeLocationPacket::z,
        PacketCodecs.BOOL, CrimeLocationPacket::add,
        CrimeLocationPacket::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    public static void registerClientReceiver() {
        ClientPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            context.client().execute(() -> {
                BlockPos pos = new BlockPos(payload.x(), payload.y(), payload.z());
                if (payload.add()) {
                    CrimeLocationSync.addCrime(pos);
                } else {
                    CrimeLocationSync.removeCrime(pos);
                }
            });
        });
    }

    public static void sendToPlayer(ServerPlayerEntity player, BlockPos pos, boolean add) {
        ServerPlayNetworking.send(player, new CrimeLocationPacket(pos.getX(), pos.getY(), pos.getZ(), add));
    }

    public static void broadcastToAll(net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean add) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            sendToPlayer(player, pos, add);
        }
    }
}
