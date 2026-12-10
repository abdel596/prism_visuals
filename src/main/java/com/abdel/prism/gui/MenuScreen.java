package com.abdel.prism.gui;

import com.abdel.prism.config.Config;
import com.abdel.prism.render.Colors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Меню: вкладки сверху, ЛКМ включает модуль, ПКМ открывает настройки. */
public class MenuScreen extends Screen {
    private static final int W = 300, ROW = 20, SUB = 18;
    private static Config.Category tab = Config.Category.TARGET;
    private double scroll;
    private Config.Setting dragging;

    public MenuScreen() { super(Text.literal("Prism Visuals")); }

    private int left() { return (width - W) / 2; }
    private int top() { return Math.max(8, height / 2 - 120); }
    private int bottom() { return Math.min(height - 8, top() + 240); }
    private int listTop() { return top() + 40; }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x70000008);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = left(), top = top();
        g.fill(x, top, x + W, bottom(), 0xE0101018);
        for (int i = 0; i < W; i++) g.fill(x + i, top, x + i + 1, top + 2, Colors.alpha(Colors.theme(i / (float) W), 1f));
        g.drawText(textRenderer, "PRISM VISUALS", x + 8, top + 8, 0xFFFFFFFF, true);

        int tabW = W / Config.Category.values().length;
        for (Config.Category c : Config.Category.values()) {
            int tx = x + c.ordinal() * tabW;
            boolean active = c == tab;
            if (active) g.fill(tx + 4, top + 34, tx + tabW - 4, top + 36, Colors.alpha(Colors.theme(0), 1f));
            g.drawCenteredTextWithShadow(textRenderer, c.title, tx + tabW / 2, top + 23, active ? 0xFFFFFFFF : 0xFF8A8A9A);
        }

        g.enableScissor(x, listTop(), x + W, bottom() - 4);
        int y = listTop() - (int) scroll;
        for (Config.Module m : Config.MODULES) {
            if (m.category != tab) continue;
            boolean hover = mouseX >= x + 4 && mouseX < x + W - 4 && mouseY >= y && mouseY < y + ROW - 2;
            g.fill(x + 4, y, x + W - 4, y + ROW - 2, hover ? 0xFF262634 : 0xFF1A1A24);
            if (m.enabled) g.fill(x + 4, y, x + 7, y + ROW - 2, Colors.alpha(Colors.theme(y * 0.003f), 1f));
            g.drawText(textRenderer, m.name, x + 14, y + 5, m.enabled ? 0xFFFFFFFF : 0xFF9090A0, true);
            int sx = x + W - 32;
            g.fill(sx, y + 4, sx + 20, y + 14, m.enabled ? Colors.alpha(Colors.theme(0), 1f) : 0xFF3A3A48);
            int knob = m.enabled ? sx + 11 : sx + 1;
            g.fill(knob, y + 5, knob + 8, y + 13, 0xFFFFFFFF);
            if (!m.settings.isEmpty()) g.drawText(textRenderer, m.expanded ? "-" : "+", sx - 14, y + 5, 0xFF8A8A9A, false);
            y += ROW;
            if (!m.expanded) continue;
            for (Config.Setting s : m.settings) {
                g.fill(x + 12, y, x + W - 4, y + SUB - 2, 0xFF15151D);
                if (s.names == null) {
                    float k = (s.value - s.min) / (s.max - s.min);
                    g.fill(x + 12, y + SUB - 4, x + 12 + (int) ((W - 16) * k), y + SUB - 2,
                            Colors.alpha(Colors.theme(k * 0.5f), 1f));
                }
                g.drawText(textRenderer, s.name, x + 18, y + 4, 0xFFB8B8C8, false);
                String value = s.names == null ? s.display() : "< " + s.display() + " >";
                g.drawText(textRenderer, value, x + W - 10 - textRenderer.getWidth(value), y + 4, 0xFFFFFFFF, false);
                y += SUB;
            }
        }
        g.disableScissor();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), top = top();
        if (mx < x || mx > x + W) return false;
        if (my >= top + 18 && my < top + 38) {
            int i = (int) ((mx - x) / (W / Config.Category.values().length));
            if (i >= 0 && i < Config.Category.values().length) { tab = Config.Category.values()[i]; scroll = 0; }
            return true;
        }
        if (my < listTop() || my >= bottom() - 4) return false;
        int y = listTop() - (int) scroll;
        for (Config.Module m : Config.MODULES) {
            if (m.category != tab) continue;
            if (my >= y && my < y + ROW) {
                if (button == 1) m.expanded = !m.expanded;
                else m.enabled = !m.enabled;
                return true;
            }
            y += ROW;
            if (!m.expanded) continue;
            for (Config.Setting s : m.settings) {
                if (my >= y && my < y + SUB) {
                    if (s.names != null) s.cycle(button == 1 ? -1 : 1);
                    else { dragging = s; drag(mx); }
                    return true;
                }
                y += SUB;
            }
        }
        return false;
    }

    private void drag(double mx) {
        double k = Math.max(0, Math.min(1, (mx - left() - 12) / (W - 16)));
        dragging.set((float) (dragging.min + (dragging.max - dragging.min) * k));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return false;
        drag(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int total = 0;
        for (Config.Module m : Config.MODULES) {
            if (m.category == tab) total += ROW + (m.expanded ? m.settings.size() * SUB : 0);
        }
        double max = Math.max(0, total - (bottom() - 4 - listTop()));
        scroll = Math.max(0, Math.min(max, scroll - vertical * 16));
        return true;
    }

    @Override
    public void close() {
        Config.save();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
