package de.mooncatch;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.util.Identifier;

public class MoonCatchMod implements ClientModInitializer {
    public static final String MOD_ID = "mooncatch";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {
        MoonCatchCommand.register();
        ClientTickEvents.START_CLIENT_TICK.register(MoonCatchController::startTick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> MoonCatchController.stop(client, false)));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (!MoonCatchController.isRunning() || context.consumers() == null || context.matrixStack() == null) {
                return;
            }
            float time = MoonCatchController.time(context.tickCounter().getTickDelta(false));
            MoonCatchAnimation scene = MoonCatchController.scene();
            MoonRenderer.render(context, scene, time);
            PlayerAnimationController.render(context, scene, time);
            FishingLineRenderer.render(context, scene, time);
        });
    }
}
