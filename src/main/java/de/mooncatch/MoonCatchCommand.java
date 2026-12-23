package de.mooncatch;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;

public final class MoonCatchCommand {
    private MoonCatchCommand() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("mooncatch")
                        .then(ClientCommandManager.literal("start").executes(context -> {
                            MoonCatchController.requestStart(MinecraftClient.getInstance());
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("reset").executes(context -> {
                            MoonCatchController.stop(MinecraftClient.getInstance(), true);
                            return 1;
                        }))));
    }
}
