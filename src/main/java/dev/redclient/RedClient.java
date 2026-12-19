package dev.redclient;

import dev.redclient.gui.ClickGuiScreen;
import dev.redclient.module.Module;
import dev.redclient.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RedClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("RedClient");

    private static boolean shiftWasDown;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        Config.load();

        ClientTickEvents.END_CLIENT_TICK.register(RedClient::tick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.of("redclient", "overlay"),
                (ctx, tickCounter) -> Overlay.render(ctx, tickCounter));

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register(
                        (s, ctx, mouseX, mouseY, delta) -> Branding.draw(ctx, s));
            }
        });

        LOGGER.info("Red Client loaded - press Right Shift in a world to open the menu");
    }

    private static void tick(MinecraftClient mc) {
        long handle = mc.getWindow().getHandle();
        boolean down = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !shiftWasDown && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new ClickGuiScreen());
        }
        shiftWasDown = down;

        if (mc.player == null || mc.world == null) {
            // Left the world: make sure the camera modules don't stay stuck on
            ModuleManager.get("Freecam").setEnabled(false);
            ModuleManager.get("Freelook").setEnabled(false);
            return;
        }

        Scanner.tick(mc);
        for (Module m : ModuleManager.all()) {
            m.doTick(mc);
        }
    }
}
