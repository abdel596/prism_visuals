package com.abdel.prism.hud;

import com.abdel.prism.config.Config;
import com.abdel.prism.feature.TargetTracker;
import com.abdel.prism.feature.TpsMeter;
import com.abdel.prism.render.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public final class Hud {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static final long STARTED = System.currentTimeMillis();
    private static final int[] FPS = new int[60];
    private static int fpsIndex;
    private static long lastSample;
    private static boolean leftDown, rightDown;
    private static float shownHealth;

    /** Рисует элемент в точке (x, y). При preview показывает пример, даже если данных нет. */
    private interface Painter {
        void paint(DrawContext g, MinecraftClient mc, int x, int y, boolean preview);
    }

    /** Перетаскиваемый элемент. Позиция по умолчанию задана долями экрана. */
    public record Element(Config.Module module, int w, int h, float dx, float dy, Painter painter) {
        public int x(int screen) {
            float[] p = Config.POSITIONS.get(module.id);
            return Math.max(0, Math.min(screen - w, (int) ((p == null ? dx : p[0]) * screen)));
        }
        public int y(int screen) {
            float[] p = Config.POSITIONS.get(module.id);
            return Math.max(0, Math.min(screen - h, (int) ((p == null ? dy : p[1]) * screen)));
        }
        public void draw(DrawContext g, boolean preview) {
            MinecraftClient mc = MinecraftClient.getInstance();
            painter.paint(g, mc, x(g.getScaledWindowWidth()), y(g.getScaledWindowHeight()), preview);
        }
    }

    public static final List<Element> ELEMENTS = new ArrayList<>();

    static {
        ELEMENTS.add(new Element(Config.WATERMARK, 190, 18, 0.34f, 0.01f, Hud::watermark));
        ELEMENTS.add(new Element(Config.INFO, 150, 16, 0.01f, 0.09f, Hud::info));
        ELEMENTS.add(new Element(Config.CLOCK, 130, 28, 0.01f, 0.17f, Hud::clock));
        ELEMENTS.add(new Element(Config.SPEED, 80, 16, 0.01f, 0.29f, Hud::speed));
        ELEMENTS.add(new Element(Config.SESSION, 110, 28, 0.01f, 0.37f, Hud::session));
        ELEMENTS.add(new Element(Config.EFFECTS, 120, 50, 0.01f, 0.49f, Hud::effects));
        ELEMENTS.add(new Element(Config.KEYS, 64, 86, 0.01f, 0.68f, Hud::keys));
        ELEMENTS.add(new Element(Config.COMPASS, 160, 18, 0.34f, 0.09f, Hud::compass));
        ELEMENTS.add(new Element(Config.TARGET_HUD, 130, 36, 0.54f, 0.57f, Hud::target));
        ELEMENTS.add(new Element(Config.ARMOR, 96, 28, 0.70f, 0.89f, Hud::armor));
        ELEMENTS.add(new Element(Config.COUNTERS, 48, 20, 0.22f, 0.91f, Hud::counters));
        ELEMENTS.add(new Element(Config.INVENTORY, 170, 62, 0.64f, 0.62f, Hud::inventory));
        ELEMENTS.add(new Element(Config.GRAPH, 128, 40, 0.72f, 0.74f, Hud::graph));
        ELEMENTS.add(new Element(Config.COMBO, 70, 16, 0.44f, 0.40f, Hud::combo));
        ELEMENTS.add(new Element(Config.BIGCLOCK, 110, 36, 0.44f, 0.10f, Hud::bigClock));
        ELEMENTS.add(new Element(Config.CUSTOMTEXT, 100, 16, 0.44f, 0.20f, Hud::customText));
        ELEMENTS.add(new Element(Config.KEYLIST, 120, 60, 0.80f, 0.18f, Hud::keyList));
        ELEMENTS.add(new Element(Config.FOOD, 110, 16, 0.80f, 0.56f, Hud::food));
        ELEMENTS.add(new Element(Config.HELD, 130, 16, 0.40f, 0.80f, Hud::held));
        ELEMENTS.add(new Element(Config.HITCOUNT, 80, 16, 0.80f, 0.35f, Hud::hitCount));
        ELEMENTS.add(new Element(Config.COOLDOWNS, 120, 20, 0.54f, 0.72f, Hud::cooldowns));
        ELEMENTS.add(new Element(Config.WORLDINFO, 110, 28, 0.80f, 0.45f, Hud::worldInfo));
    }

    public static void render(DrawContext g, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();

        sample(mc);
        if (Config.TINT.enabled) tint(g, w, h);
        FunHud.render(g, w, h);
        if (Config.LOWHP.enabled && mc.player.getHealth() <= Config.LOWHP.get(0) && mc.player.isAlive()) {
            float pulse = 0.35f + 0.2f * (float) Math.sin(System.currentTimeMillis() % 100_000L / 160.0);
            int red = Colors.alpha(0xFF0020, pulse);
            g.fillGradient(0, 0, w, h / 4, red, 0x00FF0020);
            g.fillGradient(0, h - h / 4, w, h, 0x00FF0020, red);
        }
        if (Config.CROSS.enabled && mc.options.getPerspective().isFirstPerson()) customCross(g, w / 2, h / 2);
        for (Element e : ELEMENTS) if (e.module().enabled) e.draw(g, false);
        if (Config.LIST.enabled) moduleList(g, mc.textRenderer, w);
        if (Config.CROSSHAIR.enabled && mc.options.getPerspective().isFirstPerson()) crosshair(g, w / 2, h / 2);
        Notify.render(g, mc.textRenderer, w, h);
    }

    private static void sample(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.attackKey.isPressed(), r = mc.options.useKey.isPressed();
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
        if (now - lastSample > 200) {
            lastSample = now;
            FPS[fpsIndex] = mc.getCurrentFps();
            fpsIndex = (fpsIndex + 1) % FPS.length;
        }
    }

    private static void line(DrawContext g, MinecraftClient mc, String text, int x, int y) {
        Draw.panel(g, x, y, mc.textRenderer.getWidth(text) + 12, 14);
        g.drawText(mc.textRenderer, text, x + 6, y + 3, 0xFFFFFFFF, true);
    }

    /** Заголовок панели со значком и строками под ним. */
    private static void header(DrawContext g, MinecraftClient mc, String title, int x, int y, int w, int rows) {
        Draw.shadow(g, x, y, w, 18 + rows * 13, 6, 6, 0x50000000);
        Draw.rect(g, x, y, w, 18 + rows * 13, 6, 0xD8141419);
        Draw.rect(g, x + 6, y + 6, 6, 6, 3, Colors.alpha(Colors.theme(0), 1f));
        g.drawText(mc.textRenderer, title, x + 17, y + 5, 0xFFFFFFFF, false);
    }

    /** Строка панели: цветная метка, название слева, значение в плашке справа. */
    private static void entry(DrawContext g, MinecraftClient mc, String name, String value, int x, int y, int w) {
        Draw.rect(g, x + 5, y + 2, 2, 8, 1, Colors.alpha(Colors.theme(y * 0.01f), 1f));
        int vw = mc.textRenderer.getWidth(value);
        g.drawText(mc.textRenderer, mc.textRenderer.trimToWidth(name, w - vw - 24), x + 11, y + 2, 0xFFD0D0DA, false);
        Draw.rect(g, x + w - vw - 10, y, vw + 6, 12, 3, 0xFF24242E);
        g.drawText(mc.textRenderer, value, x + w - vw - 7, y + 2, 0xFFFFFFFF, false);
    }

    private static void watermark(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        TextRenderer font = mc.textRenderer;
        String name = Config.STREAMER.enabled ? "Игрок" : mc.player.getName().getString();
        PlayerListEntry self = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        String ping = (self == null ? 0 : self.getLatency()) + " ms";
        String fps = mc.getCurrentFps() + " FPS";
        int w = 62 + font.getWidth(name) + font.getWidth(ping) + font.getWidth(fps);
        Draw.shadow(g, x, y, w, 18, 9, 7, 0x60000000);
        Draw.rect(g, x, y, w, 18, 9, 0xE0141419);
        Draw.rect(g, x + 7, y + 6, 6, 6, 3, Colors.alpha(Colors.theme(0), 1f));
        PlayerSkinDrawer.draw(g, mc.player.getSkinTextures(), x + 19, y + 4, 10);
        int cx = x + 33;
        g.drawText(font, name, cx, y + 5, 0xFFFFFFFF, false);
        cx += font.getWidth(name) + 10;
        g.drawText(font, ping, cx, y + 5, 0xFFB8B8C8, false);
        cx += font.getWidth(ping) + 10;
        g.drawText(font, fps, cx, y + 5, 0xFFB8B8C8, false);
    }

    private static void info(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        String ping = entry == null ? "?" : Integer.toString(entry.getLatency());
        line(g, mc, "FPS " + mc.getCurrentFps() + " | TPS " + String.format("%.1f", TpsMeter.tps())
                + " | " + ping + " ms", x, y);
    }

    private static void clock(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        ClientPlayerEntity p = mc.player;
        line(g, mc, LocalTime.now().format(TIME), x, y);
        String position = Config.STREAMER.enabled ? "XYZ скрыто" : String.format("XYZ %d %d %d %s",
                p.getBlockX(), p.getBlockY(), p.getBlockZ(), p.getHorizontalFacing().asString());
        line(g, mc, position, x, y + 15);
    }

    private static void speed(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        ClientPlayerEntity p = mc.player;
        double bps = Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ) * 20;
        line(g, mc, String.format("%.2f блок/с", bps), x, y);
    }

    private static void session(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        long s = (System.currentTimeMillis() - STARTED) / 1000;
        Runtime rt = Runtime.getRuntime();
        line(g, mc, String.format("%d:%02d:%02d | киллы %d", s / 3600, s / 60 % 60, s % 60, TargetTracker.kills()), x, y);
        line(g, mc, "RAM " + (rt.totalMemory() - rt.freeMemory()) / 1048576 + " MB", x, y + 15);
    }

    private static void effects(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        if (list.isEmpty() && !preview) return;
        header(g, mc, "Potions", x, y, 120, Math.max(1, list.size()));
        int row = y + 17;
        for (StatusEffectInstance effect : list) {
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
            entry(g, mc, effect.getEffectType().value().getName().getString() + " " + (effect.getAmplifier() + 1),
                    time, x, row, 120);
            row += 13;
        }
        if (list.isEmpty()) entry(g, mc, "Speed 2", "1:04", x, row, 120);
    }

    private static void keys(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        key(g, mc, "W", mc.options.forwardKey, x + 22, y, 20);
        key(g, mc, "A", mc.options.leftKey, x, y + 22, 20);
        key(g, mc, "S", mc.options.backKey, x + 22, y + 22, 20);
        key(g, mc, "D", mc.options.rightKey, x + 44, y + 22, 20);
        key(g, mc, "L " + LEFT.size(), mc.options.attackKey, x, y + 44, 31);
        key(g, mc, "R " + RIGHT.size(), mc.options.useKey, x + 33, y + 44, 31);
        key(g, mc, "SPACE", mc.options.jumpKey, x, y + 66, 64);
    }

    private static void key(DrawContext g, MinecraftClient mc, String text, KeyBinding bind, int x, int y, int w) {
        Draw.rect(g, x, y, w, 20, 4, bind.isPressed() ? Colors.alpha(Colors.theme(x * 0.005f), 0.8f) : 0xB00E0E16);
        g.drawText(mc.textRenderer, text, x + (w - mc.textRenderer.getWidth(text)) / 2, y + 6, 0xFFFFFFFF, true);
    }

    private static void compass(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        Draw.panel(g, x, y, 160, 18);
        float yaw = MathHelper.wrapDegrees(mc.player.getYaw());
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        for (int i = 0; i < 24; i++) {
            float offset = MathHelper.wrapDegrees(i * 15 - yaw);
            if (Math.abs(offset) > 70) continue;
            int px = x + 80 + (int) offset;
            if (i % 3 == 0) {
                String name = names[i / 3];
                g.drawText(mc.textRenderer, name, px - mc.textRenderer.getWidth(name) / 2, y + 6, 0xFFFFFFFF, true);
            } else {
                g.fill(px, y + 7, px + 1, y + 12, 0x90FFFFFF);
            }
        }
        Draw.rect(g, x + 79, y + 14, 2, 4, 1, Colors.alpha(Colors.theme(0), 1f));
    }

    private static void target(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        LivingEntity target = TargetTracker.target();
        if (target == null && preview) target = mc.player;
        if (target == null) { shownHealth = 0; return; }
        float health = target.getHealth(), max = Math.max(1f, target.getMaxHealth());
        shownHealth += (health - shownHealth) * 0.12f;
        Draw.shadow(g, x, y, 130, 36, 7, 7, 0x60000000);
        Draw.rect(g, x, y, 130, 36, 7, 0xE0141419);
        String name = target.getName().getString();
        if (target instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(g, player.getSkinTextures(), x + 6, y + 6, 24);
            if (Config.STREAMER.enabled) name = "Игрок";
        } else {
            Draw.rect(g, x + 6, y + 6, 24, 24, 5, 0xFF24242E);
            g.drawCenteredTextWithShadow(mc.textRenderer, mc.textRenderer.trimToWidth(name, 8), x + 18, y + 14,
                    Colors.alpha(Colors.theme(0), 1f));
        }
        g.drawText(mc.textRenderer, mc.textRenderer.trimToWidth(name, 90), x + 36, y + 7, 0xFFFFFFFF, false);
        String hp = String.format("%.0f hp", health);
        g.drawText(mc.textRenderer, hp, x + 124 - mc.textRenderer.getWidth(hp), y + 18, Colors.alpha(Colors.theme(0), 1f), false);
        Draw.rect(g, x + 36, y + 28, 88, 4, 2, 0xFF2A2A36);
        float filled = 88 * Math.max(0f, Math.min(1f, shownHealth / max));
        Draw.gradient(g, x + 36, y + 28, filled, 4, 2, Colors.alpha(Colors.theme(0), 1f), Colors.alpha(Colors.theme(0.4f), 1f));
    }

    private static void armor(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        if (preview) Draw.panel(g, x, y, 96, 28);
        for (EquipmentSlot slot : slots) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            g.drawItem(stack, x + 4, y + 10);
            if (stack.isDamageable()) {
                int percent = 100 - stack.getDamage() * 100 / stack.getMaxDamage();
                int color = 0xFF000000 | Colors.mix(0xFF4040, 0x50FF70, percent / 100f);
                g.drawText(mc.textRenderer, percent + "%", x + 2, y, color, true);
            }
            x += 24;
        }
    }

    private static void counters(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE};
        for (Item item : items) {
            int count = 0;
            for (int i = 0; i < mc.player.getInventory().size(); i++) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (stack.isOf(item)) count += stack.getCount();
            }
            if (count == 0 && !preview) continue;
            Draw.rect(g, x, y, 22, 20, 4, 0xB00E0E16);
            g.drawItem(new ItemStack(item), x + 3, y + 2);
            g.getMatrices().push();
            g.getMatrices().translate(0, 0, 200);
            g.drawText(mc.textRenderer, Integer.toString(count), x + 13, y + 12, 0xFFFFFFFF, true);
            g.getMatrices().pop();
            x += 25;
        }
    }

    private static void inventory(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        Draw.panel(g, x, y, 170, 62);
        for (int i = 0; i < 27; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i + 9);
            int sx = x + 4 + (i % 9) * 18, sy = y + 5 + (i / 9) * 18;
            g.fill(sx, sy, sx + 16, sy + 16, 0x30FFFFFF);
            if (stack.isEmpty()) continue;
            g.drawItem(stack, sx, sy);
            g.drawStackOverlay(mc.textRenderer, stack, sx, sy);
        }
    }

    private static void graph(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        Draw.panel(g, x, y, 128, 40);
        int max = 1;
        for (int v : FPS) max = Math.max(max, v);
        for (int i = 0; i < FPS.length; i++) {
            int v = FPS[(fpsIndex + i) % FPS.length];
            int bar = v * 25 / max;
            g.fill(x + 4 + i * 2, y + 37 - bar, x + 5 + i * 2, y + 37, Colors.alpha(Colors.theme(i * 0.01f), 1f));
        }
        g.drawText(mc.textRenderer, "FPS max " + max, x + 4, y + 3, 0xFFB8B8C8, true);
    }

    private static void combo(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        int combo = TargetTracker.combo();
        if (combo < 2 && !preview) return;
        line(g, mc, "КОМБО x" + Math.max(combo, preview ? 5 : 0), x, y);
    }

    private static void bigClock(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        String text = LocalTime.now().format(TIME);
        float scale = Config.BIGCLOCK.get(0);
        g.getMatrices().push();
        g.getMatrices().translate(x, y, 0);
        g.getMatrices().scale(scale, scale, 1);
        g.drawText(mc.textRenderer, text, 0, 0, Colors.alpha(Colors.theme(0), 1f), true);
        g.getMatrices().pop();
    }

    private static void customText(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        if (!Config.customText.isEmpty()) line(g, mc, Config.customText, x, y);
    }

    private static void worldInfo(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        if (mc.world == null) return;
        line(g, mc, "День " + mc.world.getTime() / 24000L, x, y);
        line(g, mc, "Свет " + mc.world.getLightLevel(mc.player.getBlockPos()), x, y + 15);
    }

    private static void keyList(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        List<Config.Module> bound = Config.MODULES.stream().filter(m -> m.key > 0).toList();
        if (bound.isEmpty() && !preview) return;
        header(g, mc, "Keybinds", x, y, 120, Math.max(1, bound.size()));
        int row = y + 17;
        for (Config.Module m : bound) {
            entry(g, mc, m.name, InputUtil.fromKeyCode(m.key, 0).getLocalizedText().getString(), x, row, 120);
            row += 13;
        }
        if (bound.isEmpty()) entry(g, mc, "Menu", "RShift", x, row, 120);
    }

    private static void food(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        line(g, mc, String.format("Еда %d | сыт. %.1f", mc.player.getHungerManager().getFoodLevel(),
                mc.player.getHungerManager().getSaturationLevel()), x, y);
    }

    private static void held(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        ItemStack stack = mc.player.getMainHandStack();
        if (stack.isEmpty()) {
            if (preview) line(g, mc, "Предмет в руке", x, y);
            return;
        }
        String text = stack.getName().getString() + (stack.isDamageable()
                ? "  " + (stack.getMaxDamage() - stack.getDamage()) : "  x" + stack.getCount());
        line(g, mc, text, x, y);
    }

    private static void hitCount(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        line(g, mc, "Удары: " + TargetTracker.hits(), x, y);
    }

    private static void cooldowns(DrawContext g, MinecraftClient mc, int x, int y, boolean preview) {
        List<ItemStack> cooling = new ArrayList<>();
        List<Item> seen = new ArrayList<>();
        for (int i = 0; i < mc.player.getInventory().size() && cooling.size() < 5; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isEmpty() || seen.contains(stack.getItem())) continue;
            seen.add(stack.getItem());
            if (mc.player.getItemCooldownManager().getCooldownProgress(stack, 0) > 0) cooling.add(stack);
        }
        if (cooling.isEmpty() && !preview) return;
        header(g, mc, "Cooldowns", x, y, 120, Math.max(1, cooling.size()));
        int row = y + 17;
        for (ItemStack stack : cooling) {
            int percent = (int) Math.ceil(mc.player.getItemCooldownManager().getCooldownProgress(stack, 0) * 100);
            entry(g, mc, stack.getName().getString(), percent + "%", x, row, 120);
            row += 13;
        }
        if (cooling.isEmpty()) entry(g, mc, "Pearl", "30%", x, row, 120);
    }

    private static void customCross(DrawContext g, int cx, int cy) {
        int size = Config.CROSS.idx(1), gap = Config.CROSS.idx(2);
        int color = Colors.alpha(Colors.theme(0), 1f);
        switch (Config.CROSS.idx(0)) {
            case 0 -> {
                g.fill(cx - gap - size, cy, cx - gap, cy + 1, color);
                g.fill(cx + gap + 1, cy, cx + gap + size + 1, cy + 1, color);
                g.fill(cx, cy - gap - size, cx + 1, cy - gap, color);
                g.fill(cx, cy + gap + 1, cx + 1, cy + gap + size + 1, color);
            }
            case 1 -> Draw.rect(g, cx - size / 3f, cy - size / 3f, size * 2 / 3f + 1, size * 2 / 3f + 1, size, color);
            case 2 -> {
                for (int i = gap; i < gap + size; i++) {
                    g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
                    g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
                    g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
                    g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
                }
            }
            default -> g.drawBorder(cx - size, cy - size, size * 2 + 1, size * 2 + 1, color);
        }
    }

    private static void moduleList(DrawContext g, TextRenderer font, int w) {
        List<String> names = Config.MODULES.stream()
                .filter(m -> m.enabled && m != Config.THEME && m != Config.LIST && m.category != Config.Category.HUD)
                .map(m -> m.name)
                .sorted(Comparator.comparingInt((String s) -> font.getWidth(s)).reversed())
                .toList();
        int y = 4, i = 0;
        for (String name : names) {
            int x = w - font.getWidth(name) - 8;
            int color = Colors.alpha(Colors.theme(i++ * 0.05f), 1f);
            g.fill(x - 3, y, w - 2, y + 11, 0xA0101018);
            g.fill(w - 2, y, w, y + 11, color);
            g.drawText(font, name, x, y + 2, color, true);
            y += 11;
        }
    }

    private static void tint(DrawContext g, int w, int h) {
        g.fill(0, 0, w, h, Colors.alpha(Colors.theme(0), Config.TINT.get(0)));
        int dark = Colors.alpha(0x000000, Config.TINT.get(1));
        g.fillGradient(0, 0, w, h / 3, dark, 0);
        g.fillGradient(0, h - h / 3, w, h, 0, dark);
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
