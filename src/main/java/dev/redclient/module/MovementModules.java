package dev.redclient.module;

import dev.redclient.CamState;
import dev.redclient.mixin.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

public final class MovementModules {
    private MovementModules() {}

    private static void add(Module m) {
        ModuleManager.register(m);
    }

    private static boolean moving(MinecraftClient mc) {
        return mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed()
                || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed();
    }

    /** Sets horizontal velocity from the WASD keys. Returns false if no movement key is held. */
    private static boolean moveHorizontal(ClientPlayerEntity p, MinecraftClient mc, double speed) {
        double f = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
        double s = (mc.options.leftKey.isPressed() ? 1 : 0) - (mc.options.rightKey.isPressed() ? 1 : 0);
        if (f == 0 && s == 0) return false;

        double len = Math.sqrt(f * f + s * s);
        f /= len;
        s /= len;
        double yr = Math.toRadians(p.getYaw());
        double mx = f * -Math.sin(yr) + s * Math.cos(yr);
        double mz = f * Math.cos(yr) + s * Math.sin(yr);
        Vec3d v = p.getVelocity();
        p.setVelocity(mx * speed, v.y, mz * speed);
        return true;
    }

    public static void register() {

        add(new Module(Tab.MOVEMENT, "Freelook", "Look around freely without turning your body or movement direction")
                .onEnable(() -> {
                    ClientPlayerEntity p = MinecraftClient.getInstance().player;
                    if (p == null) return;
                    CamState.flYaw = p.getYaw();
                    CamState.flPitch = p.getPitch();
                    CamState.freelook = true;
                })
                .onDisable(() -> CamState.freelook = false));

        add(new Module(Tab.MOVEMENT, "Freecam", "Detach the camera and fly it around while your body stays put")
                .setting("Speed", 1.0, 0.25, 5.0, 0.25)
                .onEnable(() -> {
                    ClientPlayerEntity p = MinecraftClient.getInstance().player;
                    if (p == null) return;
                    CamState.fcX = CamState.pfcX = p.getX();
                    CamState.fcY = CamState.pfcY = p.getEyeY();
                    CamState.fcZ = CamState.pfcZ = p.getZ();
                    CamState.fcYaw = p.getYaw();
                    CamState.fcPitch = p.getPitch();
                    CamState.freecam = true;
                })
                .onDisable(() -> CamState.freecam = false)
                .onTick((m, mc) -> {
                    double sp = m.value * 0.5;
                    double yr = Math.toRadians(CamState.fcYaw);
                    double pr = Math.toRadians(CamState.fcPitch);
                    double fx = -Math.sin(yr) * Math.cos(pr);
                    double fy = -Math.sin(pr);
                    double fz = Math.cos(yr) * Math.cos(pr);
                    double rx = -Math.cos(yr);
                    double rz = -Math.sin(yr);

                    double f = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
                    double s = (mc.options.rightKey.isPressed() ? 1 : 0) - (mc.options.leftKey.isPressed() ? 1 : 0);
                    double v = (mc.options.jumpKey.isPressed() ? 1 : 0) - (mc.options.sneakKey.isPressed() ? 1 : 0);

                    CamState.pfcX = CamState.fcX;
                    CamState.pfcY = CamState.fcY;
                    CamState.pfcZ = CamState.fcZ;
                    CamState.fcX += (fx * f + rx * s) * sp;
                    CamState.fcY += (fy * f + v) * sp;
                    CamState.fcZ += (fz * f + rz * s) * sp;
                }));

        add(new Module(Tab.MOVEMENT, "Sprint", "Always sprint while moving forward")
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    if (mc.options.forwardKey.isPressed() && !p.isSneaking() && !p.isUsingItem()) {
                        p.setSprinting(true);
                    }
                }));

        add(new Module(Tab.MOVEMENT, "AutoWalk", "Holds the forward key for you")
                .onTick((m, mc) -> mc.options.forwardKey.setPressed(true))
                .onDisable(() -> MinecraftClient.getInstance().options.forwardKey.setPressed(false)));

        add(new Module(Tab.MOVEMENT, "Speed", "Move faster than normal")
                .setting("Multiplier", 1.5, 1.0, 4.0, 0.25)
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    if (CamState.freecam || p.isSneaking()) return;
                    moveHorizontal(p, mc, 0.215 * m.value);
                }));

        add(new Module(Tab.MOVEMENT, "Flight", "Fly in survival: Space goes up, Shift goes down")
                .setting("Speed", 1.0, 0.25, 5.0, 0.25)
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    if (CamState.freecam) return;
                    double sp = 0.2 * m.value;
                    boolean moved = moveHorizontal(p, mc, sp);
                    double vy = 0;
                    if (mc.options.jumpKey.isPressed()) vy += sp;
                    if (mc.options.sneakKey.isPressed()) vy -= sp;
                    // moveHorizontal already set x/z when a key is held; otherwise hover in place
                    Vec3d nv = p.getVelocity();
                    p.setVelocity(moved ? nv.x : 0, vy, moved ? nv.z : 0);
                    p.fallDistance = 0;
                }));

        add(new Module(Tab.MOVEMENT, "Glide", "Fall slowly")
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    Vec3d v = p.getVelocity();
                    if (!p.isOnGround() && v.y < -0.05 && !p.isTouchingWater()) {
                        p.setVelocity(v.x, -0.05, v.z);
                        p.fallDistance = 0;
                    }
                }));

        add(new Module(Tab.MOVEMENT, "Bhop", "Automatically hop while moving")
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    if (p.isOnGround() && moving(mc) && !p.isSneaking() && !CamState.freecam) {
                        Vec3d v = p.getVelocity();
                        p.setVelocity(v.x, 0.42, v.z);
                    }
                }));

        add(new Module(Tab.MOVEMENT, "HighJump", "Jump higher")
                .setting("Power", 1.5, 1.0, 4.0, 0.25)
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    Vec3d v = p.getVelocity();
                    // Right after a normal jump the vertical speed sits around 0.33
                    if (mc.options.jumpKey.isPressed() && v.y > 0.30 && v.y < 0.34) {
                        p.setVelocity(v.x, 0.33 * m.value, v.z);
                    }
                }));

        add(new Module(Tab.MOVEMENT, "Spider", "Climb walls by walking into them")
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    if (p.horizontalCollision && mc.options.forwardKey.isPressed()) {
                        Vec3d v = p.getVelocity();
                        p.setVelocity(v.x, 0.2, v.z);
                    }
                }));

        add(new Module(Tab.MOVEMENT, "FastPlace", "No delay between placing blocks or using items")
                .onTick((m, mc) -> ((MinecraftClientAccessor) mc).redclient$setItemUseCooldown(0)));

        add(new Module(Tab.MOVEMENT, "FastXP", "No delay between throwing XP bottles - repairs Mending armor much faster")
                .onTick((m, mc) -> {
                    ClientPlayerEntity p = mc.player;
                    if (p.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE)
                            || p.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE)) {
                        ((MinecraftClientAccessor) mc).redclient$setItemUseCooldown(0);
                    }
                }));

        add(new Module(Tab.MOVEMENT, "Sneak", "Holds the sneak key for you")
                .onTick((m, mc) -> mc.options.sneakKey.setPressed(true))
                .onDisable(() -> MinecraftClient.getInstance().options.sneakKey.setPressed(false)));
    }
}
