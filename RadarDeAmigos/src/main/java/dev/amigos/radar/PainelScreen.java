package dev.amigos.radar;

import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

public class PainelScreen extends Screen {
    private static final int LARGURA = 250, ALTURA = 200, POR_PAGINA = 5;
    private List<Net.Amigo> mostrados = List.of();
    private int pagina;

    public PainelScreen() {
        super(Component.literal("Amigos"));
    }

    private int esquerda() { return (width - LARGURA) / 2; }
    private int topo() { return (height - ALTURA) / 2; }

    @Override
    protected void init() {
        mostrados = RadarClient.amigos;
        int paginas = Math.max(1, (mostrados.size() + POR_PAGINA - 1) / POR_PAGINA);
        pagina = Math.min(pagina, paginas - 1);
        int x = esquerda(), y = topo();

        for (int i = 0; i < POR_PAGINA && pagina * POR_PAGINA + i < mostrados.size(); i++) {
            Net.Amigo a = mostrados.get(pagina * POR_PAGINA + i);
            boolean segue = a.uuid().equals(RadarClient.seguindo);
            addRenderableWidget(Button.builder(Component.literal(segue ? "Parar" : "Seguir"), b -> {
                RadarClient.seguindo = segue ? null : a.uuid();
                rebuildWidgets();
            }).bounds(x + LARGURA - 68, y + 26 + i * 26, 58, 20).build());
        }

        Button chave = Button.builder(textoChave(), b -> {
            RadarClient.compartilhando = !RadarClient.compartilhando;
            ClientPlayNetworking.send(new Net.Compartilhar(RadarClient.compartilhando));
            if (!RadarClient.compartilhando) RadarClient.seguindo = null;
            b.setMessage(textoChave());
        }).bounds(x + 10, y + ALTURA - 30, 170, 20).build();
        chave.active = ClientPlayNetworking.canSend(Net.Compartilhar.TYPE);
        addRenderableWidget(chave);

        addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            pagina = Math.max(0, pagina - 1);
            rebuildWidgets();
        }).bounds(x + LARGURA - 62, y + ALTURA - 30, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            pagina++;
            rebuildWidgets();
        }).bounds(x + LARGURA - 34, y + ALTURA - 30, 24, 20).build());
    }

    private Component textoChave() {
        return Component.literal("Minha posição: " + (RadarClient.compartilhando ? "VISÍVEL" : "ESCONDIDA"));
    }

    @Override
    public void tick() {
        // Refaz os botões quando alguém entra ou sai da lista.
        if (!RadarClient.amigos.stream().map(Net.Amigo::uuid).toList()
                .equals(mostrados.stream().map(Net.Amigo::uuid).toList())) {
            rebuildWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int x = esquerda(), y = topo();
        // Moldura no estilo do inventário.
        g.fill(x - 2, y - 2, x + LARGURA + 2, y + ALTURA + 2, 0xFF000000);
        g.fill(x, y, x + LARGURA, y + ALTURA, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + LARGURA, y + ALTURA, 0xFF555555);
        g.fill(x + 3, y + 3, x + LARGURA - 3, y + ALTURA - 3, 0xFFC6C6C6);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = esquerda(), y = topo();
        g.drawString(font, title, x + 10, y + 9, 0xFF404040, false);

        if (mostrados.isEmpty()) {
            String aviso = !ClientPlayNetworking.canSend(Net.Compartilhar.TYPE) ? "O servidor não tem o mod."
                    : !RadarClient.compartilhando ? "Fique visível para ver os amigos."
                    : "Nenhum amigo visível agora.";
            g.drawString(font, aviso, x + 10, y + 70, 0xFF404040, false);
        }

        for (int i = 0; i < POR_PAGINA && pagina * POR_PAGINA + i < mostrados.size(); i++) {
            Net.Amigo a = mostrados.get(pagina * POR_PAGINA + i);
            int linha = y + 24 + i * 26;
            g.fill(x + 8, linha, x + LARGURA - 8, linha + 24, 0xFF8B8B8B);
            PlayerInfo info = minecraft.getConnection().getPlayerInfo(a.uuid());
            if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 12, linha + 4, 16);
            g.drawString(font, a.nick(), x + 34, linha + 8, 0xFFFFFFFF, true);
        }
        // Os botões precisam ficar por cima das linhas.
        for (var filho : children()) {
            if (filho instanceof Button b) b.render(g, mouseX, mouseY, delta);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
