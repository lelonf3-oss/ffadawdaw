package de.mooncatch.mixin;

import de.mooncatch.MoonCatchController;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void mooncatch$clearSky(float delta, CallbackInfoReturnable<Float> cir) {
        if (((World) (Object) this).isClient && MoonCatchController.isRunning()) {
            cir.setReturnValue(0.0F);
        }
    }
}
