package com.example.aimassist;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class AimAssistMod implements ClientModInitializer {

    private static final double RANGE = 4.5;
    private static final float FOV = 120f;
    private static final float ROTATION_SPEED = 2500f; // degrees per second
    private static final boolean TARGET_PLAYERS = true;
    private static final boolean TARGET_MOBS = true;

    private static boolean enabled = false;
    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aimassist.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                KeyBinding.Category.create(Identifier.of("aimassist", "main"))
        ));
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient mc) {
        while (toggleKey.wasPressed()) {
            enabled = !enabled; // silent toggle
        }

        if (!enabled || mc.player == null || mc.world == null) return;
        if (mc.currentScreen != null) return;

        PlayerEntity self = mc.player;
        Entity target = findTarget(mc, self);
        if (target == null) return;

        Vec3d eyes = self.getEyePos();
        Vec3d aim = target.getBoundingBox().getCenter();
        double dx = aim.x - eyes.x;
        double dy = aim.y - eyes.y;
        double dz = aim.z - eyes.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float wantYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float wantPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

        float dYaw = MathHelper.wrapDegrees(wantYaw - self.getYaw());
        float dPitch = wantPitch - self.getPitch();

        float maxStep = ROTATION_SPEED / 20f;
        float stepYaw = MathHelper.clamp(dYaw, -maxStep, maxStep);
        float stepPitch = MathHelper.clamp(dPitch, -maxStep, maxStep);

        self.setYaw(self.getYaw() + stepYaw);
        self.setPitch(MathHelper.clamp(self.getPitch() + stepPitch, -90f, 90f));
    }

    private Entity findTarget(MinecraftClient mc, PlayerEntity self) {
        Entity best = null;
        float bestAngle = Float.MAX_VALUE;
        Vec3d eyes = self.getEyePos();

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity living)) continue;
            if (e == self || !living.isAlive() || living.isSpectator()) continue;
            if (e instanceof PlayerEntity && !TARGET_PLAYERS) continue;
            if (!(e instanceof PlayerEntity) && !TARGET_MOBS) continue;
            if (self.distanceTo(e) > RANGE) continue;
            if (!self.canSee(e)) continue;

            Vec3d aim = e.getBoundingBox().getCenter();
            double dx = aim.x - eyes.x;
            double dy = aim.y - eyes.y;
            double dz = aim.z - eyes.z;
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));

            float diffYaw = Math.abs(MathHelper.wrapDegrees(yaw - self.getYaw()));
            float diffPitch = Math.abs(pitch - self.getPitch());
            float angle = (float) Math.sqrt(diffYaw * diffYaw + diffPitch * diffPitch);

            if (angle > FOV) continue;
            if (angle < bestAngle) {
                bestAngle = angle;
                best = e;
            }
        }
        return best;
    }
												  }
