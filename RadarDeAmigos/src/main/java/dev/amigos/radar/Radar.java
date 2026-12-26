package dev.amigos.radar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class Radar implements ModInitializer {
    private final Set<UUID> compartilhando = new HashSet<>();
    private int ticks;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(Net.Lista.TYPE, Net.Lista.CODEC);
        PayloadTypeRegistry.playC2S().register(Net.Compartilhar.TYPE, Net.Compartilhar.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Net.Compartilhar.TYPE, (payload, context) -> {
            UUID uuid = context.player().getUUID();
            if (payload.ligado()) compartilhando.add(uuid);
            else compartilhando.remove(uuid);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                compartilhando.remove(handler.player.getUUID()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks % 10 != 0) return; // duas vezes por segundo
            List<Net.Amigo> visiveis = new ArrayList<>();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (compartilhando.contains(p.getUUID()) && !p.isSpectator()) {
                    visiveis.add(new Net.Amigo(p.getUUID(), p.getGameProfile().name(),
                            p.level().dimension().identifier().toString(), p.getX(), p.getY(), p.getZ()));
                }
            }
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!ServerPlayNetworking.canSend(p, Net.Lista.TYPE)) continue;
                // Quem não compartilha também não vê ninguém.
                boolean participa = compartilhando.contains(p.getUUID());
                List<Net.Amigo> lista = participa
                        ? visiveis.stream().filter(a -> !a.uuid().equals(p.getUUID())).toList()
                        : List.of();
                ServerPlayNetworking.send(p, new Net.Lista(lista));
            }
        });
    }
}
