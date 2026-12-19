package dev.redclient.mixin;

import dev.redclient.CamState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets Freecam and Freelook override where the camera sits and which way it points. */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void redclient$update(CallbackInfo ci) {
        if (CamState.freecam) {
            float tp = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
            setPos(CamState.lx(tp), CamState.ly(tp), CamState.lz(tp));
            setRotation(CamState.fcYaw, CamState.fcPitch);
        } else if (CamState.freelook) {
            setRotation(CamState.flYaw, CamState.flPitch);
        }
    }
}
