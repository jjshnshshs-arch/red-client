package dev.redclient;

import dev.redclient.module.Module;
import dev.redclient.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/** Runs every enabled module's HUD/ESP drawing once per frame. */
public final class Overlay {
    private Overlay() {}

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        float tp = counter.getTickProgress(false);
        View.begin(mc, ctx, tp);
        HudLayout.reset();
        for (Module m : ModuleManager.all()) {
            m.doHud(ctx, mc, tp);
        }
    }
}
