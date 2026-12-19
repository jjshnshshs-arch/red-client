package dev.redclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Works out where the camera is once per frame and projects world positions onto the screen.
 * ESP is drawn as a 2D overlay using this, so it doesn't depend on Minecraft's 3D render code.
 */
public final class View {
    private View() {}

    public static double cx, cy, cz;
    public static double fx, fy, fz;
    public static double rx, ry, rz;
    public static double ux, uy, uz;
    public static double focal;
    public static float yaw, pitch;
    public static int sw, sh;

    public static void begin(MinecraftClient mc, DrawContext ctx, float tp) {
        ClientPlayerEntity p = mc.player;
        sw = ctx.getScaledWindowWidth();
        sh = ctx.getScaledWindowHeight();

        if (CamState.freecam) {
            cx = CamState.lx(tp);
            cy = CamState.ly(tp);
            cz = CamState.lz(tp);
            yaw = CamState.fcYaw;
            pitch = CamState.fcPitch;
        } else {
            Vec3d lp = p.getLerpedPos(tp);
            cx = lp.x;
            cy = lp.y + (p.getEyeY() - p.getY());
            cz = lp.z;
            if (CamState.freelook) {
                yaw = CamState.flYaw;
                pitch = CamState.flPitch;
            } else {
                yaw = p.getYaw(tp);
                pitch = p.getPitch(tp);
            }
        }

        double yr = Math.toRadians(yaw);
        double pr = Math.toRadians(pitch);
        fx = -Math.sin(yr) * Math.cos(pr);
        fy = -Math.sin(pr);
        fz = Math.cos(yr) * Math.cos(pr);
        rx = -Math.cos(yr);
        ry = 0;
        rz = -Math.sin(yr);
        ux = ry * fz - rz * fy;
        uy = rz * fx - rx * fz;
        uz = rx * fy - ry * fx;

        double fov = mc.options.getFov().getValue();
        focal = (sh / 2.0) / Math.tan(Math.toRadians(fov) / 2.0);
    }

    /** Position relative to the camera: {right, up, forward}. */
    public static double[] camSpace(double x, double y, double z) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        return new double[]{
                dx * rx + dy * ry + dz * rz,
                dx * ux + dy * uy + dz * uz,
                dx * fx + dy * fy + dz * fz
        };
    }

    /** Screen position: {x, y, depth}. Depth <= 0 means the point is behind you. */
    public static double[] screen(double x, double y, double z) {
        double[] c = camSpace(x, y, z);
        double d = Math.max(c[2], 0.05);
        return new double[]{
                sw / 2.0 + c[0] / d * focal,
                sh / 2.0 - c[1] / d * focal,
                c[2]
        };
    }

    public static double dist(double x, double y, double z) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
