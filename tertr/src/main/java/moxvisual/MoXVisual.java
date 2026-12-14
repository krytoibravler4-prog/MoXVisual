package moxvisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MoXVisual implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();

    public static final int[] PALETTE = {
            0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444, 0xFFEC4899
    };
    public static final String[] PALETTE_NAMES = {
            "Фиолетовый", "Синий", "Зелёный", "Янтарный", "Красный", "Розовый"
    };
    public static int accentIndex = 0;

    /** true, пока правый Shift удерживается (чтобы меню не открывалось повторно сразу после закрытия). */
    static boolean rshiftDown = false;

    public static int accent() {
        return PALETTE[accentIndex];
    }

    @Override
    public void onInitializeClient() {
        MODULES.add(new Module("watermark", "Ватермарк", "Название мода и FPS в углу экрана", true));
        MODULES.add(new Module("coords", "Координаты", "Текущие XYZ", true));
        MODULES.add(new Module("ping", "Пинг", "Задержка до сервера", true));
        MODULES.add(new Module("clock", "Время", "Реальное время на часах", false));
        Config.load();

        ClientTickEvents.END_CLIENT_TICK.register(MoXVisual::tick);
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> Hud.render(ctx));
    }

    private static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !rshiftDown && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new MenuScreen());
        }
        rshiftDown = down;
    }
}
