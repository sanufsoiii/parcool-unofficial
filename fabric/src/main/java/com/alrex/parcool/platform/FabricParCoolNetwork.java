package com.alrex.parcool.platform;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Native Fabric networking implementation for 1.20.5-1.21.1.
 * Registers C2S and S2C payload types and receivers independently so bidirectional payloads
 * (ActionStatePayload, ClientInformationPayload, StaminaPayload) execute the direction-correct
 * handler on each side and S2C-only payloads never register C2S receivers on the server.
 */
public class FabricParCoolNetwork implements ParCoolNetwork {

    private final Set<ResourceLocation> registeredC2S = new HashSet<>();
    private final Set<ResourceLocation> registeredS2C = new HashSet<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public <T extends CustomPacketPayload> void register(
            Class<T> payloadClass,
            CustomPacketPayload.Type<T> type,
            ResourceLocation wireId,
            StreamCodec<?, T> codec,
            boolean clientbound,
            BiConsumer<T, NetworkManager.PacketContext> handler) {
        StreamCodec<RegistryFriendlyByteBuf, T> typedCodec = (StreamCodec) codec;
        if (clientbound) {
            if (registeredS2C.add(type.id())) {
                PayloadTypeRegistry.playS2C().register(type, typedCodec);
            }
            if (Platform.getEnvironment() == Env.CLIENT) {
                FabricParCoolClientNetwork.registerS2C(type, handler);
            }
        } else {
            if (registeredC2S.add(type.id())) {
                PayloadTypeRegistry.playC2S().register(type, typedCodec);
            }
            ServerPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> {
                NetworkManager.PacketContext packetContext = new NetworkManager.PacketContext() {
                    @Override
                    public Player getPlayer() {
                        return ctx.player();
                    }

                    @Override
                    public void queue(Runnable runnable) {
                        ctx.player().getServer().execute(runnable);
                    }

                    @Override
                    public Env getEnvironment() {
                        return Env.SERVER;
                    }

                    @Override
                    public RegistryAccess registryAccess() {
                        return ctx.player().registryAccess();
                    }
                };
                ctx.player().getServer().execute(() -> handler.accept(payload, packetContext));
            });
        }
    }

    @Override
    public <T extends CustomPacketPayload> void sendToServer(
            T payload, ResourceLocation wireId, StreamCodec<?, T> codec) {
        if (Platform.getEnvironment() == Env.CLIENT) {
            FabricParCoolClientNetwork.sendToServer(payload);
        }
    }

    @Override
    public <T extends CustomPacketPayload> void sendToPlayer(
            ServerPlayer player, T payload, ResourceLocation wireId, StreamCodec<?, T> codec) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public <T extends CustomPacketPayload> void sendToPlayers(
            Iterable<ServerPlayer> players, T payload, ResourceLocation wireId, StreamCodec<?, T> codec) {
        for (ServerPlayer player : players) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
