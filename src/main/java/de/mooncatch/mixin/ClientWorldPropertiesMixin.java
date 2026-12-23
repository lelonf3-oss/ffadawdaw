package de.mooncatch.mixin;

import de.mooncatch.MoonCatchController;
import de.mooncatch.MoonCatchAnimation;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tageszeit nur für die Darstellung; die echte Weltzeit bleibt unverändert. */
@Mixin(ClientWorld.Properties.class)
public abstract class ClientWorldPropertiesMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void mooncatch$time(CallbackInfoReturnable<Long> cir) {
        if (MoonCatchController.isRunning()) {
            cir.setReturnValue(MoonCatchAnimation.timeOfDay(MoonCatchController.time(0)));
        }
    }
}
