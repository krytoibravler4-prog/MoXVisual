package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Locale;

/** Вкладка «Визуалы» меню: свои руки и своё небо. */
final class VisualsPage {
    private VisualsPage() {}

    private static int page = 0;
    private static final String[] PAGES = {"Руки", "Небо", "Декор"};
    private static final String[] SKY_ROWS = {"Режим", "Верх", "Горизонт", "Картинка", "Яркость", "Вращение"};

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static Module mod() {
        return page == 2 ? null : MoXVisual.get(page == 0 ? "customhands" : "customsky");
    }

    private static int colW(int cw) {
        return (cw - 8) / 2;
    }

    private static int colX(int cx, int cw, int h) {
        return cx + h * (colW(cw) + 8);
    }

    private static int handRowY(int py, int r) {
        return py + 90 + r * 21;
    }

    private static int skyRowY(int py, int r) {
        return py + 72 + r * 23;
    }

    private static void small(DrawContext c, MinecraftClient mc, Theme th, int x, int y, String label, boolean h, float o) {
        Ui.rrect(c, x, y, 14, 14, 5, Ui.alpha(h ? th.hover : th.off, o));
        Ui.text(c, mc.textRenderer, label, x + (14 - Ui.w(mc.textRenderer, label)) / 2, y + 3, Ui.alpha(th.text, o), false);
    }

    private static void switchAt(DrawContext c, int x, int y, float anim, Theme th, int accent, float o) {
        Ui.rrect(c, x, y, 30, 14, 7, Ui.alpha(Ui.lerp(th.off, accent, anim), o));
        Ui.rrect(c, x + 2 + Math.round(anim * 16), y + 2, 10, 10, 5, Ui.alpha(0xFFFFFFFF, o));
    }

    private static void skyAdjust(int row, int d) {
        boolean sh = Screen.hasShiftDown();
        switch (row) {
            case 0: SkyCfg.mode = 1 - SkyCfg.mode; break;
            case 1: SkyCfg.top = (SkyCfg.top + d + SkyCfg.COLORS.length) % SkyCfg.COLORS.length; break;
            case 2: SkyCfg.hor = (SkyCfg.hor + d + SkyCfg.COLORS.length) % SkyCfg.COLORS.length; break;
            case 3: SkyCfg.pic = (SkyCfg.pic + d + Sky.count()) % Sky.count(); break;
            case 4: SkyCfg.bright = clamp(SkyCfg.bright + d * (sh ? 20 : 5), 20, 100); break;
            default: SkyCfg.speed = clamp(SkyCfg.speed + d * (sh ? 5 : 1), 0, 20); break;
        }
    }

    static void render(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent, int cx, int cw, int py) {
        Sky.ensureLoaded();
        for (int i = 0; i < PAGES.length; i++) {
            int bx = cx + i * 58;
            boolean sl = i == page;
            boolean h = in(mx, my, bx, py + 44, 54, 22);
            Ui.rrect(c, bx, py + 44, 54, 22, 7, Ui.alpha(sl ? Ui.alpha(accent, 0.30f) : (h ? th.hover : th.row), o));
            Ui.text(c, mc.textRenderer, PAGES[i], bx + (54 - Ui.w(mc.textRenderer, PAGES[i])) / 2, py + 51,
                    Ui.alpha(sl ? th.text : th.muted, o), false);
        }
        Module m = mod();
        if (m != null) {
            Ui.text(c, mc.textRenderer, "Включено", cx + cw - 40 - Ui.w(mc.textRenderer, "Включено") - 6, py + 51, Ui.alpha(th.muted, o), false);
            switchAt(c, cx + cw - 34, py + 48, m.anim, th, accent, o);
        }

        if (page == 0) renderHands(c, mc, th, mx, my, o, cx, cw, py);
        else if (page == 1) renderSky(c, mc, th, mx, my, o, accent, cx, cw, py);
        else renderDecor(c, mc, th, mx, my, o, accent, cx, cw, py);
    }

    private static void renderHands(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int cx, int cw, int py) {
        int w = colW(cw);
        for (int h = 0; h < 2; h++) {
            int x = colX(cx, cw, h);
            Ui.text(c, mc.textRenderer, h == 0 ? "Правая рука" : "Левая рука", x + 2, py + 74, Ui.alpha(th.text, o), false);
            boolean hr = in(mx, my, x + w - 42, py + 72, 42, 13);
            Ui.rrect(c, x + w - 42, py + 72, 42, 13, 5, Ui.alpha(hr ? th.hover : th.off, o));
            Ui.text(c, mc.textRenderer, "Сброс", x + w - 42 + (42 - Ui.w(mc.textRenderer, "Сброс")) / 2, py + 75, Ui.alpha(th.muted, o), false);
            for (int r = 0; r < 7; r++) {
                int y = handRowY(py, r);
                Ui.rrect(c, x, y, w, 18, 6, Ui.alpha(th.row, o));
                Ui.text(c, mc.textRenderer, HandCfg.LABELS[r], x + 6, y + 5, Ui.alpha(th.text, o), false);
                String v = String.valueOf(HandCfg.V[h][r]) + (r == 3 ? "%" : "");
                Ui.text(c, mc.textRenderer, v, x + w - 52 - Ui.w(mc.textRenderer, v), y + 5, Ui.alpha(th.muted, o), false);
                small(c, mc, th, x + w - 46, y + 2, "-", in(mx, my, x + w - 46, y + 2, 14, 14), o);
                small(c, mc, th, x + w - 26, y + 2, "+", in(mx, my, x + w - 26, y + 2, 14, 14), o);
            }
        }
        Ui.text(c, mc.textRenderer, "Shift при клике — шаг ×10. Z больше — рука дальше.", cx, py + 90 + 7 * 21 + 1, Ui.alpha(th.muted, 0.8f * o), false);
    }

    private static void renderSky(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent, int cx, int cw, int py) {
        int w = 160;
        for (int r = 0; r < SKY_ROWS.length; r++) {
            int y = skyRowY(py, r);
            boolean dim = (SkyCfg.mode == 1 && (r == 1 || r == 2)) || (SkyCfg.mode == 0 && r == 3);
            float a = dim ? 0.45f : 1f;
            Ui.rrect(c, cx, y, w, 20, 6, Ui.alpha(th.row, o));
            Ui.text(c, mc.textRenderer, SKY_ROWS[r], cx + 6, y + 6, Ui.alpha(th.text, o * a), false);
            String v;
            switch (r) {
                case 0: v = SkyCfg.mode == 1 ? "Картинка" : "Цвет"; break;
                case 1: v = SkyCfg.COLOR_NAMES[SkyCfg.top]; break;
                case 2: v = SkyCfg.COLOR_NAMES[SkyCfg.hor]; break;
                case 3: v = Sky.name(SkyCfg.pic); break;
                case 4: v = SkyCfg.bright + "%"; break;
                default: v = String.valueOf(SkyCfg.speed); break;
            }
            v = Ui.trim(mc.textRenderer, v, 62);
            Ui.text(c, mc.textRenderer, v, cx + w - 42 - Ui.w(mc.textRenderer, v), y + 6, Ui.alpha(th.muted, o * a), false);
            if (r == 1 || r == 2) {
                int col = SkyCfg.COLORS[r == 1 ? SkyCfg.top : SkyCfg.hor];
                Ui.circle(c, cx + 62, y + 10, 4, Ui.alpha(col, o * a));
            }
            small(c, mc, th, cx + w - 38, y + 3, "<", in(mx, my, cx + w - 38, y + 3, 14, 14), o);
            small(c, mc, th, cx + w - 20, y + 3, ">", in(mx, my, cx + w - 20, y + 3, 14, 14), o);
        }
        boolean hb = in(mx, my, cx, py + 214, 150, 18);
        Ui.rrect(c, cx, py + 214, 150, 18, 7, Ui.alpha(hb ? th.hover : th.row, o));
        String lb = "Обновить свои картинки";
        Ui.text(c, mc.textRenderer, lb, cx + (150 - Ui.w(mc.textRenderer, lb)) / 2, py + 219, Ui.alpha(th.muted, o), false);

        // предпросмотр
        int px = cx + 170, pw = cw - 170, py2 = py + 72, ph = 62;
        Ui.rrect(c, px, py2, pw, ph, 8, Ui.alpha(th.side, o));
        Identifier id = SkyCfg.mode == 1 ? Sky.tex(SkyCfg.pic) : null;
        if (id != null) {
            c.drawTexture(RenderLayer::getGuiTextured, id, px + 3, py2 + 3, 0f, 0f, pw - 6, ph - 6,
                    Sky.texW(SkyCfg.pic), Sky.texH(SkyCfg.pic), Sky.texW(SkyCfg.pic), Sky.texH(SkyCfg.pic));
        } else {
            int top = SkyCfg.COLORS[SkyCfg.top], hor = SkyCfg.COLORS[SkyCfg.hor];
            int bands = 14, bh = (ph - 6) / bands + 1;
            for (int i = 0; i < bands; i++) {
                int col = Ui.lerp(top, hor, i / (float) (bands - 1));
                c.fill(px + 3, py2 + 3 + i * (ph - 6) / bands, px + pw - 3, py2 + 3 + i * (ph - 6) / bands + bh, Ui.alpha(col, o));
            }
        }
        String hint = "Свои PNG: config/moxvisual/sky. Нажмите «Обновить».";
        List<OrderedText> ls = mc.textRenderer.wrapLines(Ui.t(hint), pw);
        for (int i = 0; i < ls.size() && i < 6; i++) {
            Ui.text(c, mc.textRenderer, ls.get(i), px, py2 + ph + 6 + i * 10, Ui.alpha(th.muted, 0.85f * o), false);
        }
    }

    private static final int CARD_H = 66;

    private static int cardW(int cw) {
        return (cw - 16) / 3;
    }

    private static void renderDecor(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent, int cx, int cw, int py) {
        int w = cardW(cw);
        double t = System.nanoTime() / 1e9;
        for (int i = 0; i < Decor.NAMES.length; i++) {
            int x = cx + (i % 3) * (w + 8), y = py + 76 + (i / 3) * (CARD_H + 8);
            c.enableScissor(x, y, x + w, y + CARD_H);
            Ui.rrect(c, x, y, w, CARD_H, 8, Ui.alpha(0xFF0C0A1C, o));
            if (i > 0) {
                int ppx = x + w / 4, ppy = y + CARD_H / 4, ppw = w / 2, pph = CARD_H / 2;
                Decor.back(c, i, x, y, w, CARD_H, ppx, ppy, ppw, pph, o, t);
                Ui.rrect(c, ppx, ppy, ppw, pph, 4, Ui.alpha(0xF0151521, o));
                Decor.front(c, i, x, y, w, CARD_H, ppx, ppy, ppw, pph, o, t);
            }
            c.fill(x, y + CARD_H - 16, x + w, y + CARD_H, Ui.alpha(0xAA000000, o));
            Ui.text(c, mc.textRenderer, Decor.NAMES[i], x + 6, y + CARD_H - 12, Ui.alpha(0xFFFFFFFF, o), false);
            c.disableScissor();
            if (i == Decor.idx) {
                Ui.outline(c, x - 1, y - 1, w + 2, CARD_H + 2, Ui.alpha(accent, o));
                Ui.outline(c, x, y, w, CARD_H, Ui.alpha(accent, o));
            } else if (in(mx, my, x, y, w, CARD_H)) {
                Ui.outline(c, x, y, w, CARD_H, Ui.alpha(0xFFFFFFFF, 0.5f * o));
            }
        }
        Ui.text(c, mc.textRenderer, "Декор рисуется вокруг меню. Нажмите на карточку, чтобы выбрать.", cx, py + 76 + 2 * (CARD_H + 8) + 2, Ui.alpha(th.muted, 0.85f * o), false);
    }

    /** Возвращает действие для автоповтора при удержании кнопки (или null). Действие уже выполнено один раз. */
    static Runnable click(int mx, int my, int cx, int cw, int py) {
        for (int i = 0; i < PAGES.length; i++) {
            if (in(mx, my, cx + i * 58, py + 44, 54, 22)) {
                page = i;
                return null;
            }
        }
        if (page < 2 && in(mx, my, cx + cw - 40, py + 44, 40, 22)) {
            Module m = mod();
            m.enabled = !m.enabled;
            Island.push(m.name, m.enabled ? "включено" : "выключено");
            Config.save();
            return null;
        }
        if (page == 0) {
            int w = colW(cw);
            for (int h = 0; h < 2; h++) {
                int x = colX(cx, cw, h);
                if (in(mx, my, x + w - 42, py + 72, 42, 13)) {
                    HandCfg.reset(h);
                    Config.save();
                    return null;
                }
                for (int r = 0; r < 7; r++) {
                    int y = handRowY(py, r);
                    for (int dir = -1; dir <= 1; dir += 2) {
                        int bx = dir < 0 ? x + w - 46 : x + w - 26;
                        if (in(mx, my, bx, y + 2, 14, 14)) {
                            final int hh = h, rr = r, dd = dir;
                            Runnable a = () -> HandCfg.adjust(hh, rr, dd * (Screen.hasShiftDown() ? 10 : 1));
                            a.run();
                            return a;
                        }
                    }
                }
            }
        } else if (page == 2) {
            int w = cardW(cw);
            for (int k = 0; k < Decor.NAMES.length; k++) {
                int x = cx + (k % 3) * (w + 8), y = py + 76 + (k / 3) * (CARD_H + 8);
                if (in(mx, my, x, y, w, CARD_H)) {
                    Decor.idx = k;
                    Config.save();
                    Island.push("Декор", Decor.NAMES[k]);
                    return null;
                }
            }
        } else {
            for (int r = 0; r < SKY_ROWS.length; r++) {
                int y = skyRowY(py, r);
                for (int dir = -1; dir <= 1; dir += 2) {
                    int bx = dir < 0 ? cx + 160 - 38 : cx + 160 - 20;
                    if (in(mx, my, bx, y + 3, 14, 14)) {
                        final int rr = r, dd = dir;
                        Runnable a = () -> skyAdjust(rr, dd);
                        a.run();
                        Config.save();
                        return rr >= 4 ? a : null;
                    }
                }
            }
            if (in(mx, my, cx, py + 214, 150, 18)) {
                Sky.reload();
                Island.push("Небо", "картинок: " + Sky.count());
            }
        }
        return null;
    }
}
