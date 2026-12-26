package dev.amigos.radar;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public class RadarClient implements ClientModInitializer {
    static List<Net.Amigo> amigos = List.of();
    static UUID seguindo;
    static boolean compartilhando;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category categoria = KeyMapping.Category.register(Net.id("geral"));
        KeyMapping abrir = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.radaramigos.abrir", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, categoria));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (abrir.consumeClick()) {
                if (client.player != null) client.setScreen(new PainelScreen());
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.Lista.TYPE,
                (payload, context) -> amigos = payload.amigos());

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            amigos = List.of();
            seguindo = null;
            compartilhando = false;
        });

        HudElementRegistry.addLast(Net.id("hud"), (g, delta) -> desenharHud(g));
    }

    private static void desenharHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (seguindo == null || mc.player == null || mc.options.hideGui) return;
        Net.Amigo alvo = amigos.stream().filter(a -> a.uuid().equals(seguindo)).findFirst().orElse(null);
        if (alvo == null) return;

        int meio = g.guiWidth() / 2;
        String coords = String.format("%s  X %d  Y %d  Z %d", alvo.nick(),
                Mth.floor(alvo.x()), Mth.floor(alvo.y()), Mth.floor(alvo.z()));
        String info;

        g.fill(meio - 91, 6, meio + 91, 12, 0xA0000000);
        g.fill(meio, 5, meio + 1, 13, 0xFFFFFFFF);

        if (!alvo.dimensao().equals(mc.player.level().dimension().identifier().toString())) {
            info = "Está em outra dimensão: " + alvo.dimensao().replace("minecraft:", "");
        } else {
            double dx = alvo.x() - mc.player.getX();
            double dz = alvo.z() - mc.player.getZ();
            float rumo = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float angulo = Mth.wrapDegrees(rumo - mc.player.getYRot()); // positivo = direita
            int ponto = meio + (int) (Mth.clamp(angulo, -90f, 90f) / 90f * 88);
            g.fill(ponto - 3, 6, ponto + 3, 12, 0xFF000000);
            g.fill(ponto - 2, 7, ponto + 2, 11, 0xFF55FF55);

            String lado = Math.abs(angulo) < 10 ? "em frente"
                    : Math.abs(angulo) > 150 ? "atrás de você"
                    : angulo > 0 ? "vire à direita >>" : "<< vire à esquerda";
            info = (int) Math.sqrt(dx * dx + dz * dz) + " blocos, " + lado;
        }
        g.drawCenteredString(mc.font, coords, meio, 16, 0xFF55FF55);
        g.drawCenteredString(mc.font, info, meio, 27, 0xFFFFFFFF);
    }
}
