package com.alrex.parcool.platform;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

import java.util.function.BiConsumer;

/** Client-only Fabric networking bridge; never classloaded on dedicated servers. */
final class FabricParCoolClientNetwork {

    private FabricParCoolClientNetwork() {
    }

    static <T extends CustomPacketPayload> void registerS2C(
            CustomPacketPayload.Type<T> type,
            BiConsumer<T, NetworkManager.PacketContext> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> {
            NetworkManager.PacketContext packetContext = new NetworkManager.PacketContext() {
                @Override
                public Player getPlayer() {
                    return ctx.player();
                }

                @Override
                public void queue(Runnable runnable) {
                    ctx.client().execute(runnable);
                }

                @Override
                public Env getEnvironment() {
                    return Env.CLIENT;
                }

                @Override
                public RegistryAccess registryAccess() {
                    return ctx.player().registryAccess();
                }
            };
            ctx.client().execute(() -> handler.accept(payload, packetContext));
        });
    }

    static <T extends CustomPacketPayload> void sendToServer(T payload) {
        ClientPlayNetworking.send(payload);
    }
}
