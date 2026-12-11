package com.abdel.prism.gui;

import com.abdel.prism.config.Config;
import com.abdel.prism.config.Config.Category;
import com.abdel.prism.feature.Sounds;
import com.abdel.prism.hud.Draw;
import com.abdel.prism.hud.Notify;
import com.abdel.prism.render.Colors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * Меню: вкладки сверху, широкие карточки в две колонки и док с подразделами снизу.
 * ЛКМ включает, ПКМ или «...» открывает настройки, колёсико назначает клавишу.
 */
public class MenuScreen extends Screen {
    private static final int TOP = 34, CARD = 28, SUB = 20, GAP = 5;

    private record Section(Category category, Item icon) {}
    private record Tab(String title, List<Section> sections) {}

    private static final List<Tab> TABS = List.of(
            new Tab("Visuals", List.of(new Section(Category.TARGET, Items.DIAMOND_SWORD),
                    new Section(Category.VIEW, Items.SPYGLASS), new Section(Category.PLAYER, Items.FEATHER),
                    new Section(Category.COSMETIC, Items.GOLDEN_HELMET))),
            new Tab("World", List.of(new Section(Category.SKY, Items.NETHER_STAR),
                    new Section(Category.WORLD, Items.GRASS_BLOCK))),
            new Tab("HUD", List.of(new Section(Category.HUD, Items.PAINTING))),
            new Tab("Utilities", List.of(new Section(Category.UTIL, Items.COMPASS),
                    new Section(Category.SOUND, Items.NOTE_BLOCK), new Section(Category.BOOST, Items.REDSTONE))),
            new Tab("Fun", List.of(new Section(Category.FUN, Items.CAKE))));

    private static int tab;
    private static int section;
    private static boolean settingsOpen;

    private record Hit(float x, float y, float w, float h, IntConsumer action) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Hit> hits = new ArrayList<>();
    private String search = "";
    private boolean searching;
    private double scroll, scrollTarget, maxScroll;
    private Config.Setting dragging;
    private float dragX, dragWidth;
    private Config.Module binding;
    private boolean moving;
    private float open;
    private long lastFrame = System.nanoTime();

    public MenuScreen() { super(Text.literal("Prism Visuals")); }

    private static int accent(float alpha) { return Colors.alpha(Colors.theme(0), alpha); }

    private void reset() {
        search = "";
        searching = false;
        scroll = scrollTarget = 0;
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x7005050A);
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

        int w = Math.min(480, width - 12), h = Math.min(290, height - 44);
        float[] moved = Config.POSITIONS.getOrDefault("menu", new float[]{0, 0});
        int x = Math.max(0, Math.min(width - w, (width - w) / 2 + (int) (moved[0] * width)));
        int y = Math.max(0, Math.min(height - h - 30, (height - h - 30) / 2 + (int) (moved[1] * height)));
        int slide = (int) ((1 - open) * 30);
        switch (Config.MENU.idx(0)) {
            case 0 -> y += slide;
            case 1 -> y -= slide;
            case 2 -> x -= slide;
            default -> x += slide;
        }

        Draw.shadow(g, x, y, w, h, 12, 22, accent(0.3f));
        Draw.rect(g, x, y, w, h, 12, 0xF4121218);
        g.fill(x + 8, y + TOP, x + w - 8, y + TOP + 1, 0x18FFFFFF);

        header(g, x, y, w, mouseX, mouseY);
        content(g, x + 8, y + TOP + 6, w - 16, h - TOP - 12, mouseX, mouseY, dt);
        if (!settingsOpen && search.isEmpty()) dock(g, x, y + h + 4, w, mouseX, mouseY);
        // перетаскивание окна: добавляется последним, чтобы кнопки шапки имели приоритет
        hits.add(new Hit(x, y, w, TOP, button -> {
            if (button == 1) Config.POSITIONS.remove("menu");
            else moving = true;
        }));
    }

    private void header(DrawContext g, int x, int y, int w, int mouseX, int mouseY) {
        // логотип: призма из трёх штрихов
        for (int i = 0; i < 9; i++) {
            g.fill(x + 12 + i, y + 22 - i * 13 / 8, x + 14 + i, y + 23 - i * 13 / 8, accent(1f));
            g.fill(x + 20 + i, y + 9 + i * 13 / 8, x + 22 + i, y + 10 + i * 13 / 8, accent(1f));
        }
        g.fill(x + 12, y + 22, x + 30, y + 23, accent(1f));

        int tx = x + 40;
        for (int i = 0; i < TABS.size(); i++) {
            int index = i;
            String title = TABS.get(i).title();
            int tw = textRenderer.getWidth(title);
            Hit hit = new Hit(tx - 4, y + 8, tw + 8, 18, button -> {
                tab = index;
                section = 0;
                settingsOpen = false;
                reset();
            });
            hits.add(hit);
            boolean active = i == tab && !settingsOpen && search.isEmpty();
            if (active) Draw.rect(g, tx - 5, y + 9, tw + 10, 17, 6, 0xFF23232E);
            g.drawText(textRenderer, title, tx, y + 13,
                    active ? 0xFFFFFFFF : hit.contains(mouseX, mouseY) ? 0xFFB0B0C0 : 0xFF5E5E6C, false);
            tx += tw + 8;
            if (i < TABS.size() - 1) g.fill(tx, y + 12, tx + 1, y + 22, 0x20FFFFFF);
            tx += 9;
        }

        // аватар игрока
        int ax = x + w - 30;
        Draw.rect(g, ax - 1, y + 7, 22, 22, 7, 0xFFFFFFFF);
        if (client.player != null) {
            PlayerSkinDrawer.draw(g, client.player.getSkinTextures(), ax + 1, y + 9, 18);
        } else {
            g.drawText(textRenderer, "P", ax + 7, y + 14, accent(1f), false);
        }
        Draw.rect(g, ax + 16, y + 24, 6, 6, 3, 0xFF3BD16F);

        // шестерёнка
        int gx = ax - 26;
        hits.add(new Hit(gx - 4, y + 8, 18, 18, button -> {
            settingsOpen = !settingsOpen;
            reset();
        }));
        int gear = settingsOpen ? accent(1f) : 0xFF6A6A78;
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i;
            Draw.rect(g, gx + 4 + (float) Math.cos(a) * 5, y + 15.5f + (float) Math.sin(a) * 5, 3, 3, 1, gear);
        }
        Draw.rect(g, gx + 2, y + 13.5f, 7, 7, 3.5f, gear);
        Draw.rect(g, gx + 4, y + 15.5f, 3, 3, 1.5f, 0xFF121218);

        // лупа
        int lx = gx - 24;
        hits.add(new Hit(lx - 4, y + 8, 18, 18, button -> {
            searching = !searching;
            if (!searching) search = "";
            settingsOpen = false;
        }));
        int glass = searching ? accent(1f) : 0xFF6A6A78;
        Draw.rect(g, lx, y + 11, 10, 10, 5, glass);
        Draw.rect(g, lx + 2, y + 13, 6, 6, 3, 0xFF121218);
        for (int i = 0; i < 4; i++) g.fill(lx + 8 + i, y + 19 + i, lx + 10 + i, y + 21 + i, glass);

        if (searching) {
            int sw = Math.max(0, lx - 8 - tx);
            if (sw > 40) {
                Draw.rect(g, tx, y + 8, sw, 18, 6, 0xFF1B1B24);
                String shown = textRenderer.trimToWidth(search.isEmpty() ? "поиск..." : search + "_", sw - 8);
                g.drawText(textRenderer, shown, tx + 5, y + 13, search.isEmpty() ? 0xFF5C5C6E : 0xFFFFFFFF, false);
            }
        }
    }

    private List<Config.Module> visible() {
        if (!search.isEmpty()) {
            String query = search.toLowerCase(Locale.ROOT);
            return Config.MODULES.stream().filter(m -> m.name.toLowerCase(Locale.ROOT).contains(query)).toList();
        }
        if (settingsOpen) return List.of(Config.THEME, Config.MENU, Config.TITLE, Config.CLICKSOUND, Config.NOTIFY);
        Category category = TABS.get(tab).sections().get(section).category();
        return Config.MODULES.stream().filter(m -> m.category == category).toList();
    }

    private void content(DrawContext g, int x, int y, int w, int h, int mouseX, int mouseY, float dt) {
        int areaH = h;
        if (settingsOpen && search.isEmpty()) {
            configRow(g, x, y + h - 20, w, mouseX, mouseY);
            areaH = h - 26;
        }
        boolean wardrobe = !settingsOpen && search.isEmpty() && client.player != null
                && (TABS.get(tab).sections().get(section).category() == Category.COSMETIC
                || TABS.get(tab).sections().get(section).category() == Category.TARGET);
        if (wardrobe) {
            button(g, x, y, w, "Гардероб: выбрать и посмотреть на себе", mouseX, mouseY,
                    b -> client.setScreen(new WardrobeScreen()));
            y += 25;
            areaH -= 25;
        }
        int columnW = (w - GAP * 2) / 2;
        float[] heights = {0, 0};
        g.enableScissor(x, y, x + w, y + areaH);
        for (Config.Module m : visible()) {
            int column = heights[0] <= heights[1] ? 0 : 1;
            int cx = x + column * (columnW + GAP * 2);
            int cy = y + (int) (heights[column] - scroll);
            int cardH = CARD + (m.expanded ? m.settings.size() * SUB + 4 : 0);
            m.anim += ((m.enabled ? 1 : 0) - m.anim) * Math.min(1, dt * 15);
            if (cy + cardH > y && cy < y + areaH) card(g, m, cx, cy, columnW, cardH, y, areaH, mouseX, mouseY);
            heights[column] += cardH + GAP;
        }
        g.disableScissor();
        float total = Math.max(heights[0], heights[1]);
        maxScroll = Math.max(0, total - areaH);
        scrollTarget = Math.min(scrollTarget, maxScroll);
    }

    private void configRow(DrawContext g, int x, int y, int w, int mouseX, int mouseY) {
        g.drawText(textRenderer, "Конфиги", x + 2, y + 6, 0xFF6A6A7A, false);
        int sx = x + 52;
        for (int i = 1; i <= 3; i++) {
            int slot = i;
            button(g, sx, y, 22, Integer.toString(i), mouseX, mouseY, button -> {
                if (button == 1) {
                    Config.saveSlot(slot);
                    Notify.push("Сохранено в слот " + slot);
                } else {
                    Notify.push(Config.loadSlot(slot) ? "Загружен слот " + slot : "Слот " + slot + " пуст");
                }
            });
            sx += 26;
        }
        if (client.player != null) {
            button(g, x + w - 164, y, 68, "Гардероб", mouseX, mouseY, b -> client.setScreen(new WardrobeScreen()));
        }
        button(g, x + w - 92, y, 92, "Редактор HUD", mouseX, mouseY, b -> client.setScreen(new HudEditScreen()));
    }

    private void button(DrawContext g, int x, int y, int w, String text, int mouseX, int mouseY, IntConsumer action) {
        Hit hit = new Hit(x, y, w, 20, action);
        hits.add(hit);
        Draw.rect(g, x, y, w, 20, 6, hit.contains(mouseX, mouseY) ? accent(0.7f) : 0xFF1E1E28);
        g.drawText(textRenderer, text, x + (w - textRenderer.getWidth(text)) / 2, y + 6, 0xFFFFFFFF, false);
    }

    private void dock(DrawContext g, int x, int y, int w, int mouseX, int mouseY) {
        List<Section> sections = TABS.get(tab).sections();
        int dw = sections.size() * 28 + 6;
        int dx = x + (w - dw) / 2;
        g.getMatrices().push();
        g.getMatrices().translate(0, 0, 300); // поверх иконок и текста карточек
        Draw.shadow(g, dx, y, dw, 26, 8, 8, 0x90000000);
        Draw.rect(g, dx, y, dw, 26, 8, 0xFF1A1A22);
        String tooltip = null;
        for (int i = 0; i < sections.size(); i++) {
            int index = i, bx = dx + 5 + i * 28;
            Hit hit = new Hit(bx, y + 3, 24, 20, button -> {
                section = index;
                reset();
            });
            hits.add(hit);
            if (i == section) Draw.rect(g, bx, y + 3, 24, 20, 6, accent(0.9f));
            g.drawItem(new ItemStack(sections.get(i).icon()), bx + 4, y + 5);
            if (hit.contains(mouseX, mouseY)) tooltip = sections.get(i).category().title;
        }
        if (tooltip != null) {
            int tw = textRenderer.getWidth(tooltip);
            Draw.rect(g, x + (w - tw) / 2f - 5, y - 15, tw + 10, 13, 4, 0xFF26263A);
            g.drawText(textRenderer, tooltip, x + (w - tw) / 2, y - 12, 0xFFFFFFFF, false);
        }
        g.getMatrices().pop();
    }

    private void clipped(float x, float y, float w, float h, int top, int areaH, IntConsumer action) {
        float from = Math.max(y, top), to = Math.min(y + h, top + areaH);
        if (to > from) hits.add(new Hit(x, from, w, to - from, action));
    }

    private void card(DrawContext g, Config.Module m, int x, int y, int w, int h, int top, int areaH,
                      int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + CARD
                && mouseY >= top && mouseY < top + areaH;
        Draw.rect(g, x, y, w, h, 8, m.enabled || hover ? 0xFF25252F : 0xFF17171E);
        Draw.rect(g, x + 1, y + 1, w - 2, h - 2, 7, m.enabled || hover ? 0xFF1C1C24 : 0xFF141419);
        if (hover) Draw.rect(g, x - 4, y + 6, 3, CARD - 12, 1.5f, accent(1f));

        int textColor = m.enabled ? 0xFFEDEDF5 : hover ? 0xFFA0A0AE : 0xFF55555F;
        String name = textRenderer.trimToWidth(m.name, w - 62);
        boolean second = m.key > 0 || binding == m;
        g.drawText(textRenderer, name, x + 10, y + (second ? 6 : 10), textColor, false);
        if (binding == m) {
            g.drawText(textRenderer, "нажми клавишу...", x + 10, y + 17, 0xFFFFD060, false);
        } else if (m.key > 0) {
            String key = InputUtil.fromKeyCode(m.key, 0).getLocalizedText().getString();
            g.drawText(textRenderer, "[" + key + "]", x + 10, y + 17, 0xFF55556A, false);
        }

        int sx = x + w - 30;
        Draw.rect(g, sx, y + 8, 22, 12, 6, 0xFF26262F);
        if (m.anim > 0.01f) Draw.rect(g, sx, y + 8, 22, 12, 6, accent(m.anim));
        Draw.rect(g, sx + 2 + 10 * m.anim, y + 10, 8, 8, 4, m.enabled ? 0xFFFFFFFF : 0xFF55555F);

        // «...» открывает настройки; регистрируется раньше всей карточки
        if (!m.settings.isEmpty()) {
            for (int i = 0; i < 3; i++) Draw.rect(g, sx - 18 + i * 4, y + 13, 2, 2, 1, m.expanded ? accent(1f) : textColor);
            clipped(sx - 22, y + 6, 18, 16, top, areaH, button -> m.expanded = !m.expanded);
        }
        clipped(x, y, w, CARD, top, areaH, button -> {
            if (button == 0) {
                m.enabled = !m.enabled;
                Sounds.click(m.enabled);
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
            g.drawText(textRenderer, textRenderer.trimToWidth(s.name, w - 54), x + 10, sy + 1, 0xFF9A9AAA, false);
            String value = s.display();
            if (s.names == null) {
                g.drawText(textRenderer, value, x + w - 10 - textRenderer.getWidth(value), sy + 1, 0xFFFFFFFF, false);
                float k = (s.value - s.min) / (s.max - s.min);
                Draw.rect(g, x + 10, sy + 13, w - 20, 3, 1.5f, 0xFF2A2A36);
                Draw.rect(g, x + 10, sy + 13, (w - 20) * k, 3, 1.5f, accent(1f));
                Draw.rect(g, x + 7 + (w - 20) * k, sy + 11.5f, 6, 6, 3, 0xFFFFFFFF);
                int left = x + 10, span = w - 20;
                clipped(x, sy, w, SUB, top, areaH, button -> {
                    dragging = s;
                    dragX = left;
                    dragWidth = span;
                });
            } else {
                Draw.rect(g, x + 10, sy + 10, w - 20, 10, 4, 0xFF22222C);
                String chip = "<  " + value + "  >";
                g.drawText(textRenderer, chip, x + (w - textRenderer.getWidth(chip)) / 2, sy + 11, accent(1f), false);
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
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - vertical * 30));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding != null) {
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
        searching = true;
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
