package com.abdel.prism.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("prismvisuals.json");
    public static final List<Module> MODULES = new ArrayList<>();

    public enum Category {
        TARGET("Таргет"), WORLD("Мир"), PLAYER("Игрок"), HUD("HUD"), BOOST("Буст");
        public final String title;
        Category(String title) { this.title = title; }
    }

    /** Числовая настройка. Если заданы names, это список режимов. */
    public static final class Setting {
        public final String name;
        public final float min, max, step;
        public final String[] names;
        public float value;

        private Setting(String name, float value, float min, float max, float step, String[] names) {
            this.name = name; this.value = value; this.min = min; this.max = max; this.step = step; this.names = names;
        }
        public void set(float v) {
            float snapped = Math.round((v - min) / step) * step + min;
            value = Math.max(min, Math.min(max, snapped));
        }
        public int index() { return Math.round(value); }
        public void cycle(int dir) {
            int n = names.length;
            value = (index() + dir + n) % n;
        }
        public String display() {
            if (names != null) return names[index()];
            return step >= 1 ? Integer.toString(Math.round(value)) : String.format("%.2f", value);
        }
    }

    public static final class Module {
        public final String id, name;
        public final Category category;
        public final List<Setting> settings = new ArrayList<>();
        public boolean enabled;
        public boolean expanded;

        private Module(String id, String name, Category category, boolean enabled) {
            this.id = id; this.name = name; this.category = category; this.enabled = enabled;
            MODULES.add(this);
        }
        Module slider(String n, float def, float min, float max, float step) {
            settings.add(new Setting(n, def, min, max, step, null));
            return this;
        }
        Module mode(String n, int def, String... names) {
            settings.add(new Setting(n, def, 0, names.length - 1, 1, names));
            return this;
        }
        public float get(int i) { return settings.get(i).value; }
        public int idx(int i) { return settings.get(i).index(); }
    }

    private static Module add(String id, String name, Category c, boolean on) { return new Module(id, name, c, on); }

    public static final Module THEME = add("theme", "Тема цветов", Category.HUD, true)
            .mode("Палитра", 0, "Аврора", "Закат", "Сакура", "Токсик", "Лёд", "Радуга")
            .slider("Скорость", 1f, 0f, 3f, 0.1f);

    public static final Module ESP = add("esp", "Target ESP", Category.TARGET, true)
            .mode("Фигура", 0, "Кристаллы", "Кубы", "Призраки", "Кольцо", "Маркер", "Атом", "Спираль", "Звёзды", "Корона", "Пирамиды")
            .slider("Размер", 1f, 0.5f, 2f, 0.05f)
            .slider("Скорость", 1f, 0.1f, 3f, 0.1f)
            .slider("Количество", 6, 2, 16, 1)
            .slider("Свечение", 1f, 0f, 2f, 0.1f)
            .slider("Держать цель, сек", 4, 1, 15, 1);
    public static final Module HIT = add("hit", "Частицы удара", Category.TARGET, true)
            .slider("Количество", 18, 4, 60, 1)
            .slider("Размер", 1f, 0.3f, 3f, 0.1f);
    public static final Module TARGET_HUD = add("targethud", "Target HUD", Category.TARGET, true);

    public static final Module TIME = add("time", "Своё время", Category.WORLD, false)
            .mode("Время", 3, "Утро", "День", "Закат", "Ночь", "Полночь", "Рассвет", "Цикл")
            .slider("Скорость цикла", 1f, 0.1f, 10f, 0.1f);
    public static final Module WEATHER = add("weather", "Своя погода", Category.WORLD, false)
            .mode("Погода", 0, "Ясно", "Дождь", "Гроза");
    public static final Module AMBIENCE = add("ambience", "Амбиенс", Category.WORLD, true)
            .mode("Тип", 0, "Светлячки", "Снег", "Сакура", "Угольки", "Звёзды")
            .slider("Плотность", 150, 20, 600, 10)
            .slider("Радиус", 16, 6, 32, 1)
            .slider("Размер", 1f, 0.3f, 3f, 0.1f);
    public static final Module TINT = add("tint", "Цветокор экрана", Category.WORLD, false)
            .slider("Оттенок", 0.12f, 0f, 0.5f, 0.01f)
            .slider("Виньетка", 0.4f, 0f, 1f, 0.05f);
    public static final Module BLOCK = add("block", "Подсветка блока", Category.WORLD, true)
            .slider("Толщина", 1f, 0.3f, 4f, 0.1f)
            .slider("Заливка", 0.15f, 0f, 0.6f, 0.05f);

    public static final Module HAT = add("hat", "Китайская шляпа", Category.PLAYER, false)
            .slider("Радиус", 0.6f, 0.3f, 1.2f, 0.05f);
    public static final Module TRAIL = add("trail", "След за игроком", Category.PLAYER, true)
            .slider("Длина", 30, 5, 100, 1);
    public static final Module JUMP = add("jump", "Круги от прыжка", Category.PLAYER, true)
            .slider("Радиус", 1.5f, 0.5f, 4f, 0.1f);
    public static final Module HALO = add("halo", "Нимб", Category.PLAYER, false);

    public static final Module WATERMARK = add("watermark", "Ватермарка", Category.HUD, true);
    public static final Module INFO = add("info", "FPS / TPS / пинг", Category.HUD, true);
    public static final Module CLOCK = add("clock", "Часы и координаты", Category.HUD, true);
    public static final Module KEYS = add("keys", "Кейстроуки и CPS", Category.HUD, true);
    public static final Module ARMOR = add("armor", "Броня", Category.HUD, true);
    public static final Module EFFECTS = add("effects", "Эффекты", Category.HUD, true);
    public static final Module LIST = add("list", "Список модулей", Category.HUD, true);
    public static final Module CROSSHAIR = add("crosshair", "Кольцо прицела", Category.HUD, false)
            .slider("Радиус", 7, 4, 20, 1);

    public static final Module TPS_SYNC = add("tpssync", "TPS Sync анимаций", Category.BOOST, true);
    public static final Module BOOST = add("boost", "FPS Booster", Category.BOOST, false)
            .slider("Прорисовка чанков", 8, 2, 16, 1)
            .slider("Частицы игры, %", 40, 0, 100, 5)
            .slider("Дальность мелких объектов", 24, 8, 96, 4);

    /** Оригинальные настройки игры, пока включён буст. */
    public static JsonObject boostBackup;

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (Module m : MODULES) {
                if (!root.has(m.id)) continue;
                JsonObject o = root.getAsJsonObject(m.id);
                if (o.has("on")) m.enabled = o.get("on").getAsBoolean();
                for (Setting s : m.settings) if (o.has(s.name)) s.set(o.get(s.name).getAsFloat());
            }
            if (root.has("boostBackup")) boostBackup = root.getAsJsonObject("boostBackup");
        } catch (Exception e) {
            System.err.println("[Prism] config load failed: " + e);
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (Module m : MODULES) {
            JsonObject o = new JsonObject();
            o.addProperty("on", m.enabled);
            for (Setting s : m.settings) o.addProperty(s.name, s.value);
            root.add(m.id, o);
        }
        if (boostBackup != null) root.add("boostBackup", boostBackup);
        try {
            Files.writeString(FILE, root.toString());
        } catch (Exception e) {
            System.err.println("[Prism] config save failed: " + e);
        }
    }
}
