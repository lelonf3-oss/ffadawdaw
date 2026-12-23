package de.mooncatch.mixin;

import de.mooncatch.MoonCatchController;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void mooncatch$rotate(BlockView area, Entity focused, boolean thirdPerson, boolean inverseView,
                                  float tickDelta, CallbackInfo ci) {
        if (MoonCatchController.isRunning()) {
            setRotation(MoonCatchController.scene().yaw,
                    MoonCatchController.scene().cameraPitch(MoonCatchController.time(tickDelta)));
        }
    }
}
