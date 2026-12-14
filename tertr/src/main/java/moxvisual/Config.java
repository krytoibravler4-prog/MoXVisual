package moxvisual;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moxvisual.properties");
    }

    public static void load() {
        Properties p = new Properties();
        try (var in = Files.newInputStream(file())) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        try {
            int idx = Integer.parseInt(p.getProperty("accent", "0"));
            if (idx >= 0 && idx < MoXVisual.PALETTE.length) MoXVisual.accentIndex = idx;
        } catch (NumberFormatException ignored) {}
        for (Module m : MoXVisual.MODULES) {
            m.enabled = Boolean.parseBoolean(p.getProperty("module." + m.id, String.valueOf(m.enabled)));
            m.anim = m.enabled ? 1f : 0f;
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("accent", String.valueOf(MoXVisual.accentIndex));
        for (Module m : MoXVisual.MODULES) p.setProperty("module." + m.id, String.valueOf(m.enabled));
        try (var out = Files.newOutputStream(file())) {
            p.store(out, "MoX Visual");
        } catch (IOException ignored) {}
    }
}
