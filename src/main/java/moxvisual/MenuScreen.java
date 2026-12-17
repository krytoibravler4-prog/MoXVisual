package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MenuScreen extends Screen {
    private static final int SIDE = 104;
    private static final int ROW = 26;
    private static final int GAP = 3;
    private static final int PROW = 22;
    private static final int PGAP = 3;
    private static final int WROW = 24;

    private static final String[] TABS = {"HUD", "Бой", "Утилиты", "Система", "Частицы", "Визуалы", "Бинды", "Тема"};
    private static final String[] CATS = {"HUD", "Бой", "Утилиты", "Система"};
    private static final String[] SUBS = {
            "Нажмите на функцию, чтобы открыть настройки и бинд",
            "Цель, эффекты и визуалы боя",
            "Чат, GPS, метки и автоматизация",
            "Производительность и память",
            "Редактор собственных частиц",
            "Свои руки и своё небо",
            "Горячие клавиши. Клик по клавише, затем нажмите новую",
            "Цвета и стиль оформления"
    };
    private static final String[] PLABELS = {"Цвет", "Размер", "Время", "Количество", "Скорость", "Гравитация", "Форма"};

    private static int menuDx = 0, menuDy = 0;

    private int tab = 0;
    private int pstyle = 0;
    private float open = 0f;
    private float scroll = 0f;
    private long last = System.nanoTime();
    private float dtf = 0.016f;

    private boolean prevKey = true;
    private boolean prevLmb = false;
    private boolean inited = false;

    private Module drag = null;
    private int dragDx, dragDy;
    private boolean pdrag = false;
    private int pdx, pdy;
    private Binds.Action listening = null;

    private Module sel = null;          // открытое окно функции
    private Runnable repeat = null;
    private long repeatAt = 0;
    private Setting editing = null;     // редактируемое текстовое поле
    private final StringBuilder edit = new StringBuilder();
    private final Map<String, Float> hov = new HashMap<>();

    private int px, py, pw, ph, cx, cw;
    private int wx, wy, ww, wh;

    public MenuScreen() {
        super(Text.literal("MoX Visual"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // ---------- вспомогательное ----------
    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Плавная подсветка (SmoothButtons): без модуля — мгновенная. */
    private float hv(String key, boolean h) {
        float t = h ? 1f : 0f;
        float cur = hov.getOrDefault(key, 0f);
        cur = MoXVisual.on("smoothbuttons") ? cur + (t - cur) * Math.min(1f, dtf * 16f) : t;
        hov.put(key, cur);
        return cur;
    }

    private void layout() {
        pw = Math.min(400, width - 16);
        ph = Math.min(250, height - 16);
        px = (width - pw) / 2 + menuDx;
        py = (height - ph) / 2 + menuDy + (int) ((1f - open) * 14f);
        cx = px + SIDE + 14;
        cw = pw - SIDE - 28;
    }

    private int tabY(int i) {
        return py + 50 + i * 22;
    }

    private int listTop() {
        return tab == 4 ? py + 74 : py + 44;
    }

    private int listBottom() {
        return py + ph - 10;
    }

    private int rowH() {
        return tab == 4 ? PROW + PGAP : ROW + GAP;
    }

    private int rowCount() {
        if (tab <= 3) return MoXVisual.category(CATS[tab]).size();
        if (tab == 4) return PLABELS.length;
        if (tab == 6) return Binds.ACTIONS.size();
        return 0;
    }

    private float maxScroll() {
        return Math.max(0, rowCount() * rowH() - (listBottom() - listTop()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (sel == null) scroll = Math.max(0f, Math.min(maxScroll(), scroll - (float) verticalAmount * 20f));
        return true;
    }

    // ---------- ввод с клавиатуры ----------
    private void commitEdit() {
        if (editing != null) {
            editing.s = edit.toString().trim();
            Config.save();
            editing = null;
        }
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (editing != null) {
            boolean ok = !editing.numeric || (c >= '0' && c <= '9') || (c == '-' && edit.length() == 0);
            if (ok && edit.length() < 60) edit.append(c);
            return true;
        }
        return super.charTyped(c, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                listening = null;
                prevKey = true;
            }
            return true;
        }
        if (editing != null) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (edit.length() > 0) edit.setLength(edit.length() - 1);
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
                commitEdit();
            } else if (key == GLFW.GLFW_KEY_V && Screen.hasControlDown()) {
                String clip = MinecraftClient.getInstance().keyboard.getClipboard();
                for (char ch : clip.toCharArray()) {
                    boolean ok = !editing.numeric || (ch >= '0' && ch <= '9') || (ch == '-' && edit.length() == 0);
                    if (ok && edit.length() < 60) edit.append(ch);
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && sel != null) {
            sel = null;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---------- клики ----------
    private void startDrag(int mx, int my) {
        List<Module> all = MoXVisual.MODULES;
        for (int i = all.size() - 1; i >= 0; i--) {
            Module m = all.get(i);
            if (m.draggable && m.enabled && m.bw > 0 && in(mx, my, m.bx, m.by, m.bw, m.bh)) {
                drag = m;
                dragDx = mx - m.x;
                dragDy = my - m.y;
                return;
            }
        }
    }

    private void adjust(ParticleStyle s, int row, int d) {
        switch (row) {
            case 0: s.color = (s.color + d + ParticleStyle.COLORS.length + 1) % (ParticleStyle.COLORS.length + 1); break;
            case 1: s.size = clamp(s.size + d, 1, 10); break;
            case 2: s.life = clamp(s.life + d * 2, 4, 60); break;
            case 3: s.count = clamp(s.count + d * 2, 2, 40); break;
            case 4: s.speed = clamp(s.speed + d, 1, 10); break;
            case 5: s.gravity = clamp(s.gravity + d, -5, 10); break;
            default: s.shape = (s.shape + d + 3) % 3; break;
        }
    }

    private void toggle(Module m) {
        m.enabled = !m.enabled;
        Island.push(m.name, m.enabled ? "включено" : "выключено");
        Config.save();
    }

    private void layoutWin() {
        if (sel == null) return;
        int rows = 2 + (sel.draggable ? 1 : 0) + sel.settings.size();
        ww = Math.min(300, pw - 20);
        wh = 48 + rows * (WROW + 4) + 8;
        wx = px + (pw - ww) / 2;
        wy = py + Math.max(5, (ph - wh) / 2);
    }

    private int wrowY(int i) {
        return wy + 44 + i * (WROW + 4);
    }

    private void clickWindow(int mx, int my) {
        layoutWin();
        if (!in(mx, my, wx, wy, ww, wh) || in(mx, my, wx + ww - 26, wy + 6, 20, 20)) {
            sel = null;
            return;
        }
        int r = 0;
        if (in(mx, my, wx + ww - 116, wrowY(r) + 2, 104, 20)) {
            listening = Binds.find("toggle." + sel.id);
            return;
        }
        r++;
        if (in(mx, my, wx + 12, wrowY(r), ww - 24, WROW)) {
            toggle(sel);
            return;
        }
        r++;
        if (sel.draggable) {
            if (in(mx, my, wx + 12, wrowY(r), ww - 24, WROW)) {
                sel.colorIdx++;
                if (sel.colorIdx >= MoXVisual.PALETTE.length) sel.colorIdx = -1;
                Config.save();
                return;
            }
            r++;
        }
        for (Setting s : sel.settings) {
            int ry = wrowY(r++);
            if (s.type == Setting.Type.BOOL) {
                if (in(mx, my, wx + 12, ry, ww - 24, WROW)) {
                    s.b = !s.b;
                    Config.save();
                    return;
                }
            } else if (s.type == Setting.Type.INT) {
                if (in(mx, my, wx + ww - 12 - 46, ry + 3, 18, 18)) {
                    s.i = clamp(s.i - s.step, s.min, s.max);
                    Config.save();
                    return;
                }
                if (in(mx, my, wx + ww - 12 - 24, ry + 3, 18, 18)) {
                    s.i = clamp(s.i + s.step, s.min, s.max);
                    Config.save();
                    return;
                }
            } else {
                int fw = ww - 24 - 104;
                if (in(mx, my, wx + ww - 12 - fw, ry + 2, fw, 20)) {
                    editing = s;
                    edit.setLength(0);
                    edit.append(s.s);
                    return;
                }
            }
        }
    }

    private void click(int mx, int my) {
        if (listening != null) return;
        if (editing != null) commitEdit();
        if (sel != null) {
            clickWindow(mx, my);
            return;
        }
        if (!in(mx, my, px, py, pw, ph)) {
            startDrag(mx, my);
            return;
        }
        if (my < py + 44) {
            pdrag = true;
            pdx = mx - px;
            pdy = my - py;
            return;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (in(mx, my, px + 8, tabY(i), SIDE - 16, 20)) {
                tab = i;
                scroll = 0f;
                return;
            }
        }
        int top = listTop(), bottom = listBottom();

        if (tab <= 3) {
            List<Module> list = MoXVisual.category(CATS[tab]);
            if (my < top || my >= bottom) return;
            for (int i = 0; i < list.size(); i++) {
                int ry = top - (int) scroll + i * (ROW + GAP);
                if (!in(mx, my, cx, ry, cw, ROW)) continue;
                Module m = list.get(i);
                int tx = cx + cw - 40;
                int dcx = tx - 16, dcy = ry + ROW / 2;
                if (in(mx, my, tx - 4, ry, 48, ROW)) {
                    toggle(m);
                } else if (m.draggable && Math.abs(mx - dcx) <= 7 && Math.abs(my - dcy) <= 7) {
                    m.colorIdx++;
                    if (m.colorIdx >= MoXVisual.PALETTE.length) m.colorIdx = -1;
                    Config.save();
                } else {
                    sel = m;
                }
                return;
            }
        } else if (tab == 4) {
            for (int i = 0; i < ParticleStyle.ALL.length; i++) {
                if (in(mx, my, cx + i * 58, py + 44, 54, 22)) {
                    pstyle = i;
                    return;
                }
            }
            if (my < top || my >= bottom) return;
            ParticleStyle s = ParticleStyle.ALL[pstyle];
            for (int r = 0; r < PLABELS.length; r++) {
                int ry = top - (int) scroll + r * (PROW + PGAP);
                if (in(mx, my, cx + 106, ry + 2, 18, 18)) {
                    adjust(s, r, -1);
                    Config.save();
                    return;
                }
                if (in(mx, my, cx + 128, ry + 2, 18, 18)) {
                    adjust(s, r, 1);
                    Config.save();
                    return;
                }
            }
        } else if (tab == 5) {
            Runnable rp = VisualsPage.click(mx, my, cx, cw, py);
            if (rp != null) {
                repeat = rp;
                repeatAt = System.currentTimeMillis() + 380;
            }
        } else if (tab == 6) {
            if (my < top || my >= bottom) return;
            for (int i = 0; i < Binds.ACTIONS.size(); i++) {
                int ry = top - (int) scroll + i * (ROW + GAP);
                if (in(mx, my, cx + cw - 94, ry + 4, 86, 18)) {
                    listening = Binds.ACTIONS.get(i);
                    return;
                }
            }
        } else {
            for (int i = 0; i < MoXVisual.PALETTE.length; i++) {
                if (in(mx, my, cx + i * 36, py + 62, 30, 30)) {
                    MoXVisual.accentIndex = i;
                    Config.save();
                    return;
                }
            }
            int bw = (cw - 8) / 2;
            for (int i = 0; i < Theme.ALL.length; i++) {
                if (in(mx, my, cx + i * (bw + 8), py + 124, bw, 26)) {
                    MoXVisual.themeIndex = i;
                    Config.save();
                    return;
                }
            }
            if (in(mx, my, cx, py + 164, 170, 26)) {
                Hud.resetPositions();
                Config.save();
                Island.push("HUD", "позиции сброшены");
            }
            if (in(mx, my, cx, py + 198, 170, 26)) {
                Ui.fontIdx = (Ui.fontIdx + 1) % Ui.FONT_NAMES.length;
                Config.save();
            }
        }
    }

    private void pollListening(long win) {
        for (int k = 32; k <= 348; k++) {
            if (k == GLFW.GLFW_KEY_ESCAPE) continue;
            if (GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS) {
                if (k == GLFW.GLFW_KEY_BACKSPACE && listening != Binds.menu) listening.key = -1;
                else listening.key = k;
                if (listening == Binds.menu) Binds.menu.down = true;
                listening = null;
                prevKey = true;
                Config.save();
                return;
            }
        }
    }

    // ---------- отрисовка ----------
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Theme th = Theme.cur();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        dtf = dt;
        long win = mc.getWindow().getHandle();

        layout();

        if (listening != null) {
            pollListening(win);
        } else if (editing == null) {
            int mk = Binds.menu.key;
            boolean down = mk >= 0 && GLFW.glfwGetKey(win, mk) == GLFW.GLFW_PRESS;
            if (down && !prevKey) {
                Binds.menu.down = true;
                Config.save();
                mc.setScreen(null);
                return;
            }
            prevKey = down;
        }

        boolean lmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!inited) {
            prevLmb = lmb;
            inited = true;
        } else {
            if (lmb && !prevLmb) click(mx, my);
            if (drag != null) {
                if (lmb) {
                    drag.x = clamp(mx - dragDx, 0, Math.max(0, width - Math.max(drag.bw, 10)));
                    drag.y = clamp(my - dragDy, 0, Math.max(0, height - Math.max(drag.bh, 10)));
                    drag.placed = true;
                } else {
                    drag = null;
                    Config.save();
                }
            }
            if (pdrag) {
                if (lmb) {
                    int nx = clamp(mx - pdx, 0, Math.max(0, width - pw));
                    int ny = clamp(my - pdy, 0, Math.max(0, height - ph));
                    menuDx = nx - (width - pw) / 2;
                    menuDy = ny - (height - ph) / 2;
                } else {
                    pdrag = false;
                }
            }
            prevLmb = lmb;
        }
        if (!lmb) {
            if (repeat != null) {
                Config.save();
                repeat = null;
            }
        } else if (repeat != null && System.currentTimeMillis() >= repeatAt) {
            repeat.run();
            repeatAt = System.currentTimeMillis() + 45;
        }

        float k = Math.min(1f, dt * 14f);
        open += (1f - open) * k;
        for (Module m : MoXVisual.MODULES) m.anim += ((m.enabled ? 1f : 0f) - m.anim) * k;
        scroll = Math.max(0f, Math.min(maxScroll(), scroll));
        layout();

        int accent = MoXVisual.accent();
        float o = open;

        c.fill(0, 0, width, height, Ui.alpha(0xFF000000, 0.45f * o));
        if (o < 0.08f) return;

        for (Module m : MoXVisual.MODULES) {
            if (!m.draggable || !m.enabled || m.bw <= 0) continue;
            boolean h = in(mx, my, m.bx, m.by, m.bw, m.bh) || m == drag;
            Ui.outline(c, m.bx - 1, m.by - 1, m.bw + 2, m.bh + 2, Ui.alpha(accent, (h ? 0.95f : 0.45f) * o));
        }

        double decT = System.nanoTime() / 1e9;
        Decor.back(c, Decor.idx, 0, 0, width, height, px, py, pw, ph, o, decT);
        if (th.glow > 0f) Ui.shadow(c, px, py, pw, ph, th.radius, 8, accent, th.glow * o);
        Ui.shadow(c, px, py, pw, ph, th.radius, 6, 0xFF000000, 0.5f * o);
        Ui.rrect(c, px, py, pw, ph, th.radius, Ui.alpha(th.bg, o));
        Ui.rrect(c, px, py, SIDE, ph, th.radius, Ui.alpha(th.side, o));
        c.fill(px + SIDE - th.radius, py, px + SIDE, py + ph, Ui.alpha(th.side, o));

        Ui.rrect(c, px + 12, py + 12, 4, 26, 2, Ui.alpha(accent, o));
        Ui.text(c, mc.textRenderer, Ui.b("MoX"), px + 22, py + 14, Ui.alpha(accent, o), false);
        Ui.text(c, mc.textRenderer, "Visual", px + 22, py + 27, Ui.alpha(th.muted, o), false);

        boolean modal = sel != null;
        for (int i = 0; i < TABS.length; i++) {
            int ty = tabY(i);
            boolean selTab = i == tab;
            float hh = hv("tab" + i, !modal && in(mx, my, px + 8, ty, SIDE - 16, 20));
            if (selTab) {
                Ui.rrect(c, px + 8, ty, SIDE - 16, 20, 6, Ui.alpha(accent, 0.22f * o));
                Ui.rrect(c, px + 8, ty + 5, 3, 11, 1, Ui.alpha(accent, o));
            } else if (hh > 0.02f) {
                Ui.rrect(c, px + 8, ty, SIDE - 16, 20, 6, Ui.alpha(0xFFFFFFFF, 0.08f * hh * o));
            }
            Ui.text(c, mc.textRenderer, TABS[i], px + 20, ty + 6, Ui.alpha(selTab ? th.text : th.muted, o), false);
        }
        Ui.text(c, mc.textRenderer, Binds.keyName(Binds.menu.key) + " — закрыть",
                px + 8, py + ph - 14, Ui.alpha(th.muted, 0.8f * o), false);

        Ui.text(c, mc.textRenderer, Ui.b(TABS[tab]), cx, py + 14, Ui.alpha(th.text, o), false);
        Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, SUBS[tab], cw), cx, py + 27, Ui.alpha(th.muted, o), false);

        if (tab <= 3) renderModules(c, mc, th, mx, my, o, accent, modal);
        else if (tab == 4) renderParticles(c, mc, th, mx, my, o, accent);
        else if (tab == 5) VisualsPage.render(c, mc, th, sel == null ? mx : -1000, sel == null ? my : -1000, o, accent, cx, cw, py);
        else if (tab == 6) renderBinds(c, mc, th, mx, my, o, accent);
        else renderTheme(c, mc, th, mx, my, o, accent);

        Decor.front(c, Decor.idx, 0, 0, width, height, px, py, pw, ph, o, decT);
        if (sel != null) renderWindow(c, mc, th, mx, my, o, accent);
    }

    private void renderModules(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent, boolean modal) {
        List<Module> list = MoXVisual.category(CATS[tab]);
        int top = listTop(), bottom = listBottom();
        c.enableScissor(cx - 4, top, cx + cw + 4, bottom);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int ry = top - (int) scroll + i * (ROW + GAP);
            if (ry + ROW < top || ry > bottom) continue;
            boolean hovered = !modal && in(mx, my, cx, ry, cw, ROW) && my >= top && my < bottom;
            float hh = hv("row" + m.id, hovered);
            Ui.rrect(c, cx, ry, cw, ROW, 7, Ui.alpha(Ui.lerp(th.row, th.hover, hh), o));

            int tx = cx + cw - 40;
            int textW = cw - 40 - (m.draggable ? 34 : 12);
            Ui.text(c, mc.textRenderer, m.name, cx + 11, ry + 5, Ui.alpha(th.text, o), false);
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, m.desc, textW), cx + 11, ry + 15, Ui.alpha(th.muted, o), false);

            if (m.draggable) {
                int dcx = tx - 16, dcy = ry + ROW / 2;
                Ui.circle(c, dcx, dcy, 6, Ui.alpha(0xFFFFFFFF, 0.25f * o));
                Ui.circle(c, dcx, dcy, 5, Ui.alpha(m.color(), o));
            }
            switchAt(c, tx, ry + ROW / 2 - 7, m.anim, th, accent, o);
        }
        c.disableScissor();
    }

    private void switchAt(DrawContext c, int tx, int ty, float anim, Theme th, int accent, float o) {
        Ui.rrect(c, tx, ty, 30, 14, 7, Ui.alpha(Ui.lerp(th.off, accent, anim), o));
        int kx = tx + 2 + Math.round(anim * 16);
        Ui.rrect(c, kx, ty + 2, 10, 10, 5, Ui.alpha(0xFFFFFFFF, o));
    }

    // ---------- окно функции: бинд и настройки ----------
    private void renderWindow(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        layoutWin();
        Module m = sel;
        Ui.rrect(c, px, py, pw, ph, th.radius, Ui.alpha(0xFF000000, 0.62f * o));
        Ui.shadow(c, wx, wy, ww, wh, 10, 8, accent, 0.4f * o);
        Ui.rrect(c, wx, wy, ww, wh, 10, Ui.alpha(th.bg | 0xFF000000, o));
        Ui.rrect(c, wx, wy, ww, 4, 2, Ui.alpha(accent, o));

        Ui.text(c, mc.textRenderer, Ui.b(m.name), wx + 14, wy + 12, Ui.alpha(th.text, o), false);
        Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, m.desc, ww - 50), wx + 14, wy + 25, Ui.alpha(th.muted, o), false);
        boolean hx = in(mx, my, wx + ww - 26, wy + 6, 20, 20);
        Ui.circle(c, wx + ww - 16, wy + 16, 8, Ui.alpha(hx ? th.hover : th.row, o));
        Ui.text(c, mc.textRenderer, "x", wx + ww - 18, wy + 12, Ui.alpha(th.text, o), false);

        int r = 0;
        // бинд
        Binds.Action act = Binds.find("toggle." + m.id);
        int ry = wrowY(r++);
        Ui.rrect(c, wx + 12, ry, ww - 24, WROW, 7, Ui.alpha(th.row, o));
        Ui.text(c, mc.textRenderer, "Клавиша", wx + 20, ry + 8, Ui.alpha(th.text, o), false);
        boolean lis = act != null && act == listening;
        boolean hb = in(mx, my, wx + ww - 116, ry + 2, 104, 20);
        float hbv = hv("wbind", hb);
        Ui.rrect(c, wx + ww - 116, ry + 2, 104, 20, 6,
                Ui.alpha(lis ? Ui.alpha(accent, 0.35f) : Ui.lerp(th.off, th.hover, hbv), o));
        String bl = lis ? "Нажмите..." : (act == null ? "—" : Binds.keyName(act.key));
        Ui.text(c, mc.textRenderer, bl, wx + ww - 116 + (104 - Ui.w(mc.textRenderer, bl)) / 2, ry + 8,
                Ui.alpha(lis ? accent : th.text, o), false);

        // вкл/выкл
        ry = wrowY(r++);
        rowBg(c, th, "wen", mx, my, wx + 12, ry, ww - 24, o);
        Ui.text(c, mc.textRenderer, "Включено", wx + 20, ry + 8, Ui.alpha(th.text, o), false);
        switchAt(c, wx + ww - 12 - 38, ry + 5, m.anim, th, accent, o);

        // цвет
        if (m.draggable) {
            ry = wrowY(r++);
            rowBg(c, th, "wcol", mx, my, wx + 12, ry, ww - 24, o);
            Ui.text(c, mc.textRenderer, "Цвет (клик — сменить)", wx + 20, ry + 8, Ui.alpha(th.text, o), false);
            Ui.circle(c, wx + ww - 28, ry + WROW / 2, 7, Ui.alpha(0xFFFFFFFF, 0.3f * o));
            Ui.circle(c, wx + ww - 28, ry + WROW / 2, 6, Ui.alpha(m.color(), o));
        }

        // настройки
        for (Setting s : m.settings) {
            ry = wrowY(r++);
            if (s.type == Setting.Type.BOOL) {
                rowBg(c, th, "ws" + s.id, mx, my, wx + 12, ry, ww - 24, o);
                Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, s.name, ww - 90), wx + 20, ry + 8, Ui.alpha(th.text, o), false);
                float a = hv("wb" + s.id + m.id, s.b);
                switchAt(c, wx + ww - 12 - 38, ry + 5, a, th, accent, o);
            } else if (s.type == Setting.Type.INT) {
                Ui.rrect(c, wx + 12, ry, ww - 24, WROW, 7, Ui.alpha(th.row, o));
                Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, s.name, ww - 130), wx + 20, ry + 8, Ui.alpha(th.text, o), false);
                String v = String.valueOf(s.i);
                Ui.text(c, mc.textRenderer, v, wx + ww - 12 - 52 - Ui.w(mc.textRenderer, v), ry + 8, Ui.alpha(th.muted, o), false);
                stepBtn(c, mc, th, wx + ww - 12 - 46, ry + 3, "-", in(mx, my, wx + ww - 12 - 46, ry + 3, 18, 18), o);
                stepBtn(c, mc, th, wx + ww - 12 - 24, ry + 3, "+", in(mx, my, wx + ww - 12 - 24, ry + 3, 18, 18), o);
            } else {
                Ui.rrect(c, wx + 12, ry, ww - 24, WROW, 7, Ui.alpha(th.row, o));
                Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, s.name, 92), wx + 20, ry + 8, Ui.alpha(th.text, o), false);
                int fw = ww - 24 - 104;
                int fx = wx + ww - 12 - fw;
                boolean ed = s == editing;
                Ui.rrect(c, fx, ry + 2, fw, 20, 6, Ui.alpha(ed ? Ui.alpha(accent, 0.3f) : th.off, o));
                String shown = ed ? edit.toString() + ((System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "") : s.s;
                if (shown.isEmpty()) shown = "—";
                String t = Ui.w(mc.textRenderer, shown) > fw - 10 ? "…" + trimTail(mc, shown, fw - 18) : shown;
                Ui.text(c, mc.textRenderer, t, fx + 5, ry + 8, Ui.alpha(th.text, o), false);
            }
        }
    }

    private String trimTail(MinecraftClient mc, String s, int w) {
        int i = 0;
        while (i < s.length() && Ui.w(mc.textRenderer, s.substring(i)) > w) i++;
        return s.substring(i);
    }

    private void rowBg(DrawContext c, Theme th, String key, int mx, int my, int x, int y, int w, float o) {
        float hh = hv(key, in(mx, my, x, y, w, WROW));
        Ui.rrect(c, x, y, w, WROW, 7, Ui.alpha(Ui.lerp(th.row, th.hover, hh), o));
    }

    // ---------- вкладки ----------
    private void renderBinds(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        int top = listTop(), bottom = listBottom();
        c.enableScissor(cx - 4, top, cx + cw + 4, bottom);
        for (int i = 0; i < Binds.ACTIONS.size(); i++) {
            Binds.Action a = Binds.ACTIONS.get(i);
            int ry = top - (int) scroll + i * (ROW + GAP);
            if (ry + ROW < top || ry > bottom) continue;
            Ui.rrect(c, cx, ry, cw, ROW, 7, Ui.alpha(th.row, o));
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, a.name, cw - 110), cx + 11, ry + 9, Ui.alpha(th.text, o), false);
            int bx = cx + cw - 94, by = ry + 4;
            boolean lis = a == listening;
            float hh = hv("bd" + a.id, in(mx, my, bx, by, 86, 18) && my >= top && my < bottom);
            Ui.rrect(c, bx, by, 86, 18, 6, Ui.alpha(lis ? Ui.alpha(accent, 0.35f) : Ui.lerp(th.off, th.hover, hh), o));
            String label = lis ? "Нажмите..." : Binds.keyName(a.key);
            int tw = Ui.w(mc.textRenderer, label);
            Ui.text(c, mc.textRenderer, label, bx + (86 - tw) / 2, by + 5, Ui.alpha(lis ? accent : th.text, o), false);
        }
        c.disableScissor();
    }

    private void renderParticles(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        for (int i = 0; i < ParticleStyle.ALL.length; i++) {
            int bx = cx + i * 58;
            boolean sl = i == pstyle;
            float hh = hv("ps" + i, in(mx, my, bx, py + 44, 54, 22));
            Ui.rrect(c, bx, py + 44, 54, 22, 7, Ui.alpha(sl ? Ui.alpha(accent, 0.30f) : Ui.lerp(th.row, th.hover, hh), o));
            String n = ParticleStyle.ALL[i].name;
            Ui.text(c, mc.textRenderer, n, bx + (54 - Ui.w(mc.textRenderer, n)) / 2, py + 51,
                    Ui.alpha(sl ? th.text : th.muted, o), false);
        }
        ParticleStyle s = ParticleStyle.ALL[pstyle];

        int pvx = cx + 156, pvy = py + 74, pvw = cw - 156, pvh = 110;
        Ui.rrect(c, pvx, pvy, pvw, pvh, 8, Ui.alpha(th.side, o));
        Ui.text(c, mc.textRenderer, "Предпросмотр", pvx + 6, pvy + 5, Ui.alpha(th.muted, o), false);
        if (o > 0.9f && sel == null) Particles.renderPreview(c, s, pvx, pvy + 14, pvw, pvh - 14);

        int top = listTop(), bottom = listBottom();
        c.enableScissor(cx - 4, top, cx + 152, bottom);
        for (int r = 0; r < PLABELS.length; r++) {
            int ry = top - (int) scroll + r * (PROW + PGAP);
            if (ry + PROW < top || ry > bottom) continue;
            Ui.rrect(c, cx, ry, 148, PROW, 7, Ui.alpha(th.row, o));
            Ui.text(c, mc.textRenderer, PLABELS[r], cx + 7, ry + 7, Ui.alpha(th.text, o), false);

            String val;
            switch (r) {
                case 0: val = null; break;
                case 1: val = String.valueOf(s.size); break;
                case 2: val = String.format(Locale.ROOT, "%.1fс", s.life * 0.05); break;
                case 3: val = String.valueOf(s.count); break;
                case 4: val = String.valueOf(s.speed); break;
                case 5: val = String.valueOf(s.gravity); break;
                default: val = ParticleStyle.SHAPES[s.shape]; break;
            }
            if (r == 0) {
                int col = s.rainbow() ? ParticleStyle.hsv(System.currentTimeMillis() / 900f) : s.baseColor();
                Ui.circle(c, cx + 60, ry + PROW / 2, 5, Ui.alpha(col, o));
                Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, ParticleStyle.COLOR_NAMES[s.color], 34),
                        cx + 68, ry + 7, Ui.alpha(th.muted, o), false);
            } else {
                Ui.text(c, mc.textRenderer, val, cx + 102 - Ui.w(mc.textRenderer, val), ry + 7, Ui.alpha(th.muted, o), false);
            }
            stepBtn(c, mc, th, cx + 106, ry + 2, "-", in(mx, my, cx + 106, ry + 2, 18, 18) && my >= top && my < bottom, o);
            stepBtn(c, mc, th, cx + 128, ry + 2, "+", in(mx, my, cx + 128, ry + 2, 18, 18) && my >= top && my < bottom, o);
        }
        c.disableScissor();
    }

    private void stepBtn(DrawContext c, MinecraftClient mc, Theme th, int x, int y, String label, boolean h, float o) {
        float hh = hv("sb" + x + "_" + y, h);
        Ui.rrect(c, x, y, 18, 18, 6, Ui.alpha(Ui.lerp(th.off, th.hover, hh), o));
        Ui.text(c, mc.textRenderer, label, x + (18 - Ui.w(mc.textRenderer, label)) / 2, y + 5, Ui.alpha(th.text, o), false);
    }

    private void button(DrawContext c, MinecraftClient mc, Theme th, int x, int y, int w, int h, String label, boolean sl, boolean hv, float o, int accent) {
        float hh = hv("btn" + x + "_" + y, hv);
        int bg = sl ? Ui.alpha(accent, 0.28f) : Ui.lerp(th.row, th.hover, hh);
        Ui.rrect(c, x, y, w, h, 7, Ui.alpha(bg, o));
        int tw = Ui.w(mc.textRenderer, label);
        Ui.text(c, mc.textRenderer, label, x + (w - tw) / 2, y + (h - 8) / 2, Ui.alpha(sl ? th.text : th.muted, o), false);
    }

    private void renderTheme(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        Ui.text(c, mc.textRenderer, "Акцентный цвет: " + MoXVisual.PALETTE_NAMES[MoXVisual.accentIndex], cx, py + 46, Ui.alpha(th.text, o), false);
        for (int i = 0; i < MoXVisual.PALETTE.length; i++) {
            int sx = cx + i * 36, sy = py + 62;
            boolean sl = i == MoXVisual.accentIndex;
            boolean h = in(mx, my, sx, sy, 30, 30);
            if (sl) Ui.rrect(c, sx - 2, sy - 2, 34, 34, 10, Ui.alpha(0xFFFFFFFF, o));
            Ui.rrect(c, sx, sy, 30, 30, 8, Ui.alpha(MoXVisual.PALETTE[i], (h || sl) ? o : 0.85f * o));
        }
        Ui.text(c, mc.textRenderer, "Стиль меню", cx, py + 108, Ui.alpha(th.text, o), false);
        int bw = (cw - 8) / 2;
        for (int i = 0; i < Theme.ALL.length; i++) {
            int bx = cx + i * (bw + 8);
            button(c, mc, th, bx, py + 124, bw, 26, Theme.ALL[i].name, i == MoXVisual.themeIndex,
                    in(mx, my, bx, py + 124, bw, 26), o, accent);
        }
        button(c, mc, th, cx, py + 164, 170, 26, "Сбросить позиции HUD", false, in(mx, my, cx, py + 164, 170, 26), o, accent);
        button(c, mc, th, cx, py + 198, 170, 26, "Шрифт: " + Ui.FONT_NAMES[Ui.fontIdx], false, in(mx, my, cx, py + 198, 170, 26), o, accent);
    }
}
