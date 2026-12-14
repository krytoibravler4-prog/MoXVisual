package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class Hud {
    private Hud() {}

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static boolean on(String id) {
        for (Module m : MoXVisual.MODULES) if (m.id.equals(id)) return m.enabled;
        return false;
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        int x = 6, y = 6;

        if (on("watermark")) {
            y += pill(ctx, mc, x, y, "MoX Visual", "  |  " + mc.getCurrentFps() + " FPS") + 3;
        }
        if (on("coords")) {
            String s = (int) mc.player.getX() + "  " + (int) mc.player.getY() + "  " + (int) mc.player.getZ();
            y += pill(ctx, mc, x, y, "XYZ", "  " + s) + 3;
        }
        if (on("ping")) {
            int ping = 0;
            ClientPlayNetworkHandler h = mc.getNetworkHandler();
            if (h != null) {
                PlayerListEntry e = h.getPlayerListEntry(mc.player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            y += pill(ctx, mc, x, y, "Ping", "  " + ping + " ms") + 3;
        }
        if (on("clock")) {
            y += pill(ctx, mc, x, y, "Время", "  " + LocalTime.now().format(TIME)) + 3;
        }
    }

    /** Рисует плашку: цветной заголовок + белый текст. Возвращает высоту. */
    private static int pill(DrawContext ctx, MinecraftClient mc, int x, int y, String title, String value) {
        int tw = mc.textRenderer.getWidth(title);
        int vw = mc.textRenderer.getWidth(value);
        int w = tw + vw + 14;
        int h = 15;
        Ui.rrect(ctx, x, y, w, h, 3, 0xB0101018);
        ctx.fill(x + 1, y + 3, x + 3, y + h - 3, MoXVisual.accent());
        ctx.drawText(mc.textRenderer, title, x + 7, y + 4, MoXVisual.accent(), true);
        ctx.drawText(mc.textRenderer, value, x + 7 + tw, y + 4, 0xFFF2F2F7, true);
        return h;
    }
}
