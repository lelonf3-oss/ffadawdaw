package de.mooncatch.mixin;

import de.mooncatch.MoonCatchController;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void mooncatch$freeze(boolean slowDown, float factor, CallbackInfo ci) {
        if (MoonCatchController.isActive()) {
            movementForward = 0;
            movementSideways = 0;
            pressingForward = false;
            pressingBack = false;
            pressingLeft = false;
            pressingRight = false;
            jumping = false;
            sneaking = false;
        }
    }
}
