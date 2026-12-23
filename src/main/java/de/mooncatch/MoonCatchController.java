package de.mooncatch;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.UUID;

public final class MoonCatchController {
    private enum State { IDLE, PREPARING, RUNNING }

    private static State state = State.IDLE;
    private static MoonCatchAnimation scene;
    private static ClientWorld world;
    private static int age;
    private static int waited;
    private static int settled;

    private static Vec3d target;
    private static float targetYaw;
    private static boolean teleported;
    private static Vec3d savedPosition;
    private static float savedYaw;
    private static float savedPitch;
    private static int savedSlot;
    private static int rodSlot;
    private static ItemStack replacedStack;

    private MoonCatchController() {
    }

    public static boolean isRunning() {
        return state == State.RUNNING;
    }

    public static boolean isActive() {
        return state != State.IDLE;
    }

    public static MoonCatchAnimation scene() {
        return scene;
    }

    public static float time(float tickDelta) {
        return age + (MinecraftClient.getInstance().isPaused() ? 0 : tickDelta);
    }

    public static void requestStart(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            return;
        }
        if (state != State.IDLE) {
            message(client, "Die Szene läuft bereits. Erst /mooncatch reset.");
            return;
        }
        if (client.getServer() == null) {
            message(client, "Moon Catch funktioniert nur im Einzelspieler.");
            return;
        }
        if (client.world.getRegistryKey() != World.OVERWORLD || player.hasVehicle() || player.isSpectator()) {
            message(client, "Bitte in der Oberwelt, zu Fuß und nicht im Zuschauermodus starten.");
            return;
        }

        float[] candidates = {-90, player.getYaw(), 90, 180, 0};
        target = null;
        boolean standsFine = player.isOnGround() && !player.isTouchingWater();
        if (standsFine) {
            for (float yaw : candidates) {
                if (isClear(client.world, player, player.getEyePos(), yaw)) {
                    target = player.getPos();
                    targetYaw = yaw;
                    break;
                }
            }
        }
        boolean needsTeleport = target == null;
        if (needsTeleport && !findSpot(client.world, player, candidates)) {
            message(client, "Keine freie Stelle gefunden. Bitte geh ins Freie.");
            return;
        }

        world = client.world;
        savedPosition = player.getPos();
        savedYaw = player.getYaw();
        savedPitch = player.getPitch();
        savedSlot = player.getInventory().selectedSlot;
        teleported = needsTeleport;
        waited = 0;
        settled = 0;
        age = 0;
        state = State.PREPARING;
        equipRod(player);
        CameraController.begin(client);
        if (needsTeleport) {
            teleport(client, target, targetYaw, -30);
        }
    }

    private static boolean isClear(ClientWorld world, ClientPlayerEntity player, Vec3d eye, float yaw) {
        float[] elevations = {0, 12, 20, 28, 36, 44};
        for (float elevation : elevations) {
            double length = elevation == 0 ? 3 : elevation < 18 ? 16 : 48;
            for (int offset = -12; offset <= 12; offset += 12) {
                double radians = Math.toRadians(elevation);
                Vec3d direction = MoonCatchAnimation.direction(yaw + offset)
                        .multiply(Math.cos(radians)).add(0, Math.sin(radians), 0);
                HitResult hit = world.raycast(new RaycastContext(eye, eye.add(direction.multiply(length)),
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
                if (hit.getType() != HitResult.Type.MISS) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean findSpot(ClientWorld world, ClientPlayerEntity player, float[] yaws) {
        for (int radius = 0; radius <= 64; radius += 4) {
            for (int step = 0; step < (radius == 0 ? 1 : 16); step++) {
                double angle = step * Math.PI / 8;
                int x = MathHelper.floor(player.getX() + Math.cos(angle) * radius);
                int z = MathHelper.floor(player.getZ() + Math.sin(angle) * radius);
                int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                BlockPos feet = new BlockPos(x, y, z);
                BlockState ground = world.getBlockState(feet.down());
                if (!ground.isSideSolidFullSquare(world, feet.down(), Direction.UP)
                        || !world.getBlockState(feet).getFluidState().isEmpty()
                        || !world.getBlockState(feet).getCollisionShape(world, feet).isEmpty()
                        || !world.getBlockState(feet.up()).getCollisionShape(world, feet.up()).isEmpty()) {
                    continue;
                }
                Vec3d position = new Vec3d(x + 0.5, y, z + 0.5);
                for (float yaw : yaws) {
                    if (isClear(world, player, position.add(0, 1.62, 0), yaw)) {
                        target = position;
                        targetYaw = yaw;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void teleport(MinecraftClient client, Vec3d position, float yaw, float pitch) {
        IntegratedServer server = client.getServer();
        if (server == null || client.player == null) {
            return;
        }
        UUID uuid = client.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
            if (player != null) {
                player.fallDistance = 0;
                player.teleport(player.getServerWorld(), position.x, position.y, position.z, yaw, pitch);
            }
        });
    }

    /** Die Rute existiert nur auf dem Client, das echte Inventar wird nicht verändert. */
    private static void equipRod(ClientPlayerEntity player) {
        PlayerInventory inventory = player.getInventory();
        rodSlot = -1;
        replacedStack = null;
        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getStack(slot).isOf(Items.FISHING_ROD)) {
                rodSlot = slot;
                break;
            }
        }
        if (rodSlot < 0) {
            rodSlot = inventory.selectedSlot;
            for (int slot = 0; slot < 9; slot++) {
                if (inventory.getStack(slot).isEmpty()) {
                    rodSlot = slot;
                    break;
                }
            }
            replacedStack = inventory.getStack(rodSlot).copy();
            inventory.setStack(rodSlot, new ItemStack(Items.FISHING_ROD));
        }
        inventory.selectedSlot = rodSlot;
    }

    public static void startTick(MinecraftClient client) {
        if (state == State.IDLE) {
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || client.world != world || !player.isAlive()) {
            stop(client, false);
            return;
        }
        swallowKeys(client);
        player.getInventory().selectedSlot = rodSlot;
        if (client.isPaused()) {
            return;
        }

        if (state == State.PREPARING) {
            boolean arrived = player.getPos().squaredDistanceTo(target) < 1.0;
            settled = arrived ? settled + 1 : 0;
            if (settled >= 4) {
                scene = new MoonCatchAnimation(player.getEyePos(), targetYaw);
                state = State.RUNNING;
            } else if (++waited > 100) {
                message(client, "Die Position konnte nicht vorbereitet werden.");
                stop(client, true);
                return;
            }
        } else {
            age++;
            playSounds(client);
        }
        if (state == State.RUNNING) {
            CameraController.tick(player, scene, age);
        }
    }

    private static void swallowKeys(MinecraftClient client) {
        KeyBinding[] keys = {client.options.attackKey, client.options.useKey, client.options.dropKey,
                client.options.swapHandsKey, client.options.inventoryKey, client.options.pickItemKey,
                client.options.togglePerspectiveKey};
        for (KeyBinding key : keys) {
            while (key.wasPressed()) {
                // Eingabe verwerfen
            }
        }
        for (KeyBinding key : client.options.hotbarKeys) {
            while (key.wasPressed()) {
                // Eingabe verwerfen
            }
        }
    }

    private static void playSounds(MinecraftClient client) {
        if (age == MoonCatchAnimation.CAST_RELEASE) {
            sound(client, SoundEvents.ENTITY_FISHING_BOBBER_THROW, 0.8F);
        } else if (age == MoonCatchAnimation.ATTACH) {
            sound(client, SoundEvents.ENTITY_FISHING_BOBBER_SPLASH, 0.7F);
            sound(client, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6F);
        } else if (age >= MoonCatchAnimation.REEL_START && age < MoonCatchAnimation.REEL_END && age % 8 == 6) {
            sound(client, SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE, 1.0F);
        }
    }

    private static void sound(MinecraftClient client, SoundEvent event, float pitch) {
        client.getSoundManager().play(PositionedSoundInstance.master(event, pitch, 1.0F));
    }

    public static void stop(MinecraftClient client, boolean restorePosition) {
        if (state == State.IDLE) {
            return;
        }
        state = State.IDLE;
        ClientPlayerEntity player = client.player;
        CameraController.end(client);
        if (player != null) {
            PlayerInventory inventory = player.getInventory();
            if (replacedStack != null && client.world == world && inventory.getStack(rodSlot).isOf(Items.FISHING_ROD)) {
                inventory.setStack(rodSlot, replacedStack);
            }
            inventory.selectedSlot = savedSlot;
            if (restorePosition && client.world == world && player.isAlive()) {
                player.setYaw(savedYaw);
                player.setPitch(savedPitch);
                if (teleported) {
                    teleport(client, savedPosition, savedYaw, savedPitch);
                }
            }
        }
        scene = null;
        world = null;
        replacedStack = null;
        PlayerAnimationController.clear();
        MoonRenderer.clear();
    }

    private static void message(MinecraftClient client, String text) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal(text), false);
        }
    }
}
