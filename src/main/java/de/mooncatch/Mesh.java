package de.mooncatch;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Selbstleuchtende Vertexfarben-Geometrie. */
public final class Mesh {
    private static final int LIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;

    private Mesh() {
    }

    public static VertexConsumer solid(VertexConsumerProvider consumers) {
        return consumers.getBuffer(RenderLayer.getText(MoonCatchMod.id("textures/white.png")));
    }

    public static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3d p, int color, float u, float v) {
        consumer.vertex(matrix, (float) p.x, (float) p.y, (float) p.z).color(color).texture(u, v).light(LIGHT);
    }

    /** Viereck, das von der Seite "outward" aus sichtbar ist, unabhängig von der Reihenfolge. */
    public static void quad(VertexConsumer consumer, Matrix4f matrix, Vec3d a, Vec3d b, Vec3d c, Vec3d d,
                            Vec3d outward, int color) {
        if (b.subtract(a).crossProduct(d.subtract(a)).dotProduct(outward) < 0) {
            Vec3d swap = b;
            b = d;
            d = swap;
        }
        vertex(consumer, matrix, a, color, 0, 0);
        vertex(consumer, matrix, b, color, 0, 1);
        vertex(consumer, matrix, c, color, 1, 1);
        vertex(consumer, matrix, d, color, 1, 0);
    }

    /** Quader aus Mittelpunkt und drei halben Kantenvektoren. */
    public static void box(VertexConsumer consumer, Matrix4f matrix, Vec3d center, Vec3d x, Vec3d y, Vec3d z,
                           int color) {
        face(consumer, matrix, center, x, y, z, shade(color, 0.82F));
        face(consumer, matrix, center, x.negate(), y, z, shade(color, 0.72F));
        face(consumer, matrix, center, y, x, z, shade(color, 1.0F));
        face(consumer, matrix, center, y.negate(), x, z, shade(color, 0.65F));
        face(consumer, matrix, center, z, x, y, shade(color, 0.93F));
        face(consumer, matrix, center, z.negate(), x, y, shade(color, 0.78F));
    }

    private static void face(VertexConsumer consumer, Matrix4f matrix, Vec3d center, Vec3d normal,
                             Vec3d s, Vec3d t, int color) {
        Vec3d c = center.add(normal);
        quad(consumer, matrix, c.subtract(s).subtract(t), c.add(s).subtract(t), c.add(s).add(t),
                c.subtract(s).add(t), normal, color);
    }

    public static int shade(int color, float factor) {
        int r = Math.min(255, (int) (((color >> 16) & 255) * factor));
        int g = Math.min(255, (int) (((color >> 8) & 255) * factor));
        int b = Math.min(255, (int) ((color & 255) * factor));
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
}
