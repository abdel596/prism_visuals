package com.abdel.prism.hud;

import com.abdel.prism.config.Config;
import com.abdel.prism.render.Colors;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public final class Notify {
    private record Note(String text, long created) {}
    private static final List<Note> NOTES = new ArrayList<>();
    private static final long LIFE = 2200;

    public static void push(String text) {
        if (!Config.NOTIFY.enabled) return;
        NOTES.add(new Note(text, System.currentTimeMillis()));
        if (NOTES.size() > 5) NOTES.remove(0);
    }

    public static void render(DrawContext g, TextRenderer font, int w, int h) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.created() > LIFE);
        int y = h - 50;
        for (Note n : NOTES) {
            long age = now - n.created();
            float in = Math.min(1f, age / 200f), out = Math.min(1f, (LIFE - age) / 200f);
            float shown = Math.min(in, out);
            int width = font.getWidth(n.text()) + 16;
            int x = w - (int) ((width + 6) * shown);
            Draw.panel(g, x, y, width, 18);
            g.drawText(font, n.text(), x + 8, y + 5, 0xFFFFFFFF, true);
            Draw.rect(g, x + 4, y + 15, (width - 8) * (1 - age / (float) LIFE), 1.5f, 0.7f,
                    Colors.alpha(Colors.theme(0), 1f));
            y -= 22;
        }
    }
}
