package dev.redclient;

/** Shared camera state used by Freecam, Freelook, the camera mixin and the ESP projection. */
public final class CamState {
    private CamState() {}

    public static boolean freecam;
    public static boolean freelook;

    // Freecam position (current + previous tick, so the camera can be smoothed)
    public static double fcX, fcY, fcZ;
    public static double pfcX, pfcY, pfcZ;
    public static float fcYaw, fcPitch;

    // Freelook rotation
    public static float flYaw, flPitch;

    public static double lx(float tp) { return pfcX + (fcX - pfcX) * tp; }
    public static double ly(float tp) { return pfcY + (fcY - pfcY) * tp; }
    public static double lz(float tp) { return pfcZ + (fcZ - pfcZ) * tp; }
}
