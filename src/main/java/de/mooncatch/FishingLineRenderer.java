package de.mooncatch;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Schnur, Haken und Schwimmer. Alle Punkte sind relativ zur Kamera. */
public final class FishingLineRenderer {
    private static final int SEGMENTS = 32;

    private FishingLineRenderer() {
    }

    public static void render(WorldRenderContext context, MoonCatchAnimation scene, float time) {
        if (time < 14) {
            return;
        }
        Vec3d camera = context.camera().getPos();
        Vec3d tip = PlayerAnimationController.rodTip(context, scene, time);
        Vec3d anchor = scene.hookAnchor(time).subtract(camera);
        Vec3d normal = scene.hookNormal(time);
        Vec3d eyeEnd = anchor.add(normal.multiply(0.8));

        Vec3d end;
        double sag;
        if (time < MoonCatchAnimation.CAST_RELEASE) {
            end = tip.add(0, -0.18, 0);
            sag = 0;
        } else if (time < MoonCatchAnimation.ATTACH) {
            float flight = (time - MoonCatchAnimation.CAST_RELEASE)
                    / (MoonCatchAnimation.ATTACH - MoonCatchAnimation.CAST_RELEASE);
            float eased = 1 - (1 - flight) * (1 - flight);
            end = tip.lerp(eyeEnd, eased).add(0, MathHelper.sin(flight * MathHelper.PI) * 4.0, 0);
            sag = 2.5 * MathHelper.sin(flight * MathHelper.PI);
        } else {
            end = eyeEnd;
            sag = 0.8 * (1 - MoonCatchAnimation.smooth(time, MoonCatchAnimation.ATTACH,
                    MoonCatchAnimation.REEL_START));
        }

        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        VertexConsumer consumer = Mesh.solid(context.consumers());
        int color = mix(0xFFE8E8F0, 0xFF262626, MoonCatchAnimation.dayAmount(time));

        Vec3d previous = tip;
        for (int i = 1; i <= SEGMENTS; i++) {
            float t = i / (float) SEGMENTS;
            Vec3d point = tip.lerp(end, t).add(0, -sag * 4 * t * (1 - t), 0);
            ribbon(consumer, matrix, previous, point, color);
            previous = point;
        }

        if (time < MoonCatchAnimation.CAST_RELEASE) {
            bobber(consumer, matrix, end, scene, 0.02);
            return;
        }
        // Haken: vom Öhr in die Oberfläche und als Bogen wieder heraus
        Vec3d point = time < MoonCatchAnimation.ATTACH ? end.subtract(normal.multiply(0.8)) : anchor;
        Vec3d side = scene.right.multiply(0.4);
        int steel = 0xFFB8BEC8;
        ribbon(consumer, matrix, end, point, steel);
        Vec3d bend = point.add(side).add(normal.multiply(0.1));
        ribbon(consumer, matrix, point, bend, steel);
        ribbon(consumer, matrix, bend, bend.add(normal.multiply(0.45)), steel);

        Vec3d bobber = end.add(tip.subtract(end).normalize().multiply(1.1));
        bobber(consumer, matrix, bobber, scene, 0.25);
    }

    /** Zur Kamera gedrehtes Band mit gleichbleibender Dicke auf dem Bildschirm. */
    private static void ribbon(VertexConsumer consumer, Matrix4f matrix, Vec3d a, Vec3d b, int color) {
        Vec3d middle = a.add(b).multiply(0.5);
        Vec3d side = b.subtract(a).crossProduct(middle).normalize();
        Vec3d sideA = side.multiply(a.length() * 0.0013);
        Vec3d sideB = side.multiply(b.length() * 0.0013);
        Mesh.quad(consumer, matrix, a.add(sideA), a.subtract(sideA), b.subtract(sideB), b.add(sideB),
                middle.multiply(-1), color);
    }

    private static void bobber(VertexConsumer consumer, Matrix4f matrix, Vec3d center,
                               MoonCatchAnimation scene, double size) {
        Vec3d x = scene.right.multiply(size);
        Vec3d y = new Vec3d(0, size * 0.5, 0);
        Vec3d z = scene.forward.multiply(size);
        Mesh.box(consumer, matrix, center.add(y), x, y, z, 0xFFD32F2F);
        Mesh.box(consumer, matrix, center.subtract(y), x, y, z, 0xFFF4F4F4);
    }

    private static int mix(int a, int b, float amount) {
        int result = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int value = (int) MathHelper.lerp(amount, (a >> shift) & 255, (b >> shift) & 255);
            result |= value << shift;
        }
        return result;
    }
}
