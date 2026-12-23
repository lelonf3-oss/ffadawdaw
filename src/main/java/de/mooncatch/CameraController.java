package de.mooncatch;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.MinecraftClient;

public final class CameraController {
    private static Perspective savedPerspective;

    private CameraController() {
    }

    public static void begin(MinecraftClient client) {
        savedPerspective = client.options.getPerspective();
        client.options.setPerspective(Perspective.FIRST_PERSON);
    }

    public static void tick(ClientPlayerEntity player, MoonCatchAnimation scene, float time) {
        float pitch = scene.cameraPitch(time);
        player.setYaw(scene.yaw);
        player.setPitch(pitch);
        player.prevYaw = scene.yaw;
        player.prevPitch = pitch;
        player.setVelocity(0, Math.min(0, player.getVelocity().y), 0);
    }

    public static void end(MinecraftClient client) {
        if (savedPerspective != null) {
            client.options.setPerspective(savedPerspective);
            savedPerspective = null;
        }
    }
}
