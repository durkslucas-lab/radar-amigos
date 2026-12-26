package dev.amigos.bases;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.lwjgl.glfw.GLFW;

public class Bases implements ClientModInitializer {
    /** Pontos mínimos num chunk para contar como base. */
    private static final int MINIMO = 8;

    record Base(String dimensao, int x, int y, int z, int baus, int shulkers, int pontos) {
        String chave() { return dimensao + ":" + (x >> 4) + ":" + (z >> 4); }
    }

    static final Map<String, Base> achadas = new LinkedHashMap<>();
    static String seguindo;
    private int ticks;

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("radardebases", path);
    }

    static String dimensaoAtual(Minecraft mc) {
        return mc.level.dimension().identifier().toString();
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category categoria = KeyMapping.Category.register(id("geral"));
        KeyMapping abrir = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.radardebases.abrir", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, categoria));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (abrir.consumeClick()) {
                if (mc.player != null) mc.setScreen(new PainelScreen());
            }
            if (mc.player != null && mc.level != null && ++ticks % 40 == 0) procurar(mc);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            achadas.clear();
            seguindo = null;
        });

        HudElementRegistry.addLast(id("hud"), (g, delta) -> desenharHud(g));
    }

    private static void procurar(Minecraft mc) {
        int raio = mc.options.getEffectiveRenderDistance();
        int cx = mc.player.getBlockX() >> 4, cz = mc.player.getBlockZ() >> 4;
        for (int x = cx - raio; x <= cx + raio; x++) {
            for (int z = cz - raio; z <= cz + raio; z++) {
                if (!(mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) continue;
                int pontos = 0, baus = 0, shulkers = 0;
                BlockEntity exemplo = null;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int valor = 0;
                    if (be instanceof ShulkerBoxBlockEntity) { valor = 6; shulkers++; }
                    else if (be instanceof EnderChestBlockEntity) valor = 4;
                    else if (be instanceof HopperBlockEntity) valor = 2;
                    else if (be instanceof ChestBlockEntity) { valor = 1; baus++; }
                    else if (be instanceof BarrelBlockEntity || be instanceof AbstractFurnaceBlockEntity) valor = 1;
                    if (valor > 0) { pontos += valor; exemplo = be; }
                }
                if (pontos < MINIMO) continue;
                Base b = new Base(dimensaoAtual(mc), exemplo.getBlockPos().getX(), exemplo.getBlockPos().getY(),
                        exemplo.getBlockPos().getZ(), baus, shulkers, pontos);
                if (achadas.putIfAbsent(b.chave(), b) == null) anotar(b);
            }
        }
    }

    private static void anotar(Base b) {
        Path arquivo = FabricLoader.getInstance().getConfigDir().resolve("radar-de-bases.txt");
        String linha = b.dimensao() + "  X " + b.x() + "  Y " + b.y() + "  Z " + b.z()
                + "  baus " + b.baus() + "  shulkers " + b.shulkers() + System.lineSeparator();
        try {
            Files.writeString(arquivo, linha, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Radar de Bases: não consegui salvar: " + e.getMessage());
        }
    }

    private static void desenharHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (seguindo == null || mc.player == null || mc.level == null || mc.options.hideGui) return;
        Base alvo = achadas.get(seguindo);
        if (alvo == null || !alvo.dimensao().equals(dimensaoAtual(mc))) return;

        int meio = g.guiWidth() / 2;
        double dx = alvo.x() - mc.player.getX();
        double dz = alvo.z() - mc.player.getZ();
        float angulo = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
        int ponto = meio + (int) (Mth.clamp(angulo, -90f, 90f) / 90f * 88);

        g.fill(meio - 91, 42, meio + 91, 48, 0xA0000000);
        g.fill(meio, 41, meio + 1, 49, 0xFFFFFFFF);
        g.fill(ponto - 3, 42, ponto + 3, 48, 0xFF000000);
        g.fill(ponto - 2, 43, ponto + 2, 47, 0xFF55FF55);
        g.drawCenteredString(mc.font, "Base  X " + alvo.x() + "  Y " + alvo.y() + "  Z " + alvo.z(), meio, 52, 0xFF55FF55);
        g.drawCenteredString(mc.font, (int) Math.sqrt(dx * dx + dz * dz) + " blocos", meio, 63, 0xFFFFFFFF);
    }
}
