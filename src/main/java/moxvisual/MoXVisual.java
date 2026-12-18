package moxvisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MoXVisual implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    private static final Map<String, Module> BY_ID = new HashMap<>();

    public static final int[] PALETTE = {
            0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444, 0xFFEC4899, 0xFF7B9CFF
    };
    public static final String[] PALETTE_NAMES = {
            "Фиолетовый", "Синий", "Зелёный", "Янтарный", "Красный", "Розовый", "Небесный"
    };
    public static int accentIndex = 6;
    public static int themeIndex = 2;
    public static long lastTickNs = System.nanoTime();

    public static int accent() {
        return PALETTE[accentIndex];
    }

    public static boolean on(String id) {
        Module m = BY_ID.get(id);
        return m != null && m.enabled;
    }

    public static Module get(String id) {
        return BY_ID.get(id);
    }

    public static List<Module> category(String cat) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category.equals(cat)) out.add(m);
        return out;
    }

    private static Module add(Module m) {
        MODULES.add(m);
        BY_ID.put(m.id, m);
        return m;
    }

    @Override
    public void onInitializeClient() {
        // ---- HUD ----
        add(new Module("watermark", "Watermark", "Название и FPS", "HUD", true, true));
        add(new Module("coords", "HUDCoordinates", "Ваши координаты и сторона света", "HUD", true, true)
                .bool("facing", "Сторона света", true));
        add(new Module("ping", "Ping", "Задержка до сервера", "HUD", true, true));
        add(new Module("clock", "Clock", "Реальное время", "HUD", true, false)
                .bool("secs", "Показывать секунды", false));
        add(new Module("memory", "Memory", "Использование RAM", "HUD", true, false));
        add(new Module("hudarmor", "HUDArmor", "Прочность вашей брони", "HUD", true, false));
        add(new Module("hudeffects", "HUDEffects", "Активные эффекты и время", "HUD", true, true));
        add(new Module("hudtotems", "HUDTotems", "Количество тотемов", "HUD", true, false));
        add(new Module("hudcooldowns", "HUDCooldowns", "Перезарядки предметов", "HUD", true, false));
        add(new Module("hudinventory", "HUDInventory", "Инвентарь на экране", "HUD", true, false));
        add(new Module("hudkeybinds", "HUDKeyBinds", "Список активных биндов", "HUD", true, false));
        add(new Module("hudfriends", "HUDFriends", "Друзья и их статус онлайн", "HUD", true, false)
                .text("names", "Друзья через запятую", "", false));
        add(new Module("hudscoreboard", "HUDScoreboard", "Скорборд сервера на вашем месте", "HUD", true, false));
        add(new Module("hudrwevents", "HUDRWEvents", "Таймеры событий из скорборда", "HUD", true, false));
        add(new Module("island", "Dynamic Island", "Уведомления сверху", "HUD", true, true));

        // ---- Бой ----
        add(new Module("targethud", "TargetInfo", "HP, броня, предметы цели", "Визуалы", true, true)
                .bool("items", "Показывать предметы и броню", true));
        add(new Module("hudtarget", "HUDTarget", "Компактная панель цели", "Визуалы", true, false));
        add(new Module("targetesp", "TargetESP", "Квадрат вокруг цели", "Визуалы", false, true));
        add(new Module("combo", "Combo Counter", "Серия ударов подряд", "Визуалы", true, true));
        add(new Module("killfeed", "Kill Feed", "История убийств", "Визуалы", true, true));
        add(new Module("hitparticles", "HitParticles", "Частицы при ударе (вкладка Частицы)", "Визуалы", false, true));
        add(new Module("weapontrail", "Weapon Trails", "След от оружия в воздухе", "Визуалы", false, true));
        add(new Module("critfx", "Critical Effect", "Вспышка и надпись при крите", "Визуалы", false, true));
        add(new Module("damagenumbers", "Damage Numbers", "Числа урона и лечения", "Визуалы", true, true));
        add(new Module("lowhp", "Low HP Pulse", "Пульсация экрана при низком HP", "Визуалы", false, true));
        add(new Module("trajectory", "Trajectory", "Пунктир полёта стрел и бросков", "Визуалы", false, false));
        add(new Module("dyncross", "Dynamic Crosshair", "Расширяется при спринте", "Визуалы", false, false));

        // ---- Утилиты ----
        add(new Module("chattime", "ChatTime", "Время у каждого сообщения в чате", "Утилиты", false, false)
                .bool("secs", "Показывать секунды", false));
        add(new Module("gps", "GPSArrow", "Стрелка к заданным координатам", "Утилиты", true, false)
                .text("x", "Координата X", "0", true)
                .text("z", "Координата Z", "0", true)
                .bool("follow", "Метка (клавиша G) задаёт цель", true));
        add(new Module("autocommand", "AutoCommand", "Повторяет команду по таймеру", "Утилиты", false, false)
                .text("command", "Команда или сообщение", "", false)
                .integer("interval", "Интервал, секунд", 60, 5, 3600, 5));
        add(new Module("autosprint", "AutoSprint", "Бег просто на W, без Ctrl", "Утилиты", false, false)
                .bool("hunger", "Не бежать при голоде (6 и меньше)", true));
        add(new Module("marks", "Метки", "Метки в мире (клавиша G)", "Утилиты", false, true)
                .extra("mark", "Поставить метку").extra("clearmarks", "Очистить метки"));
        add(new Module("smoothbuttons", "SmoothButtons", "Плавные кнопки в меню мода", "Утилиты", false, true));

        // ---- Система ----
        add(new Module("fpsboost", "FPS Boost", "Меньше частиц, без облаков", "Система", false, false));
        add(new Module("memclean", "Очистка памяти", "Авто-очистка при 90% RAM", "Система", false, false));

        // ---- Визуалы (настраиваются во вкладке «Визуалы») ----
        add(new Module("customhands", "Свои руки", "Положение, размер и наклон рук", "Визуалы", false, false));
        add(new Module("customsky", "Своё небо", "Цвет и картинка неба", "Визуалы", false, false));

        Binds.init();
        Config.load();
        Combat.init();
        Utils.init();

        ClientTickEvents.END_CLIENT_TICK.register(MoXVisual::tick);
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> Hud.render(ctx));
        WorldRenderEvents.BEFORE_ENTITIES.register(Sky::render);
    }

    private static void tick(MinecraftClient mc) {
        lastTickNs = System.nanoTime();
        Binds.tick(mc);
        Combat.tick(mc);
        Perf.tick(mc);
        Utils.tick(mc);
    }
}
