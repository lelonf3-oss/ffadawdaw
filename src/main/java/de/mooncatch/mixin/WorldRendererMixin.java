package de.mooncatch.mixin;

import de.mooncatch.MoonCatchController;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.mooncatch.MoonCatchMod;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Der Vanilla-Mond wird während der Szene schwarz gezeichnet und ist additiv damit unsichtbar. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @ModifyExpressionValue(method = "renderSky", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/render/WorldRenderer;MOON_PHASES:Lnet/minecraft/util/Identifier;"))
    private Identifier mooncatch$hideMoon(Identifier original) {
        return MoonCatchController.isRunning() ? MoonCatchMod.id("textures/black.png") : original;
    }
}
