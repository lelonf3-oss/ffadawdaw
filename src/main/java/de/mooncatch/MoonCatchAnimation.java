package de.mooncatch;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Alle Bewegungen als Funktionen der Szenenzeit in Ticks. */
public final class MoonCatchAnimation {
    public static final int CAST_RELEASE = 38;
    public static final int ATTACH = 52;
    public static final int REEL_START = 70;
    public static final int REEL_END = 115;
    public static final float MOON_RADIUS = 2.4F;

    private static final long NIGHT = 15000L;
    private static final long DAY = 30000L; // 6000 am Folgetag

    public final Vec3d eye;
    public final Vec3d forward;
    public final Vec3d right;
    public final float yaw;

    public MoonCatchAnimation(Vec3d eye, float yaw) {
        this.eye = eye;
        this.yaw = yaw;
        this.forward = direction(yaw);
        this.right = new Vec3d(-forward.z, 0, forward.x);
    }

    public static Vec3d direction(float yaw) {
        double radians = Math.toRadians(yaw);
        return new Vec3d(-Math.sin(radians), 0, Math.cos(radians));
    }

    /** 0..1 mit weichem Anfang und Ende. */
    public static float smooth(float time, float from, float to) {
        float x = MathHelper.clamp((time - from) / (to - from), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    public static float dayAmount(float time) {
        return smooth(time, 80, 105);
    }

    public static long timeOfDay(float time) {
        return NIGHT + (long) ((DAY - NIGHT) * dayAmount(time));
    }

    public float cameraPitch(float time) {
        float pitch = MathHelper.lerp(smooth(time, REEL_START, REEL_END), -30.0F, -12.0F);
        if (time > ATTACH && time < ATTACH + 10) {
            pitch += MathHelper.sin(time * 2.5F) * 0.5F * (1.0F - (time - ATTACH) / 10.0F);
        }
        return pitch;
    }

    public Vec3d moonPosition(float time) {
        float reel = smooth(time, REEL_START, REEL_END);
        reel += MathHelper.sin(time * 1.1F) * 0.012F * MathHelper.sin(reel * MathHelper.PI);
        double elevation = Math.toRadians(MathHelper.lerp(reel, 38.0F, 27.0F));
        double distance = MathHelper.lerp(reel, 44.0F, 11.0F);
        Vec3d position = eye.add(forward.multiply(Math.cos(elevation) * distance))
                .add(0, Math.sin(elevation) * distance, 0);
        if (time > ATTACH && time < REEL_START) {
            float decay = 1.0F - (time - ATTACH) / (REEL_START - ATTACH);
            position = position.add(right.multiply(MathHelper.sin(time * 2.4F) * 0.9 * decay))
                    .add(0, MathHelper.sin(time * 3.1F) * 0.6 * decay, 0);
        }
        return position;
    }

    /** Punkt auf der sichtbaren Mondoberfläche, in dem der Haken steckt. */
    public Vec3d hookNormal(float time) {
        return eye.subtract(moonPosition(time)).normalize().add(0, -0.45, 0).normalize();
    }

    public Vec3d hookAnchor(float time) {
        return moonPosition(time).add(hookNormal(time).multiply(MOON_RADIUS + 0.03));
    }

    /** Neigung der Rute in Grad, positiv = nach hinten zum Spieler. */
    public float rodAngle(float time) {
        if (time < 30) {
            return 0;
        }
        if (time < CAST_RELEASE - 1) {
            return 55.0F * smooth(time, 30, CAST_RELEASE - 1);
        }
        if (time < 43) {
            return MathHelper.lerp(smooth(time, CAST_RELEASE - 1, 43), 55.0F, -32.0F);
        }
        if (time < REEL_START) {
            float angle = MathHelper.lerp(smooth(time, 43, ATTACH), -32.0F, -8.0F);
            if (time > ATTACH) {
                angle -= MathHelper.sin(time * 1.8F) * 7.0F * (1.0F - (time - ATTACH) / 18.0F);
            }
            return angle;
        }
        float pull = MathHelper.lerp(smooth(time, REEL_START, REEL_START + 10), -8.0F, 28.0F);
        pull = MathHelper.lerp(smooth(time, REEL_END - 5, REEL_END + 8), pull, -12.0F);
        if (time < REEL_END) {
            pull += MathHelper.sin(time * 1.1F) * 5.0F;
        }
        return pull;
    }
}
