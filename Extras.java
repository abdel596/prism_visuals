package com.abdel.prism.render;

import com.abdel.prism.config.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Крылья, спутники, аура, следы, эффекты килла и следы снарядов. */
public final class Extras {
    private static final double TAU = Math.PI * 2;

    private static final class Mark {
        final Vec3d pos;
        final int life;
        int age;
        Mark(Vec3d pos, int life) { this.pos = pos; this.life = life; }
    }

    private static final List<Mark> KILLS = new ArrayList<>();
    private static final List<Mark> STEPS = new ArrayList<>();
    private static final List<Mark> WAVES = new ArrayList<>();
    private static final Map<Integer, Deque<Vec3d>> PROJECTILES = new HashMap<>();
    private static Object world;
    private static boolean wasOnGround = true, leftFoot;
    private static double fallSpeed, walked;

    public static void kill(Vec3d pos) {
        com.abdel.prism.feature.Sounds.kill();
        com.abdel.prism.hud.FunHud.onKill();
        if (Config.KILL.enabled) KILLS.add(new Mark(pos, KillFx.TICKS));
    }

    /** Показ эффекта из гардероба: без звука килла и конфетти. */
    public static void preview(Vec3d pos) {
        KILLS.clear();
        KILLS.add(new Mark(pos, KillFx.TICKS));
    }

    /** Непрозрачные обломки и дым рисуются своими проходами. */
    public static void killSolid(Solid solid, float delta) {
        for (Mark m : KILLS) KillFx.solid(solid, Config.KILL.idx(0), m.pos, (m.age + delta) / 20.0);
    }

    public static void killSmoke(Mesh mesh, float delta) {
        for (Mark m : KILLS) KillFx.smoke(mesh, Config.KILL.idx(0), m.pos, (m.age + delta) / 20.0);
    }

    public static void tick(MinecraftClient client) {
        if (client.world != world) {
            world = client.world;
            KILLS.clear(); STEPS.clear(); WAVES.clear(); PROJECTILES.clear();
        }
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.isPaused()) return;

        KILLS.removeIf(m -> ++m.age >= m.life);
        STEPS.removeIf(m -> ++m.age >= m.life);
        WAVES.removeIf(m -> ++m.age >= m.life);

        boolean onGround = player.isOnGround();
        if (Config.LANDING.enabled && onGround && !wasOnGround && fallSpeed < -0.55) {
            WAVES.add(new Mark(player.getPos().add(0, 0.03, 0), 22));
        }
        fallSpeed = player.getVelocity().y;
        wasOnGround = onGround;

        if (Config.STEPS.enabled && onGround) {
            walked += Math.hypot(player.getX() - player.prevX, player.getZ() - player.prevZ);
            if (walked > 0.9) {
                walked = 0;
                leftFoot = !leftFoot;
                double yaw = Math.toRadians(player.getYaw());
                double side = leftFoot ? 0.18 : -0.18;
                STEPS.add(new Mark(player.getPos().add(Math.cos(yaw) * side, 0.02, Math.sin(yaw) * side), 60));
            }
        }

        if (!Config.PROJECTILES.enabled) { PROJECTILES.clear(); return; }
        Map<Integer, Deque<Vec3d>> alive = new HashMap<>();
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof ProjectileEntity)) continue;
            Deque<Vec3d> path = PROJECTILES.getOrDefault(entity.getId(), new ArrayDeque<>());
            if (entity.squaredDistanceTo(entity.prevX, entity.prevY, entity.prevZ) > 0.01) path.addFirst(entity.getPos());
            else path.pollLast();
            while (path.size() > Config.PROJECTILES.idx(0)) path.pollLast();
            alive.put(entity.getId(), path);
        }
        PROJECTILES.clear();
        PROJECTILES.putAll(alive);
    }

    public static void render(Mesh mesh, MinecraftClient client, float delta, double time, boolean firstPerson) {
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        for (Mark m : KILLS) KillFx.glow(mesh, Config.KILL.idx(0), m.pos, (m.age + delta) / 20.0);

        for (Mark m : WAVES) {
            float k = Math.min(1f, (m.age + delta) / m.life);
            for (int i = 0; i < 3; i++) {
                double r = 3.0 * k * (1 - i * 0.22);
                mesh.ring(m.pos.add(0, i * 0.02, 0), r, r * 0.25, 40, (1 - k) * (1 - i * 0.25f));
            }
        }

        for (Mark m : STEPS) {
            float a = 1 - (m.age + delta) / m.life;
            mesh.ring(m.pos, 0.14, 0.14, 14, a);
        }

        for (Deque<Vec3d> path : PROJECTILES.values()) {
            Vec3d prev = null;
            int i = 0, n = path.size();
            for (Vec3d p : path) {
                float a = 1 - i / (float) n;
                int rgb = Colors.theme(i * 0.03f);
                if (prev != null) mesh.line(prev, p, 0.09 * a, Colors.alpha(rgb, a), Colors.alpha(rgb, a * 0.7f));
                if (i == 0) mesh.glow(p, 0.3, rgb, 0.6f);
                prev = p;
                i++;
            }
        }

        if (player.isInvisible()) return;
        Vec3d feet = player.getLerpedPos(delta);

        // аура и спутники низко или в стороне, поэтому видны и от первого лица
        if (Config.AURA.enabled) {
            for (int i = 0; i < 28; i++) {
                double life = (time * 0.45 + i * 0.173) % 1.0;
                double a = i * 2.399 + time * 0.7;
                Vec3d p = feet.add(Math.cos(a) * 0.65, life * 1.9, Math.sin(a) * 0.65);
                float alpha = (float) Math.sin(life * Math.PI) * (firstPerson ? 0.35f : 0.8f);
                mesh.glow(p, 0.09, Colors.theme(i * 0.05f), alpha);
            }
        }
        if (Config.SATELLITES.enabled) {
            int count = Config.SATELLITES.idx(0);
            for (int i = 0; i < count; i++) {
                double a = time * 1.3 + TAU * i / count;
                Vec3d p = feet.add(Math.cos(a) * 1.15, 0.9 + Math.sin(time * 2 + i) * 0.35, Math.sin(a) * 1.15);
                int rgb = Colors.theme(i / (float) count);
                mesh.glow(p, 0.25, rgb, 0.5f);
                mesh.crystal(p, 0.06, 0.12, time * 3, rgb, 0.9f);
            }
        }
    }
}
