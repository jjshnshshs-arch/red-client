package dev.redclient.module;

import dev.redclient.RedClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.Locale;

public class Module {

    public interface Tick {
        void run(Module self, MinecraftClient mc);
    }

    public interface Hud {
        void render(Module self, DrawContext ctx, MinecraftClient mc, float tickProgress);
    }

    public final Tab tab;
    public final String name;
    public final String description;

    public boolean hasSetting;
    public String settingName = "";
    public double value, min, max, step;
    /** True if this module needs the block-entity scanner to be running. */
    public boolean usesScan;

    private boolean enabled;
    private Runnable enableAction;
    private Runnable disableAction;
    private Tick tickAction;
    private Hud hudAction;

    public Module(Tab tab, String name, String description) {
        this.tab = tab;
        this.name = name;
        this.description = description;
    }

    public Module setting(String label, double def, double min, double max, double step) {
        this.hasSetting = true;
        this.settingName = label;
        this.value = def;
        this.min = min;
        this.max = max;
        this.step = step;
        return this;
    }

    public Module scan() { this.usesScan = true; return this; }
    public Module onEnable(Runnable r) { this.enableAction = r; return this; }
    public Module onDisable(Runnable r) { this.disableAction = r; return this; }
    public Module onTick(Tick t) { this.tickAction = t; return this; }
    public Module onHud(Hud h) { this.hudAction = h; return this; }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean on) {
        if (on == enabled) return;
        enabled = on;
        try {
            Runnable r = on ? enableAction : disableAction;
            if (r != null) r.run();
        } catch (Throwable t) {
            RedClient.LOGGER.error("Module {} failed to {}", name, on ? "enable" : "disable", t);
        }
    }

    public void toggle() { setEnabled(!enabled); }

    /** Steps the setting up by one step, wrapping back to the minimum. */
    public void cycleValue() {
        if (!hasSetting) return;
        value += step;
        if (value > max + 1e-9) value = min;
        value = Math.round(value * 1000.0) / 1000.0;
    }

    public String valueText() {
        if (!hasSetting) return "";
        if (step >= 1.0 && Math.abs(value - Math.rint(value)) < 1e-9) {
            return settingName + " " + (long) value;
        }
        return settingName + " " + String.format(Locale.ROOT, "%.2f", value);
    }

    public void doTick(MinecraftClient mc) {
        if (!enabled || tickAction == null) return;
        try {
            tickAction.run(this, mc);
        } catch (Throwable t) {
            RedClient.LOGGER.error("Module {} crashed in tick, disabling it", name, t);
            setEnabled(false);
        }
    }

    public void doHud(DrawContext ctx, MinecraftClient mc, float tp) {
        if (!enabled || hudAction == null) return;
        try {
            hudAction.render(this, ctx, mc, tp);
        } catch (Throwable t) {
            RedClient.LOGGER.error("Module {} crashed while drawing, disabling it", name, t);
            setEnabled(false);
        }
    }
}
