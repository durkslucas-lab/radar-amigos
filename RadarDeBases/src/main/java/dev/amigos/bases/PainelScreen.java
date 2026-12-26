package dev.amigos.bases;

import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PainelScreen extends Screen {
    private static final int LARGURA = 270, ALTURA = 200, POR_PAGINA = 5;
    private List<Bases.Base> lista = List.of();
    private int pagina;

    public PainelScreen() {
        super(Component.literal("Bases achadas"));
    }

    private int esquerda() { return (width - LARGURA) / 2; }
    private int topo() { return (height - ALTURA) / 2; }

    @Override
    protected void init() {
        String dim = Bases.dimensaoAtual(minecraft);
        lista = Bases.achadas.values().stream()
                .filter(b -> b.dimensao().equals(dim))
                .sorted(Comparator.comparingDouble(b ->
                        Math.hypot(b.x() - minecraft.player.getX(), b.z() - minecraft.player.getZ())))
                .toList();
        int paginas = Math.max(1, (lista.size() + POR_PAGINA - 1) / POR_PAGINA);
        pagina = Math.min(pagina, paginas - 1);
        int x = esquerda(), y = topo();

        for (int i = 0; i < POR_PAGINA && pagina * POR_PAGINA + i < lista.size(); i++) {
            Bases.Base b = lista.get(pagina * POR_PAGINA + i);
            boolean segue = b.chave().equals(Bases.seguindo);
            addRenderableWidget(Button.builder(Component.literal(segue ? "Parar" : "Seguir"), botao -> {
                Bases.seguindo = segue ? null : b.chave();
                rebuildWidgets();
            }).bounds(x + LARGURA - 68, y + 26 + i * 26, 58, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("<"), botao -> {
            pagina = Math.max(0, pagina - 1);
            rebuildWidgets();
        }).bounds(x + LARGURA - 62, y + ALTURA - 30, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), botao -> {
            pagina++;
            rebuildWidgets();
        }).bounds(x + LARGURA - 34, y + ALTURA - 30, 24, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int x = esquerda(), y = topo();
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
        if (lista.isEmpty()) g.drawString(font, "Nada ainda. Explore mais.", x + 10, y + 70, 0xFF404040, false);

        for (int i = 0; i < POR_PAGINA && pagina * POR_PAGINA + i < lista.size(); i++) {
            Bases.Base b = lista.get(pagina * POR_PAGINA + i);
            int linha = y + 24 + i * 26;
            g.fill(x + 8, linha, x + LARGURA - 8, linha + 24, 0xFF8B8B8B);
            g.drawString(font, "X " + b.x() + "  Y " + b.y() + "  Z " + b.z(), x + 12, linha + 3, 0xFFFFFFFF, true);
            g.drawString(font, "Baús " + b.baus() + "  Shulkers " + b.shulkers(), x + 12, linha + 14, 0xFF55FF55, true);
        }
        for (var filho : children()) {
            if (filho instanceof Button botao) botao.render(g, mouseX, mouseY, delta);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
