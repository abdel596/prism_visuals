package com.abdel.prism.hud;

import com.abdel.prism.config.Config;
import com.abdel.prism.feature.TargetTracker;
import com.abdel.prism.feature.TpsMeter;
import com.abdel.prism.render.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public final class Hud {
    private static final int PANEL = 0xA0101018;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;
    private static float shownHealth;

    public static void render(DrawContext g, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.options.hudHidden) return;
        TextRenderer font = mc.textRenderer;
        int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();

        countClicks(mc);
        if (Config.TINT.enabled) tint(g, w, h);

        int y = 5;
        if (Config.WATERMARK.enabled) {
            panel(g, 5, y, font.getWidth("PRISM VISUALS") + 10, 15);
            gradientText(g, font, "PRISM VISUALS", 10, y + 4);
            y += 19;
        }
        if (Config.INFO.enabled) {
            PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                    : mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
            String ping = entry == null ? "?" : Integer.toString(entry.getLatency());
            y = label(g, font, "FPS " + mc.getCurrentFps() + "  |  TPS " + String.format("%.1f", TpsMeter.tps())
                    + "  |  " + ping + " ms", 5, y);
        }
        if (Config.CLOCK.enabled) {
            y = label(g, font, LocalTime.now().format(TIME), 5, y);
            y = label(g, font, String.format("XYZ %d %d %d  %s", player.getBlockX(), player.getBlockY(),
                    player.getBlockZ(), player.getHorizontalFacing().asString()), 5, y);
        }
        if (Config.EFFECTS.enabled) {
            for (StatusEffectInstance effect : player.getStatusEffects()) {
                int seconds = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
                String name = effect.getEffectType().value().getName().getString();
                y = label(g, font, name + " " + (effect.getAmplifier() + 1) + "  " + time, 5, y);
            }
        }

        if (Config.LIST.enabled) moduleList(g, font, w);
        if (Config.KEYS.enabled) keystrokes(g, font, mc, h);
        if (Config.ARMOR.enabled) armor(g, font, player, w, h);
        if (Config.TARGET_HUD.enabled) targetHud(g, font, w, h);
        if (Config.CROSSHAIR.enabled && mc.options.getPerspective().isFirstPerson()) crosshair(g, w / 2, h / 2);
    }

    private static void panel(DrawContext g, int x, int y, int w, int h) {
        g.fill(x, y + 1, x + w, y + h - 1, PANEL);
        g.fill(x + 1, y, x + w - 1, y + 1, PANEL);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, PANEL);
        g.fill(x, y + 1, x + 1, y + h - 1, Colors.alpha(Colors.theme(y * 0.004f), 1f));
    }

    private static int label(DrawContext g, TextRenderer font, String text, int x, int y) {
        panel(g, x, y, font.getWidth(text) + 10, 13);
        g.drawText(font, text, x + 5, y + 3, 0xFFFFFFFF, true);
        return y + 15;
    }

    private static void gradientText(DrawContext g, TextRenderer font, String text, int x, int y) {
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            g.drawText(font, ch, x, y, Colors.alpha(Colors.theme(i * 0.04f), 1f), true);
            x += font.getWidth(ch);
        }
    }

    private static void moduleList(DrawContext g, TextRenderer font, int w) {
        List<String> names = Config.MODULES.stream()
                .filter(m -> m.enabled && m != Config.THEME && m != Config.LIST)
                .map(m -> m.name)
                .sorted(Comparator.comparingInt((String s) -> font.getWidth(s)).reversed())
                .toList();
        int y = 4, i = 0;
        for (String name : names) {
            int x = w - font.getWidth(name) - 8;
            int color = Colors.alpha(Colors.theme(i++ * 0.05f), 1f);
            g.fill(x - 3, y, w - 2, y + 11, PANEL);
            g.fill(w - 2, y, w, y + 11, color);
            g.drawText(font, name, x, y + 2, color, true);
            y += 11;
        }
    }

    private static void countClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.attackKey.isPressed(), r = mc.options.useKey.isPressed();
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    private static void keystrokes(DrawContext g, TextRenderer font, MinecraftClient mc, int h) {
        int x = 5, y = h - 90;
        key(g, font, "W", mc.options.forwardKey, x + 22, y, 20);
        key(g, font, "A", mc.options.leftKey, x, y + 22, 20);
        key(g, font, "S", mc.options.backKey, x + 22, y + 22, 20);
        key(g, font, "D", mc.options.rightKey, x + 44, y + 22, 20);
        key(g, font, "LMB " + LEFT.size(), mc.options.attackKey, x, y + 44, 31);
        key(g, font, "RMB " + RIGHT.size(), mc.options.useKey, x + 33, y + 44, 31);
        key(g, font, "SPACE", mc.options.jumpKey, x, y + 66, 64);
    }

    private static void key(DrawContext g, TextRenderer font, String text, KeyBinding bind, int x, int y, int w) {
        boolean down = bind.isPressed();
        g.fill(x, y, x + w, y + 20, down ? Colors.alpha(Colors.theme(x * 0.005f), 0.75f) : PANEL);
        g.drawText(font, text, x + (w - font.getWidth(text)) / 2, y + 6, 0xFFFFFFFF, true);
    }

    private static void armor(DrawContext g, TextRenderer font, ClientPlayerEntity player, int w, int h) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int x = w / 2 + 98, y = h - 20;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            g.drawItem(stack, x, y);
            if (stack.isDamageable()) {
                int percent = 100 - stack.getDamage() * 100 / stack.getMaxDamage();
                int color = 0xFF000000 | Colors.mix(0xFF4040, 0x50FF70, percent / 100f);
                g.drawText(font, percent + "%", x - 1, y - 9, color, true);
            }
            x += 24;
        }
    }

    private static void targetHud(DrawContext g, TextRenderer font, int w, int h) {
        LivingEntity target = TargetTracker.target();
        if (target == null) { shownHealth = 0; return; }
        int x = w / 2 + 20, y = h / 2 + 20, width = 130;
        float health = target.getHealth(), max = Math.max(1f, target.getMaxHealth());
        shownHealth += (health - shownHealth) * 0.12f;
        panel(g, x, y, width, 36);
        g.drawText(font, font.trimToWidth(target.getName().getString(), width - 12), x + 6, y + 5, 0xFFFFFFFF, true);
        g.drawText(font, String.format("%.1f HP", health), x + 6, y + 16, 0xFFB8B8C8, true);
        int bar = width - 12;
        g.fill(x + 6, y + 28, x + 6 + bar, y + 32, 0xFF2A2A36);
        int filled = (int) (bar * Math.max(0f, Math.min(1f, shownHealth / max)));
        for (int i = 0; i < filled; i++) {
            g.fill(x + 6 + i, y + 28, x + 7 + i, y + 32, Colors.alpha(Colors.theme(i / (float) bar * 0.5f), 1f));
        }
    }

    private static void tint(DrawContext g, int w, int h) {
        g.fill(0, 0, w, h, Colors.alpha(Colors.theme(0), Config.TINT.get(0)));
        float strength = Config.TINT.get(1);
        int dark = Colors.alpha(0x000000, strength), clear = 0;
        g.fillGradient(0, 0, w, h / 3, dark, clear);
        g.fillGradient(0, h - h / 3, w, h, clear, dark);
    }

    private static void crosshair(DrawContext g, int cx, int cy) {
        int radius = Config.CROSSHAIR.idx(0);
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            int x = cx + (int) Math.round(Math.cos(a) * radius);
            int y = cy + (int) Math.round(Math.sin(a) * radius);
            g.fill(x, y, x + 1, y + 1, Colors.alpha(Colors.theme(i / 48f), 1f));
        }
    }
}
