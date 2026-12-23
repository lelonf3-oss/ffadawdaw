package de.mooncatch.mixin;

import de.mooncatch.MoonCatchController;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void mooncatch$noBreaking(boolean breaking, CallbackInfo ci) {
        if (MoonCatchController.isActive()) {
            ci.cancel();
        }
    }
}
