package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final int SIDE = 92;
    private static final int ROW = 30;
    private static final String[] TABS = {"Модули", "Тема"};

    private static final int BG = 0xFF14141C;
    private static final int BG_SIDE = 0xFF0E0E14;
    private static final int ROW_BG = 0xFF1B1B26;
    private static final int ROW_HOVER = 0xFF242433;
    private static final int TEXT = 0xFFF2F2F7;
    private static final int MUTED = 0xFF8A8AA0;

    private int tab = 0;
    private float open = 0f;
    private long last = System.nanoTime();

    // Правый Shift в момент открытия ещё зажат — ждём, пока его отпустят и нажмут снова
    private boolean prevShift = true;
    private boolean prevLmb = false;
    private boolean inited = false;

    private int px, py, pw, ph, cx, cw;

    public MenuScreen() {
        super(Text.literal("MoX Visual"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void layout() {
        pw = Math.min(340, width - 16);
        ph = Math.min(212, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2 + (int) ((1f - open) * 14f);
        cx = px + SIDE + 12;
        cw = pw - SIDE - 24;
    }

    private int tabY(int i) {
        return py + 56 + i * 26;
    }

    private int rowY(int i) {
        return py + 46 + i * (ROW + 4);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void click(int mx, int my) {
        for (int i = 0; i < TABS.length; i++) {
            if (in(mx, my, px + 8, tabY(i), SIDE - 16, 22)) {
                tab = i;
                return;
            }
        }
        if (tab == 0) {
            for (int i = 0; i < MoXVisual.MODULES.size(); i++) {
                if (in(mx, my, cx, rowY(i), cw, ROW)) {
                    Module m = MoXVisual.MODULES.get(i);
                    m.enabled = !m.enabled;
                    Config.save();
                    return;
                }
            }
        } else {
            for (int i = 0; i < MoXVisual.PALETTE.length; i++) {
                int sx = cx + (i % 6) * 34;
                int sy = py + 62 + (i / 6) * 34;
                if (in(mx, my, sx, sy, 28, 28)) {
                    MoXVisual.accentIndex = i;
                    Config.save();
                    return;
                }
            }
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        long win = mc.getWindow().getHandle();

        // Закрытие по правому Shift
        boolean sh = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (sh && !prevShift) {
            MoXVisual.rshiftDown = true;
            mc.setScreen(null);
            return;
        }
        prevShift = sh;

        // Клик ЛКМ (по фронту нажатия)
        boolean lmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!inited) {
            prevLmb = lmb;
            inited = true;
        } else {
            if (lmb && !prevLmb) click(mx, my);
            prevLmb = lmb;
        }

        float k = Math.min(1f, dt * 14f);
        open += (1f - open) * k;
        for (Module m : MoXVisual.MODULES) m.anim += ((m.enabled ? 1f : 0f) - m.anim) * k;

        layout();
        int accent = MoXVisual.accent();
        float o = open;

        // затемнение фона
        c.fill(0, 0, width, height, Ui.alpha(0xFF000000, 0.45f * o));
        if (o < 0.08f) return;

        // панель + свечение
        Ui.rrect(c, px - 1, py - 1, pw + 2, ph + 2, 7, Ui.alpha(accent, 0.30f * o));
        Ui.rrect(c, px, py, pw, ph, 6, Ui.alpha(BG, o));
        Ui.rrect(c, px, py, SIDE, ph, 6, Ui.alpha(BG_SIDE, o));
        c.fill(px + SIDE - 6, py, px + SIDE, py + ph, Ui.alpha(BG_SIDE, o));

        // логотип
        c.drawText(mc.textRenderer, Text.literal("MoX").formatted(Formatting.BOLD), px + 14, py + 14, Ui.alpha(accent, o), false);
        c.drawText(mc.textRenderer, "Visual", px + 14, py + 26, Ui.alpha(MUTED, o), false);

        // вкладки
        for (int i = 0; i < TABS.length; i++) {
            int ty = tabY(i);
            boolean sel = i == tab;
            boolean hov = in(mx, my, px + 8, ty, SIDE - 16, 22);
            if (sel) {
                Ui.rrect(c, px + 8, ty, SIDE - 16, 22, 5, Ui.alpha(accent, 0.22f * o));
                c.fill(px + 8, ty + 5, px + 10, ty + 17, Ui.alpha(accent, o));
            } else if (hov) {
                Ui.rrect(c, px + 8, ty, SIDE - 16, 22, 5, Ui.alpha(0xFFFFFFFF, 0.06f * o));
            }
            c.drawText(mc.textRenderer, TABS[i], px + 18, ty + 7, Ui.alpha(sel ? TEXT : MUTED, o), false);
        }

        // заголовок вкладки
        c.drawText(mc.textRenderer, Text.literal(TABS[tab]).formatted(Formatting.BOLD), cx, py + 14, Ui.alpha(TEXT, o), false);
        String sub = tab == 0 ? "Нажмите на строку, чтобы включить или выключить" : "Выберите цвет оформления";
        c.drawText(mc.textRenderer, sub, cx, py + 28, Ui.alpha(MUTED, o), false);

        if (tab == 0) {
            renderModules(c, mc, mx, my, o, accent);
        } else {
            renderTheme(c, mc, mx, my, o, accent);
        }

        c.drawText(mc.textRenderer, "RShift — закрыть", cx, py + ph - 16, Ui.alpha(MUTED, 0.8f * o), false);
    }

    private void renderModules(DrawContext c, MinecraftClient mc, int mx, int my, float o, int accent) {
        for (int i = 0; i < MoXVisual.MODULES.size(); i++) {
            Module m = MoXVisual.MODULES.get(i);
            int ry = rowY(i);
            boolean hov = in(mx, my, cx, ry, cw, ROW);
            Ui.rrect(c, cx, ry, cw, ROW, 5, Ui.alpha(hov ? ROW_HOVER : ROW_BG, o));
            c.drawText(mc.textRenderer, m.name, cx + 10, ry + 6, Ui.alpha(TEXT, o), false);
            c.drawText(mc.textRenderer, m.desc, cx + 10, ry + 17, Ui.alpha(MUTED, o), false);

            // переключатель
            int tw = 30, th = 14;
            int tx = cx + cw - tw - 10;
            int ty = ry + ROW / 2 - th / 2;
            int track = Ui.lerp(0xFF2E2E3C, accent, m.anim);
            Ui.rrect(c, tx, ty, tw, th, 7, Ui.alpha(track, o));
            int kx = tx + 2 + Math.round(m.anim * (tw - 14));
            Ui.rrect(c, kx, ty + 2, 10, 10, 5, Ui.alpha(0xFFFFFFFF, o));
        }
    }

    private void renderTheme(DrawContext c, MinecraftClient mc, int mx, int my, float o, int accent) {
        for (int i = 0; i < MoXVisual.PALETTE.length; i++) {
            int sx = cx + (i % 6) * 34;
            int sy = py + 62 + (i / 6) * 34;
            boolean sel = i == MoXVisual.accentIndex;
            boolean hov = in(mx, my, sx, sy, 28, 28);
            if (sel) Ui.rrect(c, sx - 2, sy - 2, 32, 32, 7, Ui.alpha(0xFFFFFFFF, o));
            Ui.rrect(c, sx, sy, 28, 28, 6, Ui.alpha(MoXVisual.PALETTE[i], hov || sel ? o : 0.85f * o));
        }
        c.drawText(mc.textRenderer, "Цвет: " + MoXVisual.PALETTE_NAMES[MoXVisual.accentIndex], cx, py + 112, Ui.alpha(TEXT, o), false);

        // предпросмотр плашки HUD
        int y = py + 132;
        String title = "MoX Visual";
        String val = "  |  240 FPS";
        int w = mc.textRenderer.getWidth(title) + mc.textRenderer.getWidth(val) + 14;
        Ui.rrect(c, cx, y, w, 15, 3, Ui.alpha(0xB0101018, o));
        c.fill(cx + 1, y + 3, cx + 3, y + 12, Ui.alpha(accent, o));
        c.drawText(mc.textRenderer, title, cx + 7, y + 4, Ui.alpha(accent, o), true);
        c.drawText(mc.textRenderer, val, cx + 7 + mc.textRenderer.getWidth(title), y + 4, Ui.alpha(TEXT, o), true);
    }
}
