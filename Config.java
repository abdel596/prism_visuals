package com.abdel.prism.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("prismvisuals.json");
    public static final List<Module> MODULES = new ArrayList<>();

    public enum Category {
        TARGET("Таргет"), SKY("Небо"), WORLD("Мир"), PLAYER("Игрок"), VIEW("Камера"), HUD("HUD"), COSMETIC("Косметика"), UTIL("Утилиты"), SOUND("Звуки"), FUN("Fun"), BOOST("Буст");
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
        public int key;
        /** 0..1, для анимации тумблера. */
        public float anim;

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
            .mode("Палитра", 11, "Аврора", "Закат", "Сакура", "Токсик", "Лёд", "Радуга", "Океан", "Кровь", "Золото", "Галактика", "Своя", "Фиолет")
            .slider("Скорость", 1f, 0f, 3f, 0.1f)
            .slider("Свой тон 1", 0.55f, 0f, 1f, 0.01f)
            .slider("Свой тон 2", 0.85f, 0f, 1f, 0.01f);

    public static final Module ESP = add("esp", "Target ESP", Category.TARGET, true)
            .mode("Фигура", 0, "Кристаллы", "Кубы", "Призраки", "Кольцо", "Маркер", "Атом", "Спираль", "Звёзды", "Корона", "Пирамиды", "Сфера", "Молнии", "Цепи", "Бабочки", "Бокс", "Мечи")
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
            .mode("Тип", 0, "Светлячки", "Снег", "Сакура", "Угольки", "Звёзды", "Пузыри", "Матрица", "Листья", "Сердца")
            .slider("Плотность", 150, 20, 600, 10)
            .slider("Радиус", 16, 6, 32, 1)
            .slider("Размер", 1f, 0.3f, 3f, 0.1f);
    public static final Module TINT = add("tint", "Цветокор экрана", Category.WORLD, false)
            .slider("Оттенок", 0.12f, 0f, 0.5f, 0.01f)
            .slider("Виньетка", 0.4f, 0f, 1f, 0.05f);
    public static final Module BLOCK = add("block", "Подсветка блока", Category.WORLD, true)
            .slider("Толщина", 1f, 0.3f, 4f, 0.1f)
            .slider("Заливка", 0.15f, 0f, 0.6f, 0.05f);

    public static final Module HAT = add("hat", "Китайская шляпа", Category.COSMETIC, false)
            .slider("Радиус", 0.6f, 0.3f, 1.2f, 0.05f);
    public static final Module TRAIL = add("trail", "След за игроком", Category.PLAYER, true)
            .slider("Длина", 30, 5, 100, 1);
    public static final Module JUMP = add("jump", "Круги от прыжка", Category.PLAYER, true)
            .slider("Радиус", 1.5f, 0.5f, 4f, 0.1f);
    public static final Module HALO = add("halo", "Нимб", Category.COSMETIC, false);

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

    public static final Module KILL = add("kill", "Эффект килла", Category.TARGET, true)
            .mode("Тип", 0, "Луч", "Взрыв", "Душа", "Молния", "Фейерверк", "Чёрная дыра", "Сердца");
    public static final Module HITSOUND = add("hitsound", "Хит-саунд", Category.SOUND, false)
            .mode("Звук", 0, "Орб", "Аметист", "Дзынь")
            .slider("Громкость", 0.6f, 0.1f, 1f, 0.05f)
            .slider("Тон", 1.2f, 0.5f, 2f, 0.05f);

    public static final Module NEBULA = add("nebula", "Небула", Category.SKY, true)
            .mode("Цвет", 0, "Тема", "Пурпур", "Изумруд", "Пламя", "Бездна")
            .slider("Яркость", 0.6f, 0.1f, 1.5f, 0.05f)
            .slider("Облаков", 7, 2, 14, 1)
            .slider("Вращение", 0.5f, 0f, 3f, 0.1f);
    public static final Module DARKSKY = add("darksky", "Тёмное небо", Category.SKY, true)
            .slider("Плотность", 0.75f, 0.1f, 1f, 0.05f);
    public static final Module STARFIELD = add("starfield", "Звёздное поле", Category.SKY, true)
            .slider("Звёзд", 600, 100, 1500, 50)
            .slider("Размер", 1f, 0.3f, 3f, 0.1f);
    public static final Module AURORA = add("aurora", "Северное сияние", Category.SKY, false)
            .slider("Яркость", 0.5f, 0.1f, 1f, 0.05f)
            .slider("Лент", 3, 1, 5, 1);
    public static final Module METEORS = add("meteors", "Метеоры", Category.SKY, true)
            .slider("Частота", 3, 1, 10, 1);
    public static final Module GALAXY = add("galaxy", "Галактика", Category.SKY, false)
            .slider("Размер", 1f, 0.4f, 2f, 0.1f);
    public static final Module PLANET = add("planet", "Планета", Category.SKY, false)
            .slider("Размер", 1f, 0.4f, 2.5f, 0.1f);

    public static final Module PROJECTILES = add("projectiles", "Следы снарядов", Category.WORLD, true)
            .slider("Длина", 20, 5, 60, 1);

    public static final Module WINGS = add("wings", "Крылья", Category.COSMETIC, false)
            .slider("Размер", 1f, 0.5f, 2f, 0.1f)
            .slider("Взмах", 1f, 0f, 3f, 0.1f);
    public static final Module SATELLITES = add("satellites", "Спутники", Category.PLAYER, false)
            .slider("Количество", 4, 1, 10, 1);
    public static final Module AURA = add("aura", "Аура", Category.PLAYER, false);
    public static final Module STEPS = add("steps", "Следы шагов", Category.PLAYER, false);
    public static final Module LANDING = add("landing", "Волна приземления", Category.PLAYER, true);

    public static final Module ZOOM = add("zoom", "Зум (клавиша C)", Category.VIEW, true)
            .slider("Кратность", 4, 1.5f, 10, 0.5f);
    public static final Module HAND = add("hand", "Положение руки", Category.VIEW, false)
            .slider("X", 0, -1f, 1f, 0.05f)
            .slider("Y", 0, -1f, 1f, 0.05f)
            .slider("Z", 0, -1f, 1f, 0.05f)
            .slider("Масштаб", 1f, 0.3f, 1.5f, 0.05f)
            .slider("Вращение", 0, 0, 5, 0.1f);
    public static final Module NOHURT = add("nohurt", "Без тряски от урона", Category.VIEW, false);

    public static final Module SPEED = add("speed", "Скорость", Category.HUD, true);
    public static final Module COMPASS = add("compass", "Компас", Category.HUD, true);
    public static final Module INVENTORY = add("inventory", "Инвентарь", Category.HUD, false);
    public static final Module COUNTERS = add("counters", "Тотемы и гэпплы", Category.HUD, true);
    public static final Module SESSION = add("session", "Сессия и киллы", Category.HUD, false);
    public static final Module GRAPH = add("graph", "График FPS", Category.HUD, false);
    public static final Module COMBO = add("combo", "Комбо", Category.HUD, true);
    public static final Module NOTIFY = add("notify", "Уведомления", Category.HUD, true);

    public static final Module ADAPTIVE = add("adaptive", "Авто-качество эффектов", Category.BOOST, true)
            .slider("Порог FPS", 50, 20, 144, 2);

    public static final Module HITBOX = add("hitbox", "Кастом хитбоксы", Category.TARGET, false)
            .mode("Кому", 0, "Только цель", "Все рядом")
            .slider("Толщина", 1f, 0.3f, 4f, 0.1f)
            .slider("Заливка", 0.1f, 0f, 0.5f, 0.05f)
            .slider("Дальность", 24, 6, 48, 2);

    public static final Module SKYTYPE = add("skytype", "Вид неба", Category.SKY, false)
            .mode("Вид", 0, "Закат", "Полярная ночь", "Киберпанк", "Алый космос", "Розовый", "Океан", "Тема")
            .slider("Плотность", 0.9f, 0.1f, 1f, 0.05f);
    public static final Module FOG = add("fog", "Туман", Category.SKY, false)
            .mode("Цвет", 0, "Тема", "Белый", "Чёрный", "Розовый", "Синий", "Кровавый")
            .slider("Начало", 8, 0, 128, 2)
            .slider("Конец", 80, 8, 384, 8)
            .slider("Плотность", 1f, 0.1f, 1f, 0.05f);

    public static final Module SWING = add("swing", "Анимация удара", Category.VIEW, false)
            .mode("Стиль", 0, "Рубящий", "Тычок", "Вращение", "Старый стиль", "Сверху вниз", "Пульс", "Спокойный")
            .slider("Сила", 1f, 0.2f, 2f, 0.1f);
    public static final Module OPENANIM = add("openanim", "Анимация инвентаря", Category.VIEW, true)
            .mode("Стиль", 0, "Увеличение", "Снизу", "Сверху", "Сбоку")
            .slider("Длительность, мс", 220, 80, 600, 20);

    public static final Module MENU = add("menu", "Меню мода", Category.HUD, true)
            .mode("Открытие", 0, "Снизу", "Сверху", "Слева", "Справа");
    public static final Module TITLE = add("title", "Своё главное меню", Category.HUD, true);
    public static final Module BIGCLOCK = add("bigclock", "Большие часы", Category.HUD, false)
            .slider("Размер", 2f, 1f, 4f, 0.25f);
    public static final Module CUSTOMTEXT = add("customtext", "Свой текст", Category.HUD, false);
    public static final Module WORLDINFO = add("worldinfo", "День и свет", Category.HUD, false);

    public static final Module MODEL = add("model", "Модель игрока", Category.COSMETIC, false)
            .mode("Модель", 0, "Мини", "Гигант", "Широкий", "Тонкий", "Плоский", "Вверх ногами", "Юла", "Желе")
            .slider("Сила", 1f, 0.3f, 2f, 0.05f);
    public static final Module HORNS = add("horns", "Рога", Category.COSMETIC, false)
            .slider("Размер", 1f, 0.5f, 2f, 0.1f);
    public static final Module EARS = add("ears", "Ушки", Category.COSMETIC, false);
    public static final Module GLASSES = add("glasses", "Очки", Category.COSMETIC, false);
    public static final Module CAPE = add("cape", "Плащ", Category.COSMETIC, false)
            .slider("Длина", 1f, 0.5f, 1.5f, 0.05f);
    public static final Module TAIL = add("tail", "Хвост", Category.COSMETIC, false);
    public static final Module PET = add("pet", "Питомец", Category.COSMETIC, false)
            .mode("Вид", 0, "Кристалл", "Куб", "Звезда", "Призрак");
    public static final Module WEAPONTRAIL = add("weapontrail", "След оружия", Category.COSMETIC, false)
            .slider("Размер", 1f, 0.5f, 2f, 0.1f);
    public static final Module WEAPONSIZE = add("weaponsize", "Размер и свечение оружия", Category.COSMETIC, false)
            .slider("Размер", 1.3f, 0.5f, 2.5f, 0.05f)
            .slider("Искры", 1, 0, 1, 1);

    public static final Module DVD = add("dvd", "Прыгающий логотип", Category.FUN, false)
            .slider("Скорость", 1f, 0.3f, 4f, 0.1f);
    public static final Module CONFETTI = add("confetti", "Конфетти на экране", Category.FUN, false)
            .mode("Когда", 0, "На килл", "Всегда");
    public static final Module SCREENSNOW = add("screensnow", "Снег на экране", Category.FUN, false);
    public static final Module SCREENMATRIX = add("screenmatrix", "Матрица на экране", Category.FUN, false);
    public static final Module DISCO = add("disco", "Дискотека (мигает)", Category.FUN, false)
            .slider("Яркость", 0.08f, 0.02f, 0.2f, 0.01f);
    public static final Module CAMERA = add("camera", "Крен камеры", Category.FUN, false)
            .mode("Режим", 0, "Наклон", "Качка", "Вверх ногами")
            .slider("Угол", 12, 2, 45, 1);
    public static final Module DRUNK = add("drunk", "Пьяный FOV", Category.FUN, false)
            .slider("Сила", 0.1f, 0.02f, 0.3f, 0.01f);
    public static final Module MOBS = add("mobs", "Смешные мобы", Category.FUN, false)
            .mode("Режим", 0, "Вверх ногами", "Юла", "Желе", "Блинчики");
    public static final Module KILLTEXT = add("killtext", "Надпись при килле", Category.FUN, false);

    public static final Module HITCOLOR = add("hitcolor", "Цвет при попадании", Category.TARGET, false)
            .mode("Цвет", 0, "Тема", "Красный", "Белый", "Жёлтый")
            .slider("Яркость", 0.4f, 0.1f, 1f, 0.05f);
    public static final Module HITBUBBLE = add("hitbubble", "Пузырь удара", Category.TARGET, false)
            .slider("Размер", 1f, 0.4f, 2.5f, 0.1f);
    public static final Module HITCOUNT = add("hitcount", "Счётчик ударов", Category.HUD, false);
    public static final Module COOLDOWNS = add("cooldowns", "Перезарядки", Category.HUD, true);
    public static final Module LOWHP = add("lowhp", "Мало здоровья", Category.HUD, true)
            .slider("Порог HP", 7, 2, 16, 1);
    public static final Module CROSS = add("cross", "Кастом прицел", Category.VIEW, false)
            .mode("Форма", 0, "Крест", "Точка", "Икс", "Квадрат")
            .slider("Размер", 5, 2, 14, 1)
            .slider("Зазор", 2, 0, 8, 1);
    public static final Module ASPECT = add("aspect", "Соотношение сторон", Category.VIEW, false)
            .slider("Растяжение", 1.2f, 0.6f, 1.8f, 0.05f);
    public static final Module FULLBRIGHT = add("fullbright", "Fullbright", Category.VIEW, false);
    public static final Module NAMETAG = add("nametag", "Свой ник над головой", Category.COSMETIC, false);
    public static final Module PHRASE = add("phrase", "Фраза и эмоции", Category.COSMETIC, false)
            .mode("Фраза", 0, "Свой текст", "gg", "^_^", ">:)", "<3", "zzz", "o7");
    public static final Module GRAFFITI = add("graffiti", "Граффити (клавиша G)", Category.COSMETIC, true)
            .mode("Рисунок", 0, "Звезда", "Сердце", "Круг")
            .slider("Размер", 0.4f, 0.2f, 1.5f, 0.05f);
    public static final Module SPRINT = add("sprint", "Авто-спринт", Category.UTIL, false);
    public static final Module RESPAWN = add("respawn", "Авто-возрождение", Category.UTIL, false);
    public static final Module LOCKSLOT = add("lockslot", "Замок слота (не выкинуть)", Category.UTIL, false)
            .slider("Слот", 1, 1, 9, 1);
    public static final Module TOTEMS = add("totemtracker", "Трекер тотемов", Category.UTIL, true);
    public static final Module PICKUP = add("pickup", "Лог подбора предметов", Category.UTIL, true);
    public static final Module TNT = add("tnt", "Таймер TNT", Category.UTIL, true);
    public static final Module STREAMER = add("streamer", "Режим стримера", Category.UTIL, false);

    public static final Module ITEMGLOW = add("itemglow", "Подсветка дропа", Category.WORLD, true)
            .slider("Яркость", 0.6f, 0.1f, 1f, 0.05f);
    public static final Module DEATHPOINT = add("deathpoint", "Точка смерти", Category.UTIL, true);
    public static final Module WAYPOINT = add("waypoint", "Метки (клавиша B)", Category.UTIL, true);
    public static final Module DURABILITY = add("durability", "Мало прочности", Category.UTIL, true)
            .slider("Порог, %", 10, 3, 40, 1);
    public static final Module FULLINV = add("fullinv", "Инвентарь полон", Category.UTIL, false);
    public static final Module REST = add("rest", "Напоминание о перерыве", Category.UTIL, false)
            .slider("Минут", 60, 15, 180, 5);
    public static final Module KEYLIST = add("keylist", "Список биндов", Category.HUD, false);
    public static final Module FOOD = add("food", "Голод и насыщение", Category.HUD, false);
    public static final Module HELD = add("held", "Предмет в руке", Category.HUD, false);
    public static final Module KILLSOUND = add("killsound", "Звук килла", Category.SOUND, false)
            .mode("Звук", 0, "Левел-ап", "Фейерверк", "Маяк")
            .slider("Громкость", 0.7f, 0.1f, 1f, 0.05f);
    public static final Module LOWSOUND = add("lowsound", "Сигнал мало HP", Category.SOUND, false)
            .slider("Порог HP", 6, 2, 14, 1);
    public static final Module TOTEMSOUND = add("totemsound", "Звук чужого тотема", Category.SOUND, false);
    public static final Module JUMPSOUND = add("jumpsound", "Звук прыжка", Category.SOUND, false);
    public static final Module CLICKSOUND = add("clicksound", "Клики в меню", Category.SOUND, true);

    public static final Module CROWN = add("crown", "Корона", Category.COSMETIC, false);
    public static final Module HEADPHONES = add("headphones", "Наушники", Category.COSMETIC, false);
    public static final Module SCARF = add("scarf", "Шарф", Category.COSMETIC, false);
    public static final Module BACKPACK = add("backpack", "Рюкзак", Category.COSMETIC, false);

    /** Текст виджета «Свой текст», редактируется в редакторе HUD. */
    public static String customText = "abdel596";

    /** Позиции HUD-элементов в долях экрана. */
    public static final Map<String, float[]> POSITIONS = new HashMap<>();

    /** Оригинальные настройки игры, пока включён буст. */
    public static JsonObject boostBackup;

    public static void load() { read(FILE); }

    public static void save() { write(FILE); }

    public static boolean loadSlot(int slot) { return read(slotFile(slot)); }

    public static void saveSlot(int slot) { write(slotFile(slot)); }

    private static Path slotFile(int slot) {
        return FabricLoader.getInstance().getConfigDir().resolve("prismvisuals-slot" + slot + ".json");
    }

    private static boolean read(Path file) {
        if (!Files.exists(file)) return false;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            for (Module m : MODULES) {
                if (!root.has(m.id)) continue;
                JsonObject o = root.getAsJsonObject(m.id);
                if (o.has("on")) m.enabled = o.get("on").getAsBoolean();
                if (o.has("key")) m.key = o.get("key").getAsInt();
                for (Setting s : m.settings) if (o.has(s.name)) s.set(o.get(s.name).getAsFloat());
            }
            if (root.has("positions")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("positions").entrySet()) {
                    JsonArray a = e.getValue().getAsJsonArray();
                    POSITIONS.put(e.getKey(), new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat()});
                }
            }
            if (root.has("customText")) customText = root.get("customText").getAsString();
            // резервную копию настроек игры берём только из основного файла
            if (file.equals(FILE) && root.has("boostBackup")) boostBackup = root.getAsJsonObject("boostBackup");
            return true;
        } catch (Exception e) {
            System.err.println("[Prism] config load failed: " + e);
            return false;
        }
    }

    private static void write(Path file) {
        JsonObject root = new JsonObject();
        for (Module m : MODULES) {
            JsonObject o = new JsonObject();
            o.addProperty("on", m.enabled);
            o.addProperty("key", m.key);
            for (Setting s : m.settings) o.addProperty(s.name, s.value);
            root.add(m.id, o);
        }
        JsonObject positions = new JsonObject();
        POSITIONS.forEach((id, p) -> {
            JsonArray a = new JsonArray();
            a.add(p[0]);
            a.add(p[1]);
            positions.add(id, a);
        });
        root.add("positions", positions);
        root.addProperty("customText", customText);
        if (file.equals(FILE) && boostBackup != null) root.add("boostBackup", boostBackup);
        try {
            Files.writeString(file, root.toString());
        } catch (Exception e) {
            System.err.println("[Prism] config save failed: " + e);
        }
    }
}
