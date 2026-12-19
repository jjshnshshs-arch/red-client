package dev.redclient.module;

import dev.redclient.HudLayout;
import dev.redclient.View;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class UiModules {
    private UiModules() {}

    private static void add(Module m) {
        ModuleManager.register(m);
    }

    private static double lastX, lastZ, speedBps;
    private static boolean zoomed;
    private static int savedFov;

    private static void stopZoom(MinecraftClient mc) {
        if (zoomed) {
            mc.options.getFov().setValue(savedFov);
            zoomed = false;
        }
    }

    public static void register() {

        add(new Module(Tab.UI, "Watermark", "Red Client name in the top-left corner")
                .onHud((m, ctx, mc, tp) -> {
                    int y = HudLayout.take(1);
                    ctx.drawText(mc.textRenderer, Text.literal("Red Client").formatted(Formatting.RED, Formatting.BOLD),
                            4, y, 0xFFFF4040, true);
                }));

        add(new Module(Tab.UI, "Coordinates", "Your coordinates, facing direction and the Nether/Overworld equivalent")
                .onHud((m, ctx, mc, tp) -> {
                    PlayerEntity p = mc.player;
                    int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
                    int line = HudLayout.take(2);
                    ctx.drawText(mc.textRenderer, "XYZ  " + x + ", " + y + ", " + z + "  "
                            + p.getHorizontalFacing().asString(), 4, line, 0xFFFFFFFF, true);
                    String other;
                    if (mc.world.getRegistryKey() == World.NETHER) {
                        other = "Overworld  " + (x * 8) + ", " + (z * 8);
                    } else if (mc.world.getRegistryKey() == World.OVERWORLD) {
                        other = "Nether  " + Math.floorDiv(x, 8) + ", " + Math.floorDiv(z, 8);
                    } else {
                        other = "";
                    }
                    ctx.drawText(mc.textRenderer, other, 4, line + 10, 0xFFFF8888, true);
                }));

        add(new Module(Tab.UI, "FPS", "Frames per second and ping")
                .onHud((m, ctx, mc, tp) -> {
                    String s = "FPS  " + mc.getCurrentFps();
                    if (mc.getNetworkHandler() != null) {
                        PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                        if (e != null) s += "   Ping  " + e.getLatency() + "ms";
                    }
                    ctx.drawText(mc.textRenderer, s, 4, HudLayout.take(1), 0xFFFFFFFF, true);
                }));

        add(new Module(Tab.UI, "Speedometer", "Your speed in blocks per second")
                .onTick((m, mc) -> {
                    double dx = mc.player.getX() - lastX;
                    double dz = mc.player.getZ() - lastZ;
                    speedBps = Math.hypot(dx, dz) * 20.0;
                    lastX = mc.player.getX();
                    lastZ = mc.player.getZ();
                })
                .onHud((m, ctx, mc, tp) -> ctx.drawText(mc.textRenderer,
                        String.format(Locale.ROOT, "Speed  %.1f b/s", speedBps), 4, HudLayout.take(1), 0xFFFFFFFF, true)));

        add(new Module(Tab.UI, "Clock", "Real-world time")
                .onHud((m, ctx, mc, tp) -> ctx.drawText(mc.textRenderer,
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")), 4, HudLayout.take(1),
                        0xFFFFFFFF, true)));

        add(new Module(Tab.UI, "ModuleList", "List of enabled modules down the right-hand side")
                .onHud((m, ctx, mc, tp) -> {
                    List<String> names = new ArrayList<>();
                    for (Module o : ModuleManager.all()) {
                        if (o.isEnabled()) names.add(o.name);
                    }
                    names.sort((a, b) -> Integer.compare(mc.textRenderer.getWidth(b), mc.textRenderer.getWidth(a)));
                    int y = 4;
                    for (String n : names) {
                        int w = mc.textRenderer.getWidth(n);
                        ctx.fill(View.sw - w - 7, y - 1, View.sw - 2, y + 9, 0x66000000);
                        ctx.fill(View.sw - 3, y - 1, View.sw - 2, y + 9, 0xFFFF3030);
                        ctx.drawText(mc.textRenderer, n, View.sw - w - 5, y, 0xFFFF6666, false);
                        y += 10;
                    }
                }));

        add(new Module(Tab.UI, "ArmorHUD", "Durability of your armor - handy while using FastXP")
                .onHud((m, ctx, mc, tp) -> {
                    EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                    int x = View.sw - 56;
                    int y = View.sh / 2 - 40;
                    for (EquipmentSlot slot : slots) {
                        ItemStack st = mc.player.getEquippedStack(slot);
                        if (!st.isEmpty()) {
                            ctx.drawItem(st, x, y);
                            if (st.isDamageable()) {
                                int max = st.getMaxDamage();
                                int pct = Math.round((max - st.getDamage()) * 100f / max);
                                int col = pct > 50 ? 0xFF55FF55 : pct > 20 ? 0xFFFFCC33 : 0xFFFF4444;
                                ctx.drawText(mc.textRenderer, pct + "%", x + 20, y + 4, col, true);
                            }
                        }
                        y += 20;
                    }
                }));

        add(new Module(Tab.UI, "Radar", "Top-down radar showing players around you")
                .setting("Range", 64, 16, 256, 16)
                .onHud((m, ctx, mc, tp) -> {
                    int size = 80;
                    int x0 = View.sw - size - 6;
                    int y0 = View.sh - size - 6;
                    double cx = x0 + size / 2.0;
                    double cy = y0 + size / 2.0;
                    ctx.fill(x0, y0, x0 + size, y0 + size, 0x99000000);
                    ctx.drawBorder(x0, y0, size, size, 0xFFB01E1E);
                    ctx.fill((int) cx - 1, (int) cy - 1, (int) cx + 2, (int) cy + 2, 0xFFFFFFFF);

                    double yr = Math.toRadians(View.yaw);
                    double scale = (size / 2.0 - 3) / m.value;
                    for (PlayerEntity pl : mc.world.getPlayers()) {
                        if (pl == mc.player) continue;
                        double dx = pl.getX() - View.cx;
                        double dz = pl.getZ() - View.cz;
                        double fwd = dx * -Math.sin(yr) + dz * Math.cos(yr);
                        double rgt = dx * -Math.cos(yr) + dz * -Math.sin(yr);
                        double px = rgt * scale, py = -fwd * scale;
                        double len = Math.hypot(px, py);
                        double lim = size / 2.0 - 3;
                        if (len > lim) {
                            px = px / len * lim;
                            py = py / len * lim;
                        }
                        ctx.fill((int) (cx + px) - 1, (int) (cy + py) - 1, (int) (cx + px) + 2, (int) (cy + py) + 2, 0xFFFF3030);
                    }
                }));

        add(new Module(Tab.UI, "Fullbright", "See in the dark")
                .onTick((m, mc) -> {
                    StatusEffectInstance cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
                    if (cur == null || cur.getDuration() < 300) {
                        mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 600, 0, false, false));
                    }
                })
                .onDisable(() -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                }));

        add(new Module(Tab.UI, "Zoom", "Hold C to zoom in")
                .setting("FOV", 30, 30, 90, 10)
                .onTick((m, mc) -> {
                    boolean down = mc.currentScreen == null
                            && GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
                    if (down && !zoomed) {
                        savedFov = mc.options.getFov().getValue();
                        mc.options.getFov().setValue((int) m.value);
                        zoomed = true;
                    } else if (!down) {
                        stopZoom(mc);
                    }
                })
                .onDisable(() -> stopZoom(MinecraftClient.getInstance())));
    }
}
