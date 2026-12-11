package com.abdel.prism.gui;

import com.abdel.prism.config.Config;
import com.abdel.prism.hud.Draw;
import com.abdel.prism.render.Colors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Своё главное меню. */
public class PrismTitleScreen extends Screen {
    /** Игрок нажал «Обычное меню»: до перезапуска не подменяем. */
    public static boolean skipped;
    private static final String[] BUTTONS = {"Одиночная игра", "Сетевая игра", "Настройки", "Визуалы", "Обычное меню", "Выход"};
    private final float[] hover = new float[BUTTONS.length];
    private final long opened = System.currentTimeMillis();

    public PrismTitleScreen() { super(Text.literal("Prism")); }

    private int buttonY(int i) { return height / 2 - 40 + i * 24; }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF0A0618, 0xFF02020A);
        double t = System.currentTimeMillis() % 10_000_000L / 1000.0;
        for (int i = 0; i < 6; i++) {
            float x = (float) (width / 2.0 + Math.sin(t * 0.13 + i * 1.7) * width * 0.4);
            float y = (float) (height / 2.0 + Math.cos(t * 0.17 + i * 2.3) * height * 0.35);
            Draw.shadow(g, x - 8, y - 8, 16, 16, 8, 90, Colors.alpha(Colors.theme(i * 0.17f), 0.16f));
        }
        for (int i = 0; i < 140; i++) {
            double r = Math.abs(Math.sin(i * 91.7) * 43758.5) % 1.0;
            double r2 = Math.abs(Math.sin(i * 37.3) * 24634.6) % 1.0;
            int x = (int) ((r * width + t * (2 + r2 * 6)) % width);
            int y = (int) (r2 * height);
            int alpha = (int) (90 + 90 * Math.sin(t * 2 + i));
            g.fill(x, y, x + 1, y + 1, (Math.max(20, alpha) << 24) | 0xFFFFFF);
        }
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        float intro = Math.min(1f, (System.currentTimeMillis() - opened) / 500f);
        float ease = 1 - (1 - intro) * (1 - intro) * (1 - intro);

        g.getMatrices().push();
        g.getMatrices().translate(width / 2f, height / 2f - 88 - (1 - ease) * 30, 0);
        g.getMatrices().scale(3, 3, 1);
        g.drawCenteredTextWithShadow(textRenderer, "PRISM", 0, 0, Colors.alpha(Colors.theme(0), 1f));
        g.getMatrices().pop();
        g.drawCenteredTextWithShadow(textRenderer, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                width / 2, height / 2 - 55, 0xFFB8B8C8);

        for (int i = 0; i < BUTTONS.length; i++) {
            int y = buttonY(i);
            int x = width / 2 - 90 + (int) ((1 - ease) * (i % 2 == 0 ? -80 : 80));
            boolean over = mouseX >= x && mouseX < x + 180 && mouseY >= y && mouseY < y + 20;
            hover[i] += ((over ? 1 : 0) - hover[i]) * 0.2f;
            float grow = hover[i] * 5;
            Draw.shadow(g, x - grow, y, 180 + grow * 2, 20, 7, 9, Colors.alpha(Colors.theme(i * 0.1f), hover[i] * 0.5f));
            Draw.rect(g, x - grow, y, 180 + grow * 2, 20, 7, 0xD0141420);
            if (hover[i] > 0.02f) {
                Draw.gradient(g, x - grow, y, 180 + grow * 2, 20, 7,
                        Colors.alpha(Colors.theme(i * 0.1f), hover[i] * 0.6f),
                        Colors.alpha(Colors.theme(i * 0.1f + 0.3f), hover[i] * 0.25f));
            }
            g.drawCenteredTextWithShadow(textRenderer, BUTTONS[i], x + 90, y + 6, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || mx < width / 2.0 - 90 || mx >= width / 2.0 + 90) return false;
        for (int i = 0; i < BUTTONS.length; i++) {
            if (my < buttonY(i) || my >= buttonY(i) + 20) continue;
            switch (i) {
                case 0 -> client.setScreen(new SelectWorldScreen(this));
                case 1 -> client.setScreen(new MultiplayerScreen(this));
                case 2 -> client.setScreen(new OptionsScreen(this, client.options));
                case 3 -> client.setScreen(new MenuScreen());
                case 4 -> {
                    skipped = true;
                    client.setScreen(new TitleScreen());
                }
                default -> {
                    Config.save();
                    client.scheduleStop();
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
