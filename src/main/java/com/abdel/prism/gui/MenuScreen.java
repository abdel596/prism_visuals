package com.abdel.prism.gui;

import com.abdel.prism.config.Config;
import com.abdel.prism.hud.Draw;
import com.abdel.prism.hud.Notify;
import com.abdel.prism.render.Colors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * Меню: боковые вкладки, поиск и карточки модулей в две колонки.
 * ЛКМ включает, ПКМ открывает настройки, колёсико мыши по карточке назначает клавишу.
 */
public class MenuScreen extends Screen {
    private static final int SIDE = 96, CARD = 24, SUB = 20;
    private static Config.Category tab = Config.Category.TARGET;

    /** Кликабельная область, пересобирается каждый кадр. */
    private record Hit(float x, float y, float w, float h, IntConsumer action) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Hit> hits = new ArrayList<>();
    private String search = "";
    private double scroll, scrollTarget, maxScroll;
    private Config.Setting dragging;
    private float dragX, dragWidth;
    private Config.Module binding;
    private float open;
    private boolean moving;
    private long lastFrame = System.nanoTime();

    public MenuScreen() { super(Text.literal("Prism Visuals")); }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x8003030A);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        open += (1 - open) * Math.min(1, dt * 14);
        scroll += (scrollTarget - scroll) * Math.min(1, dt * 18);
        hits.clear();

        int w = Math.min(470, width - 12), h = Math.min(300, height - 12);
        float[] moved = Config.POSITIONS.getOrDefault("menu", new float[]{0, 0});
        int x = (width - w) / 2 + (int) (moved[0] * width), y = (height - h) / 2 + (int) (moved[1] * height);
        x = Math.max(0, Math.min(width - w, x));
        y = Math.max(0, Math.min(height - h, y));
        int slide = (int) ((1 - open) * 30);
        switch (Config.MENU.idx(0)) {
            case 0 -> y += slide;
            case 1 -> y -= slide;
            case 2 -> x -= slide;
            default -> x += slide;
        }

        Draw.shadow(g, x, y, w, h, 10, 18, Colors.alpha(Colors.theme(0), 0.35f));
        Draw.rect(g, x, y, w, h, 10, 0xF20B0B12);
        Draw.rect(g, x + 4, y + 4, SIDE - 4, h - 8, 8, 0xFF12121C);

        // за логотип окно можно перетащить
        hits.add(new Hit(x + 4, y + 4, SIDE - 4, 22, button -> {
            if (button == 1) Config.POSITIONS.remove("menu");
            else moving = true;
        }));
        sidebar(g, x, y, h, mouseX, mouseY);
        content(g, x + SIDE + 6, y + 6, w - SIDE - 12, h - 12, mouseX, mouseY, dt);
    }

    private void sidebar(DrawContext g, int x, int y, int h, int mouseX, int mouseY) {
        g.drawText(textRenderer, "PRISM", x + 14, y + 12, Colors.alpha(Colors.theme(0), 1f), true);
        g.drawText(textRenderer, "v3", x + 18 + textRenderer.getWidth("PRISM"), y + 12, 0xFF6A6A7A, false);

        int step = Math.max(11, Math.min(20, (h - 84) / Config.Category.values().length));
        int cy = y + 28;
        for (Config.Category c : Config.Category.values()) {
            Hit hit = new Hit(x + 8, cy, SIDE - 12, step - 2, button -> {
                tab = c;
                search = "";
                scroll = scrollTarget = 0;
            });
            hits.add(hit);
            boolean active = c == tab && search.isEmpty();
            if (active) {
                Draw.gradient(g, x + 8, cy, SIDE - 12, step - 2, 5,
                        Colors.alpha(Colors.theme(0), 0.75f), Colors.alpha(Colors.theme(0.3f), 0.25f));
            } else if (hit.contains(mouseX, mouseY)) {
                Draw.rect(g, x + 8, cy, SIDE - 12, step - 2, 5, 0xFF1E1E2C);
            }
            g.drawText(textRenderer, c.title, x + 15, cy + (step - 10) / 2, active ? 0xFFFFFFFF : 0xFF9A9AAC, false);
            cy += step;
        }

        // слоты конфигов: ЛКМ загрузить, ПКМ сохранить
        int slotY = y + h - 52;
        g.drawText(textRenderer, "Конфиги", x + 12, slotY, 0xFF6A6A7A, false);
        for (int i = 1; i <= 3; i++) {
            int slot = i, sx = x + 10 + (i - 1) * 28;
            Hit hit = new Hit(sx, slotY + 11, 24, 14, button -> {
                if (button == 1) {
                    Config.saveSlot(slot);
                    Notify.push("Сохранено в слот " + slot);
                } else {
                    Notify.push(Config.loadSlot(slot) ? "Загружен слот " + slot : "Слот " + slot + " пуст");
                }
            });
            hits.add(hit);
            Draw.rect(g, sx, slotY + 11, 24, 14, 4, hit.contains(mouseX, mouseY) ? 0xFF2C2C40 : 0xFF1C1C2A);
            g.drawText(textRenderer, Integer.toString(i), sx + 9, slotY + 14, 0xFFFFFFFF, false);
        }
        Hit edit = new Hit(x + 8, y + h - 22, SIDE - 12, 15, button -> client.setScreen(new HudEditScreen()));
        hits.add(edit);
        Draw.rect(g, x + 8, y + h - 22, SIDE - 12, 15, 5, edit.contains(mouseX, mouseY) ? 0xFF2C2C40 : 0xFF1C1C2A);
        g.drawText(textRenderer, "Редактор HUD", x + 14, y + h - 18, 0xFFFFFFFF, false);
    }

    private List<Config.Module> visible() {
        String query = search.toLowerCase(Locale.ROOT);
        return Config.MODULES.stream()
                .filter(m -> query.isEmpty() ? m.category == tab : m.name.toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    private void content(DrawContext g, int x, int y, int w, int h, int mouseX, int mouseY, float dt) {
        Draw.rect(g, x, y, w, 18, 6, 0xFF14141E);
        String shown = search.isEmpty() ? "Поиск: просто начни печатать" : search + "_";
        g.drawText(textRenderer, shown, x + 8, y + 5, search.isEmpty() ? 0xFF5C5C6E : 0xFFFFFFFF, false);

        int top = y + 22, areaH = h - 22;
        int columnW = (w - 4) / 2;
        float[] heights = {0, 0};
        g.enableScissor(x, top, x + w, top + areaH);
        for (Config.Module m : visible()) {
            int column = heights[0] <= heights[1] ? 0 : 1;
            int cx = x + column * (columnW + 4);
            int cy = top + (int) (heights[column] - scroll);
            int cardH = CARD + (m.expanded ? m.settings.size() * SUB + 2 : 0);
            m.anim += ((m.enabled ? 1 : 0) - m.anim) * Math.min(1, dt * 15);
            if (cy + cardH > top && cy < top + areaH) card(g, m, cx, cy, columnW, cardH, top, areaH, mouseX, mouseY);
            heights[column] += cardH + 4;
        }
        g.disableScissor();
        maxScroll = Math.max(0, Math.max(heights[0], heights[1]) - areaH);
        scrollTarget = Math.min(scrollTarget, maxScroll);
    }

    /** Добавляет область только в пределах видимой части списка. */
    private void clipped(float x, float y, float w, float h, int top, int areaH, IntConsumer action) {
        float from = Math.max(y, top), to = Math.min(y + h, top + areaH);
        if (to > from) hits.add(new Hit(x, from, w, to - from, action));
    }

    private void card(DrawContext g, Config.Module m, int x, int y, int w, int h, int top, int areaH, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + CARD;
        Draw.rect(g, x, y, w, h, 6, hover ? 0xFF1D1D2B : 0xFF161621);
        if (m.anim > 0.01f) {
            Draw.gradient(g, x, y, w, CARD, 6, Colors.alpha(Colors.theme(y * 0.002f), 0.22f * m.anim),
                    Colors.alpha(Colors.theme(y * 0.002f + 0.3f), 0.02f));
        }
        String name = textRenderer.trimToWidth(m.name, w - 38);
        g.drawText(textRenderer, name, x + 7, y + (m.key > 0 || binding == m ? 4 : 8),
                m.enabled ? 0xFFFFFFFF : 0xFF9A9AAC, false);
        if (binding == m) {
            g.drawText(textRenderer, "нажми клавишу...", x + 7, y + 14, 0xFFFFD060, false);
        } else if (m.key > 0) {
            String key = InputUtil.fromKeyCode(m.key, 0).getLocalizedText().getString();
            g.drawText(textRenderer, "[" + key + "]", x + 7, y + 14, 0xFF6A6A7A, false);
        }

        int sx = x + w - 27;
        Draw.rect(g, sx, y + 7, 20, 10, 5, 0xFF33334A);
        if (m.anim > 0.01f) Draw.rect(g, sx, y + 7, 20, 10, 5, Colors.alpha(Colors.theme(0), m.anim));
        Draw.rect(g, sx + 1 + 10 * m.anim, y + 8, 8, 8, 4, 0xFFFFFFFF);

        clipped(x, y, w, CARD, top, areaH, button -> {
            if (button == 0) {
                m.enabled = !m.enabled;
                Notify.push(m.name + (m.enabled ? " включён" : " выключен"));
            } else if (button == 1) {
                m.expanded = !m.expanded;
            } else if (button == 2) {
                binding = m;
            }
        });

        if (!m.expanded) return;
        int sy = y + CARD;
        for (Config.Setting s : m.settings) {
            g.drawText(textRenderer, textRenderer.trimToWidth(s.name, w - 50), x + 7, sy + 2, 0xFFB8B8C8, false);
            String value = s.display();
            if (s.names == null) {
                g.drawText(textRenderer, value, x + w - 7 - textRenderer.getWidth(value), sy + 2, 0xFFFFFFFF, false);
                float k = (s.value - s.min) / (s.max - s.min);
                Draw.rect(g, x + 7, sy + 13, w - 14, 3, 1.5f, 0xFF2A2A3C);
                Draw.gradient(g, x + 7, sy + 13, (w - 14) * k, 3, 1.5f,
                        Colors.alpha(Colors.theme(0), 1f), Colors.alpha(Colors.theme(0.3f), 1f));
                Draw.rect(g, x + 4 + (w - 14) * k, sy + 11.5f, 6, 6, 3, 0xFFFFFFFF);
                int left = x + 7, span = w - 14;
                clipped(x, sy, w, SUB, top, areaH, button -> {
                    dragging = s;
                    dragX = left;
                    dragWidth = span;
                });
            } else {
                String chip = "< " + value + " >";
                int cw = textRenderer.getWidth(chip);
                Draw.rect(g, x + 7, sy + 11, w - 14, 9, 3, 0xFF222232);
                g.drawText(textRenderer, chip, x + (w - cw) / 2, sy + 11, Colors.alpha(Colors.theme(0), 1f), false);
                clipped(x, sy, w, SUB, top, areaH, button -> s.cycle(button == 1 ? -1 : 1));
            }
            sy += SUB;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Hit hit : List.copyOf(hits)) {
            if (!hit.contains(mx, my)) continue;
            hit.action().accept(button);
            if (dragging != null) drag(mx);
            return true;
        }
        return false;
    }

    private void drag(double mx) {
        double k = Math.max(0, Math.min(1, (mx - dragX) / dragWidth));
        dragging.set((float) (dragging.min + (dragging.max - dragging.min) * k));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (moving) {
            float[] p = Config.POSITIONS.getOrDefault("menu", new float[]{0, 0});
            Config.POSITIONS.put("menu", new float[]{p[0] + (float) (dx / width), p[1] + (float) (dy / height)});
            return true;
        }
        if (dragging == null) return false;
        drag(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        moving = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - vertical * 28));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding != null) {
            // Esc или Delete снимают бинд
            binding.key = keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE ? 0 : keyCode;
            binding = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (binding != null || search.length() >= 24) return false;
        search += chr;
        scroll = scrollTarget = 0;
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
