package de.mooncatch;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.Random;

/** Echte 3D-Kugel mit prozedural erzeugter Kratertextur. */
public final class MoonRenderer {
    private static final Identifier TEXTURE = MoonCatchMod.id("dynamic/moon");
    private static final int SLICES = 48;
    private static final int STACKS = 32;
    private static boolean textureReady;

    private MoonRenderer() {
    }

    public static void clear() {
        // Die Textur wird wiederverwendet; sonst gibt es keine temporären Objekte.
    }

    public static void render(WorldRenderContext context, MoonCatchAnimation scene, float time) {
        createTexture();
        Vec3d center = scene.moonPosition(time).subtract(context.camera().getPos());
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        VertexConsumer consumer = context.consumers().getBuffer(RenderLayer.getText(TEXTURE));
        // Feste Lichtrichtung: schräg von oben links, vom Startpunkt aus gesehen
        Vec3d light = scene.forward.multiply(-1).add(0, 0.6, 0).subtract(scene.right.multiply(0.6)).normalize();

        for (int stack = 0; stack < STACKS; stack++) {
            for (int slice = 0; slice < SLICES; slice++) {
                int[][] corners = {{slice, stack}, {slice + 1, stack}, {slice + 1, stack + 1}, {slice, stack + 1}};
                for (int[] corner : corners) {
                    float u = corner[0] / (float) SLICES;
                    float v = corner[1] / (float) STACKS;
                    Vec3d normal = direction(u, v);
                    int level = (int) (255 * MathHelper.clamp(
                            0.55 + 0.5 * Math.max(0, normal.dotProduct(light)), 0.0, 1.0));
                    int color = 0xFF000000 | (level << 16) | (level << 8) | level;
                    Mesh.vertex(consumer, matrix,
                            center.add(normal.multiply(MoonCatchAnimation.MOON_RADIUS)), color, u, v);
                }
            }
        }
        sparks(context, scene, time, matrix);
    }

    private static void sparks(WorldRenderContext context, MoonCatchAnimation scene, float time, Matrix4f matrix) {
        float age = time - MoonCatchAnimation.ATTACH;
        if (age < 0 || age > 14) {
            return;
        }
        VertexConsumer consumer = Mesh.solid(context.consumers());
        Vec3d anchor = scene.hookAnchor(time).subtract(context.camera().getPos());
        double size = 0.28 * (1 - age / 14);
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI * 2 / 10;
            Vec3d offset = scene.right.multiply(Math.cos(angle)).add(0, Math.sin(angle), 0)
                    .multiply(0.5 + age * 0.28);
            Mesh.box(consumer, matrix, anchor.add(offset), new Vec3d(size, 0, 0), new Vec3d(0, size, 0),
                    new Vec3d(0, 0, size), 0xFFFFF3A0);
        }
    }

    private static Vec3d direction(float u, float v) {
        double phi = u * Math.PI * 2;
        double theta = v * Math.PI;
        return new Vec3d(Math.sin(theta) * Math.cos(phi), Math.cos(theta), Math.sin(theta) * Math.sin(phi));
    }

    private static void createTexture() {
        if (textureReady) {
            return;
        }
        int width = 160;
        int height = 80;
        Random random = new Random(1969);
        int craters = 90;
        Vec3d[] centers = new Vec3d[craters];
        double[] radii = new double[craters];
        for (int i = 0; i < craters; i++) {
            centers[i] = direction(random.nextFloat(), (float) (Math.acos(1 - 2 * random.nextDouble()) / Math.PI));
            radii[i] = i < 10 ? 0.18 + random.nextDouble() * 0.12 : 0.04 + random.nextDouble() * 0.09;
        }

        NativeImage image = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Vec3d p = direction((x + 0.5F) / width, (y + 0.5F) / height);
                double value = 208;
                double maria = Math.sin(p.x * 3.1 + 1.3) + Math.sin(p.y * 4.3 - 0.7) + Math.sin(p.z * 3.7 + 2.1)
                        + 0.4 * Math.sin((p.x + p.y * 2 - p.z) * 7);
                if (maria > 0.9) {
                    value -= 48;
                }
                for (int i = 0; i < craters; i++) {
                    double angle = Math.acos(MathHelper.clamp(p.dotProduct(centers[i]), -1.0, 1.0));
                    double relative = angle / radii[i];
                    if (relative < 0.75) {
                        value -= 34;
                    } else if (relative < 1.05) {
                        value += 30;
                    }
                }
                value += Math.floorMod((int) (p.x * 23) * 7349 + (int) (p.y * 23) * 9151
                        + (int) (p.z * 23) * 3253, 19) - 9;
                int gray = MathHelper.clamp((int) value / 8 * 8, 72, 248);
                int blue = Math.min(255, gray + 6);
                image.setColor(x, y, 0xFF000000 | (blue << 16) | (gray << 8) | gray); // ABGR
            }
        }
        MinecraftClient.getInstance().getTextureManager()
                .registerTexture(TEXTURE, new NativeImageBackedTexture(image));
        textureReady = true;
    }
}
