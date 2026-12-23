package de.mooncatch;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Eigener Ego-Perspektiven-Arm mit 3D-Angel, damit die Rutenspitze exakt bekannt ist. */
public final class PlayerAnimationController {
    private static final Identifier ROD = Identifier.ofVanilla("textures/item/fishing_rod_cast.png");

    private record Pixel(float along, float across, int color) {
    }

    private static List<Pixel> pixels;
    private static float diagonalX;
    private static float diagonalY;
    private static float length;

    private PlayerAnimationController() {
    }

    public static void clear() {
        pixels = null;
    }

    /** Griffpunkt im Kameraraum (x rechts, y oben, -z vorne). */
    private static Vec3d grip(float time) {
        float raise = MoonCatchAnimation.smooth(time, 8, 26);
        double x = 0.38;
        double y = MathHelper.lerp(raise, -1.3F, -0.46F);
        double z = -0.95;
        if (time > MoonCatchAnimation.REEL_START && time < MoonCatchAnimation.REEL_END) {
            x += MathHelper.sin(time * 1.1F) * 0.015;
            y += MathHelper.cos(time * 1.1F) * 0.02;
        }
        return new Vec3d(x, y, z);
    }

    private static Vec3d rodVector(MoonCatchAnimation scene, float time) {
        Vector3f rod = new Vector3f(-0.28F, 0.45F, -0.40F);
        rod.rotateX((float) Math.toRadians(scene.rodAngle(time)));
        return new Vec3d(rod.x, rod.y, rod.z);
    }

    /** Rutenspitze relativ zur Kamera, in Weltausrichtung. */
    public static Vec3d rodTip(WorldRenderContext context, MoonCatchAnimation scene, float time) {
        Vec3d view = grip(time).add(rodVector(scene, time));
        Vector3f world = new Vector3f((float) view.x, (float) view.y, (float) view.z);
        context.camera().getRotation().transform(world);
        return new Vec3d(world.x, world.y, world.z);
    }

    public static void render(WorldRenderContext context, MoonCatchAnimation scene, float time) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }
        if (pixels == null) {
            readRod();
        }
        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.multiply(context.camera().getRotation());
        renderArm(context, player, grip(time), time);
        renderRod(context, scene, time);
        matrices.pop();
    }

    private static void renderArm(WorldRenderContext context, ClientPlayerEntity player, Vec3d grip, float time) {
        SkinTextures skin = player.getSkinTextures();
        ModelPart root = MinecraftClient.getInstance().getEntityModelLoader().getModelPart(
                skin.model() == SkinTextures.Model.SLIM ? EntityModelLayers.PLAYER_SLIM : EntityModelLayers.PLAYER);
        int level = (int) MathHelper.lerp(MoonCatchAnimation.dayAmount(time), 170, 255);
        int tint = 0xFF000000 | (level << 16) | (level << 8) | level;

        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.translate(grip.x, grip.y, grip.z);
        // Lokale +y-Achse des Armmodells zeigt von der Schulter zur Hand
        matrices.multiply(new Quaternionf().rotationTo(
                new Vector3f(0, 1, 0), new Vector3f(-0.55F, 0.72F, -0.42F).normalize()));
        matrices.scale(0.75F, 0.75F, 0.75F);
        matrices.translate(1.0F / 16.0F, -9.5F / 16.0F, 0.0F);
        VertexConsumer consumer = context.consumers().getBuffer(RenderLayer.getEntityCutoutNoCull(skin.texture()));
        for (String name : new String[]{"right_arm", "right_sleeve"}) {
            ModelPart part = root.getChild(name);
            part.setPivot(0, 0, 0);
            part.setAngles(0, 0, 0);
            part.render(matrices, consumer, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                    OverlayTexture.DEFAULT_UV, tint);
        }
        matrices.pop();
    }

    /** Extrudiert die Vanilla-Rutentextur zu 3D-Pixeln, wie beim Item-Modell. */
    private static void renderRod(WorldRenderContext context, MoonCatchAnimation scene, float time) {
        Vec3d grip = grip(time);
        Vec3d rod = rodVector(scene, time);
        double full = rod.length() / 0.85;
        Vec3d along = rod.normalize();
        Vec3d toCamera = grip.multiply(-1).normalize();
        Vec3d normal = toCamera.subtract(along.multiply(toCamera.dotProduct(along))).normalize();
        Vec3d across = normal.crossProduct(along).normalize();
        Vec3d butt = grip.subtract(along.multiply(full * 0.15));
        double unit = full / length;

        // Die Pixelwürfel folgen den Achsen der Textur
        Vec3d axisX = along.multiply(diagonalX).add(across.multiply(-diagonalY)).multiply(unit * 0.5);
        Vec3d axisY = along.multiply(diagonalY).add(across.multiply(diagonalX)).multiply(unit * 0.5);
        Vec3d axisZ = normal.multiply(unit * 0.5);
        float brightness = MathHelper.lerp(MoonCatchAnimation.dayAmount(time), 0.75F, 1.0F);
        VertexConsumer consumer = Mesh.solid(context.consumers());
        for (Pixel pixel : pixels) {
            Vec3d center = butt.add(along.multiply(pixel.along() * unit))
                    .add(across.multiply(pixel.across() * unit));
            Mesh.box(consumer, context.matrixStack().peek().getPositionMatrix(), center, axisX, axisY, axisZ,
                    Mesh.shade(pixel.color(), brightness));
        }
    }

    private static void readRod() {
        pixels = new ArrayList<>();
        try (InputStream stream = MinecraftClient.getInstance().getResourceManager()
                .getResource(ROD).orElseThrow().getInputStream();
             NativeImage image = NativeImage.read(stream)) {
            int buttX = 0;
            int buttY = 0;
            int tipX = 0;
            int tipY = 0;
            int lowest = Integer.MIN_VALUE;
            int highest = Integer.MIN_VALUE;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if ((image.getColor(x, y) >>> 24) < 26) {
                        continue;
                    }
                    if (y - x > lowest) {
                        lowest = y - x;
                        buttX = x;
                        buttY = y;
                    }
                    if (x - y > highest) {
                        highest = x - y;
                        tipX = x;
                        tipY = y;
                    }
                }
            }
            length = (float) Math.max(1.0, Math.hypot(tipX - buttX, tipY - buttY));
            diagonalX = (tipX - buttX) / length;
            diagonalY = (tipY - buttY) / length;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int abgr = image.getColor(x, y);
                    if ((abgr >>> 24) < 26) {
                        continue;
                    }
                    int argb = 0xFF000000 | ((abgr & 255) << 16) | (abgr & 0xFF00) | ((abgr >> 16) & 255);
                    float dx = x - buttX;
                    float dy = y - buttY;
                    pixels.add(new Pixel(dx * diagonalX + dy * diagonalY, -dx * diagonalY + dy * diagonalX, argb));
                }
            }
        } catch (Exception e) {
            // Ersatz: schlichte Holzrute mit Griff
            length = 20;
            diagonalX = 1;
            diagonalY = 0;
            for (int i = 0; i <= 20; i++) {
                pixels.add(new Pixel(i, 0, i < 6 ? 0xFF493615 : 0xFF896727));
            }
        }
    }
}
