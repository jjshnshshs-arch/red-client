package dev.redclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Drawing helpers for the 2D ESP overlay. */
public final class Esp {
    private Esp() {}

    private static final int FILL_ALPHA = 0x26000000;

    /**
     * Draws a box around a world-space cuboid. Returns the screen rectangle {x1, y1, x2, y2},
     * or null if it is off-screen or partly behind you.
     */
    public static int[] box(DrawContext ctx, double x1, double y1, double z1,
                            double x2, double y2, double z2, int color, String label) {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;

        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? x1 : x2;
            double y = (i & 2) == 0 ? y1 : y2;
            double z = (i & 4) == 0 ? z1 : z2;
            double[] s = View.screen(x, y, z);
            if (s[2] <= 0.1) return null;
            minX = Math.min(minX, s[0]);
            maxX = Math.max(maxX, s[0]);
            minY = Math.min(minY, s[1]);
            maxY = Math.max(maxY, s[1]);
        }
        if (maxX < 0 || minX > View.sw || maxY < 0 || minY > View.sh) return null;

        int ix1 = (int) Math.max(-100, Math.min(View.sw + 100, minX));
        int ix2 = (int) Math.max(-100, Math.min(View.sw + 100, maxX));
        int iy1 = (int) Math.max(-100, Math.min(View.sh + 100, minY));
        int iy2 = (int) Math.max(-100, Math.min(View.sh + 100, maxY));

        ctx.fill(ix1, iy1, ix2, iy2, (color & 0x00FFFFFF) | FILL_ALPHA);
        ctx.drawBorder(ix1, iy1, Math.max(1, ix2 - ix1), Math.max(1, iy2 - iy1), color);
        if (label != null) text(ctx, label, (ix1 + ix2) / 2, iy1 - 11, color);
        return new int[]{ix1, iy1, ix2, iy2};
    }

    public static int[] blockBox(DrawContext ctx, int x, int y, int z, int color, String label) {
        return box(ctx, x, y, z, x + 1, y + 1, z + 1, color, label);
    }

    public static int[] entityBox(DrawContext ctx, Entity e, float tp, int color, String label) {
        Vec3d l = e.getLerpedPos(tp);
        double w = e.getWidth() / 2.0;
        return box(ctx, l.x - w, l.y, l.z - w, l.x + w, l.y + e.getHeight(), l.z + w, color, label);
    }

    /** Text centred on cx with a dark backing so it stays readable. */
    public static void text(DrawContext ctx, String str, int cx, int y, int color) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int w = tr.getWidth(str);
        ctx.fill(cx - w / 2 - 2, y - 1, cx + w / 2 + 2, y + 9, 0x88000000);
        ctx.drawText(tr, str, cx - w / 2, y, color, false);
    }

    /** Line from the crosshair to a point in the world. Points behind you point towards the screen edge. */
    public static void tracer(DrawContext ctx, double x, double y, double z, int color) {
        double[] c = View.camSpace(x, y, z);
        double sx, sy;
        if (c[2] > 0.05) {
            sx = View.sw / 2.0 + c[0] / c[2] * View.focal;
            sy = View.sh / 2.0 - c[1] / c[2] * View.focal;
        } else {
            double hx = c[0], hy = c[1];
            double len = Math.hypot(hx, hy);
            if (len < 1e-4) {
                hx = 0;
                hy = -1;
                len = 1;
            }
            sx = View.sw / 2.0 + hx / len * View.sw;
            sy = View.sh / 2.0 - hy / len * View.sh;
        }
        line(ctx, View.sw / 2, View.sh / 2, (int) sx, (int) sy, color);
    }

    public static void line(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
        int dx = x1 - x0, dy = y1 - y0;
        int steps = Math.min(Math.max(Math.abs(dx), Math.abs(dy)), 3000);
        if (steps == 0) return;
        for (int i = 0; i <= steps; i++) {
            int x = x0 + dx * i / steps;
            int y = y0 + dy * i / steps;
            if (x < 0 || y < 0 || x >= View.sw || y >= View.sh) continue;
            ctx.fill(x, y, x + 1, y + 1, color);
        }
    }

    public static int colorFor(String kind) {
        switch (kind) {
            case "chest": return 0xFFFFA500;
            case "trapped_chest": return 0xFFFF4040;
            case "ender_chest": return 0xFFB266FF;
            case "shulker_box": return 0xFFFF66CC;
            case "barrel": return 0xFFC8905A;
            case "furnace":
            case "blast_furnace":
            case "smoker": return 0xFFAAAAAA;
            case "hopper": return 0xFF66DDDD;
            case "dispenser":
            case "dropper": return 0xFF888888;
            case "bed": return 0xFFFF5577;
            case "beacon": return 0xFF55FFFF;
            case "mob_spawner":
            case "spawner": return 0xFF3355FF;
            case "sign":
            case "hanging_sign": return 0xFFFFFF55;
            case "brewing_stand":
            case "enchanting_table": return 0xFF55FF99;
            default: return 0xFFFFFFFF;
        }
    }

    public static String pretty(String kind) {
        return kind.replace('_', ' ');
    }
}
