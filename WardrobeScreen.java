package com.abdel.prism.gui;

import com.abdel.prism.config.Config;
import com.abdel.prism.feature.Sounds;
import com.abdel.prism.hud.Draw;
import com.abdel.prism.render.Colors;
import com.abdel.prism.render.Extras;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.Perspective;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Гардероб: камера смотрит на персонажа, слева косметика, справа эффекты килла по кругу. */
public class WardrobeScreen extends Screen {
    private static final int ROW = 14, PANEL = 104;
    private Perspective before;
    private int timer = 5;

    public WardrobeScreen() { super(Text.literal("Гардероб")); }

    private static List<Config.Module> items() {
        return List.of(Config.HAT, Config.CROWN, Config.HALO, Config.HORNS, Config.EARS, Config.GLASSES,
                Config.HEADPHONES, Config.SCARF, Config.CAPE, Config.BACKPACK, Config.WINGS, Config.TAIL, Config.PET);
    }

    @Override
    protected void init() {
        if (before == null) before = client.options.getPerspective();
        client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
    }

    @Override
    public void tick() {
        if (client.player == null || --timer > 0) return;
        timer = 65;
        playKill(client);
    }

    private static void playKill(MinecraftClient client) {
        double yaw = Math.toRadians(client.player.bodyYaw);
        // чуть сбоку и позади, чтобы эффект не закрывал персонажа
        Vec3d side = new Vec3d(Math.cos(yaw), 0, Math.sin(yaw)).multiply(2.4);
        Vec3d back = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw)).multiply(1.5);
        Extras.preview(client.player.getPos().add(side).add(back));
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        // без затемнения и размытия, персонажа должно быть видно
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        List<Config.Module> items = items();
        Draw.panel(g, 8, 8, PANEL, items.size() * ROW + 22);
        g.drawText(textRenderer, "Косметика", 16, 14, 0xFFFFFFFF, false);
        for (int i = 0; i < items.size(); i++) {
            row(g, 12, 26 + i * ROW, items.get(i).name, items.get(i).enabled, mouseX, mouseY);
        }
        String[] effects = Config.KILL.settings.get(0).names;
        int x = width - PANEL - 8;
        Draw.panel(g, x, 8, PANEL, effects.length * ROW + 22);
        g.drawText(textRenderer, "Эффект килла", x + 8, 14, 0xFFFFFFFF, false);
        for (int i = 0; i < effects.length; i++) {
            row(g, x + 4, 26 + i * ROW, effects[i], Config.KILL.idx(0) == i, mouseX, mouseY);
        }
        g.drawCenteredTextWithShadow(textRenderer, "Esc: закрыть", width / 2, height - 14, 0xFFFFFFFF);
    }

    private void row(DrawContext g, int x, int y, String name, boolean on, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + PANEL - 8 && mouseY >= y && mouseY < y + ROW - 1;
        if (on || hover) Draw.rect(g, x, y, PANEL - 8, ROW - 1, 4, Colors.alpha(Colors.theme(0), on ? 0.85f : 0.3f));
        g.drawText(textRenderer, textRenderer.trimToWidth(name, PANEL - 16), x + 4, y + 3,
                on ? 0xFFFFFFFF : 0xFFA0A0B0, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int index = (int) Math.floor((my - 26) / ROW);
        if (index < 0) return false;
        if (mx >= 12 && mx < 8 + PANEL && index < items().size()) {
            Config.Module m = items().get(index);
            m.enabled = !m.enabled;
            Sounds.click(m.enabled);
            return true;
        }
        if (mx >= width - PANEL - 4 && mx < width - 12 && index < Config.KILL.settings.get(0).names.length) {
            Config.KILL.settings.get(0).set(index);
            Config.KILL.enabled = true;
            Sounds.click(true);
            if (client.player != null) playKill(client);
            timer = 65;
            return true;
        }
        return false;
    }

    @Override
    public void removed() {
        if (before != null) client.options.setPerspective(before);
        Config.save();
    }

    @Override
    public boolean shouldPause() { return false; }
}
