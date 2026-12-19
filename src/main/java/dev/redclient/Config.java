package dev.redclient;

import dev.redclient.module.Module;
import dev.redclient.module.ModuleManager;
import dev.redclient.module.Tab;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Remembers which modules are on and their settings between launches. */
public final class Config {
    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("redclient.properties");
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) {
            p.load(in);
        } catch (Exception e) {
            RedClient.LOGGER.warn("Could not read config", e);
            return;
        }
        for (Module m : ModuleManager.all()) {
            String v = p.getProperty(m.name + ".value");
            if (v != null && m.hasSetting) {
                try {
                    m.value = Math.max(m.min, Math.min(m.max, Double.parseDouble(v)));
                } catch (NumberFormatException ignored) {
                }
            }
            // Movement modules always start off so you never spawn in flying or frozen
            if (m.tab != Tab.MOVEMENT && "true".equals(p.getProperty(m.name + ".enabled"))) {
                m.setEnabled(true);
            }
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Module m : ModuleManager.all()) {
            p.setProperty(m.name + ".enabled", Boolean.toString(m.isEnabled()));
            if (m.hasSetting) p.setProperty(m.name + ".value", Double.toString(m.value));
        }
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Red Client");
        } catch (Exception e) {
            RedClient.LOGGER.warn("Could not save config", e);
        }
    }
}
