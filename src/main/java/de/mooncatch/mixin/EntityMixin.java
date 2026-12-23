package de.mooncatch.mixin;

import de.mooncatch.MoonCatchController;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void mooncatch$lockMouse(double deltaX, double deltaY, CallbackInfo ci) {
        if (MoonCatchController.isActive() && (Object) this == MinecraftClient.getInstance().player) {
            ci.cancel();
        }
    }
}
