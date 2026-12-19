package dev.redclient.mixin;

import dev.redclient.CamState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sends mouse movement to the camera instead of the player while Freecam / Freelook is on. */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void redclient$look(double dx, double dy, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if ((Object) this != mc.player) return;

        if (CamState.freecam) {
            CamState.fcYaw += (float) dx * 0.15f;
            CamState.fcPitch = MathHelper.clamp(CamState.fcPitch + (float) dy * 0.15f, -90.0f, 90.0f);
            ci.cancel();
        } else if (CamState.freelook) {
            CamState.flYaw += (float) dx * 0.15f;
            CamState.flPitch = MathHelper.clamp(CamState.flPitch + (float) dy * 0.15f, -90.0f, 90.0f);
            ci.cancel();
        }
    }
}
