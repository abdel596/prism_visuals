package com.abdel.prism.render;

import com.abdel.prism.config.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Косметика на своём персонаже: объёмные модели с тенями. Видна только тебе. */
public final class Cosmetics {
    private static final double TAU = Math.PI * 2;
    private static final int GOLD = 0xF2C14E, BONE = 0xE8DCC0, DARK = 0x2A2420, BLACK = 0x17171B;

    /** Положение персонажа в этом кадре. */
    private record Pose(Vec3d feet, Vec3d neck, float body, float head, float pitch, double k, boolean sneak) {
        /** Точка относительно тела: x вбок, y вверх, z вперёд. */
        Vec3d body(double x, double y, double z) {
            return feet.add(rotate(x, y, z, body, 0).multiply(k));
        }
        /** Точка относительно головы, начало в основании шеи. */
        Vec3d head(double x, double y, double z) {
            return neck.add(rotate(x, y, z, head, pitch).multiply(k));
        }
        Vec3d headAxis(double x, double y, double z) { return rotate(x, y, z, head, pitch).multiply(k); }
        Vec3d bodyAxis(double x, double y, double z) { return rotate(x, y, z, body, 0).multiply(k); }
    }

    private static Vec3d rotate(double x, double y, double z, float yaw, float pitch) {
        return new Vec3d(x, y, z).rotateX((float) Math.toRadians(-pitch)).rotateY((float) Math.toRadians(-yaw));
    }

    private static Pose pose(ClientPlayerEntity player, float delta) {
        Vec3d feet = player.getLerpedPos(delta);
        double k = ModelFx.heightScale();
        boolean sneak = player.isInSneakingPose();
        return new Pose(feet, feet.add(0, (sneak ? 1.17 : 1.41) * k, 0),
                MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw),
                MathHelper.lerpAngleDegrees(delta, player.prevHeadYaw, player.headYaw),
                MathHelper.lerp(delta, player.prevPitch, player.getPitch()), k, sneak);
    }

    /** Непрозрачный проход. */
    public static void solid(Solid s, MinecraftClient client, float delta, double time, boolean firstPerson) {
        ClientPlayerEntity player = client.player;
        if (player == null || player.isInvisible() || firstPerson) return;
        Pose p = pose(player, delta);
        double speed = Math.min(1.0, Math.hypot(player.getX() - player.prevX, player.getZ() - player.prevZ) * 4);

        if (Config.HAT.enabled) strawHat(s, p);
        if (Config.CROWN.enabled) crown(s, p);
        if (Config.HALO.enabled) halo(s, p, time);
        if (Config.HORNS.enabled) horns(s, p);
        if (Config.EARS.enabled) ears(s, p);
        if (Config.GLASSES.enabled) glasses(s, p);
        if (Config.HEADPHONES.enabled) headphones(s, p);
        if (Config.SCARF.enabled) scarf(s, p, time, speed);
        if (Config.CAPE.enabled) cape(s, p, time, speed);
        if (Config.BACKPACK.enabled) backpack(s, p);
        if (Config.WINGS.enabled) wings(s, p, time);
        if (Config.TAIL.enabled) tail(s, p, time);
    }

    private static void strawHat(Solid s, Pose p) {
        double r = Config.HAT.get(0);
        Vec3d tip = p.head(0, 0.50 + r * 0.5, 0);
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            double a = TAU * i / segments, b = TAU * (i + 1) / segments;
            Vec3d e1 = p.head(Math.cos(a) * r, 0.44, Math.sin(a) * r);
            Vec3d e2 = p.head(Math.cos(b) * r, 0.44, Math.sin(b) * r);
            s.tri(tip, e1, e2, i % 2 == 0 ? 0xD9B46A : 0xC79F55);
        }
        for (double ring : new double[]{0.45, 0.72, 1.0}) {
            ringTube(s, p, 0.44 + r * 0.5 * (1 - ring) + 0.005, r * ring, 0.012, ring == 1.0 ? 0x8A6A34 : 0xA8823F);
        }
    }

    /** Кольцо вокруг головы на высоте y. */
    private static void ringTube(Solid s, Pose p, double y, double radius, double thickness, int rgb) {
        int n = 32;
        Vec3d[] path = new Vec3d[n + 2];
        double[] radii = new double[n + 2];
        int[] colors = new int[n + 2];
        for (int i = 0; i < n + 2; i++) {
            double a = TAU * i / n;
            path[i] = p.head(Math.cos(a) * radius, y, Math.sin(a) * radius);
            radii[i] = thickness * p.k();
            colors[i] = rgb;
        }
        s.tube(path, radii, colors, 6);
    }

    private static void crown(Solid s, Pose p) {
        int spikes = 8;
        double r = 0.25;
        for (int i = 0; i < spikes; i++) {
            double a = TAU * i / spikes, b = TAU * (i + 1) / spikes, m = (a + b) / 2;
            Vec3d low1 = p.head(Math.cos(a) * r, 0.45, Math.sin(a) * r), low2 = p.head(Math.cos(b) * r, 0.45, Math.sin(b) * r);
            Vec3d up1 = p.head(Math.cos(a) * r, 0.55, Math.sin(a) * r), up2 = p.head(Math.cos(b) * r, 0.55, Math.sin(b) * r);
            Vec3d peak = p.head(Math.cos(m) * r, 0.68, Math.sin(m) * r);
            s.quad(low1, low2, up2, up1, GOLD);
            s.tri(up1, up2, peak, GOLD);
            Vec3d gem = p.head(Math.cos(m) * (r + 0.012), 0.50, Math.sin(m) * (r + 0.012));
            s.box(gem, p.headAxis(0.018, 0, 0), p.headAxis(0, 0.022, 0), p.headAxis(0, 0, 0.018),
                    i % 2 == 0 ? 0xD6203A : 0x2457D6);
        }
        ringTube(s, p, 0.45, r, 0.016, 0xC8962C);
    }

    private static void halo(Solid s, Pose p, double time) {
        ringTube(s, p, 0.68 + Math.sin(time * 2) * 0.02, 0.24, 0.028, 0xFFD966);
    }

    private static void horns(Solid s, Pose p) {
        double size = Config.HORNS.get(0);
        int n = 12;
        for (int side = -1; side <= 1; side += 2) {
            Vec3d[] path = new Vec3d[n];
            double[] radii = new double[n];
            int[] colors = new int[n];
            for (int i = 0; i < n; i++) {
                double t = i / (n - 1.0);
                path[i] = p.head(side * (0.15 + 0.17 * Math.sin(t * 1.8) * size), 0.44 + 0.26 * t * size,
                        0.07 + 0.16 * t * t * size);
                // кольцевые наросты, как на настоящем роге
                radii[i] = (0.06 * (1 - t) + 0.006) * (i % 2 == 0 ? 1.12 : 0.95) * size * p.k();
                colors[i] = Colors.mix(DARK, BONE, (float) t);
            }
            s.tube(path, radii, colors, 8);
        }
    }

    private static void ears(Solid s, Pose p) {
        for (int side = -1; side <= 1; side += 2) {
            Vec3d a = p.head(side * 0.07, 0.46, 0.03), b = p.head(side * 0.25, 0.44, 0.03);
            Vec3d back = p.head(side * 0.17, 0.45, -0.07), tip = p.head(side * 0.22, 0.68, 0);
            s.tri(a, back, tip, 0x6B4A35);
            s.tri(back, b, tip, 0x5C3E2C);
            s.tri(a, b, tip, 0x7A5540);
            Vec3d forward = p.headAxis(0, 0, 0.006);
            s.tri(p.head(side * 0.11, 0.47, 0.03).add(forward), p.head(side * 0.22, 0.46, 0.03).add(forward),
                    p.head(side * 0.205, 0.62, 0.012).add(forward), 0xE59AA0);
        }
    }

    private static void glasses(Solid s, Pose p) {
        for (int side = -1; side <= 1; side += 2) {
            int n = 20;
            Vec3d[] path = new Vec3d[n + 2];
            double[] radii = new double[n + 2];
            int[] colors = new int[n + 2];
            for (int i = 0; i < n + 2; i++) {
                double a = TAU * i / n;
                path[i] = p.head(side * 0.115 + Math.cos(a) * 0.085, 0.22 + Math.sin(a) * 0.062, 0.268);
                radii[i] = 0.012 * p.k();
                colors[i] = BLACK;
            }
            s.tube(path, radii, colors, 6);
            Vec3d center = p.head(side * 0.115, 0.22, 0.262);
            for (int i = 0; i < n; i++) s.tri(center, path[i], path[i + 1], 0x25303F);
            s.tri(p.head(side * 0.15, 0.255, 0.27), p.head(side * 0.12, 0.255, 0.27),
                    p.head(side * 0.155, 0.23, 0.27), 0x9FB6CC);
            temple(s, p, p.head(side * 0.2, 0.235, 0.265), p.head(side * 0.255, 0.235, 0.22), p.head(side * 0.258, 0.22, -0.02));
        }
        temple(s, p, p.head(-0.032, 0.235, 0.27), p.head(0, 0.25, 0.275), p.head(0.032, 0.235, 0.27));
    }

    private static void temple(Solid s, Pose p, Vec3d a, Vec3d b, Vec3d c) {
        double r = 0.01 * p.k();
        s.tube(new Vec3d[]{a, b, c}, new double[]{r, r, r}, new int[]{BLACK, BLACK, BLACK}, 6);
    }

    private static void headphones(Solid s, Pose p) {
        int n = 16;
        Vec3d[] path = new Vec3d[n];
        double[] radii = new double[n];
        int[] colors = new int[n];
        for (int i = 0; i < n; i++) {
            double a = Math.PI * i / (n - 1);
            path[i] = p.head(Math.cos(a) * 0.29, 0.23 + Math.sin(a) * 0.28, 0);
            radii[i] = 0.025 * p.k();
            colors[i] = 0x25252C;
        }
        s.tube(path, radii, colors, 8);
        for (int side = -1; side <= 1; side += 2) {
            Vec3d[] cup = {p.head(side * 0.24, 0.22, 0), p.head(side * 0.29, 0.22, 0), p.head(side * 0.34, 0.22, 0),
                    p.head(side * 0.345, 0.22, 0)};
            double k = p.k();
            s.tube(cup, new double[]{0.09 * k, 0.11 * k, 0.085 * k, 0.001 * k},
                    new int[]{BLACK, 0x2E2E38, Colors.theme(0), Colors.theme(0)}, 14);
        }
    }

    private static void scarf(Solid s, Pose p, double time, double speed) {
        int n = 24;
        Vec3d[] path = new Vec3d[n + 2];
        double[] radii = new double[n + 2];
        int[] colors = new int[n + 2];
        for (int i = 0; i < n + 2; i++) {
            double a = TAU * i / n;
            path[i] = p.body(Math.cos(a) * 0.22, (p.sneak() ? 1.14 : 1.38), Math.sin(a) * 0.17);
            radii[i] = 0.055 * p.k();
            colors[i] = (i / 2) % 2 == 0 ? 0xB3202E : 0xE9E3D5;
        }
        s.tube(path, radii, colors, 8);
        double top = p.sneak() ? 1.12 : 1.36;
        Vec3d prevL = null, prevR = null;
        for (int i = 0; i <= 10; i++) {
            double t = i / 10.0;
            double wave = Math.sin(time * 4 - t * 5) * 0.04 * t * (0.3 + speed);
            double y = top - t * 0.6 * (1 - 0.7 * speed), z = 0.18 + wave - t * speed * 0.75;
            Vec3d l = p.body(0.04, y, z), r = p.body(0.18, y, z);
            if (prevL != null) s.quad(prevL, prevR, r, l, (i / 2) % 2 == 0 ? 0xB3202E : 0xE9E3D5);
            prevL = l;
            prevR = r;
        }
    }

    private static void cape(Solid s, Pose p, double time, double speed) {
        double top = p.sneak() ? 1.15 : 1.40, length = 1.0 * Config.CAPE.get(0);
        int rows = 14, cols = 10;
        Vec3d[][] grid = new Vec3d[rows + 1][cols + 1];
        for (int row = 0; row <= rows; row++) {
            double t = row / (double) rows;
            for (int col = 0; col <= cols; col++) {
                double u = col / (double) cols - 0.5;
                // складки ткани и колыхание при беге
                double fold = Math.sin(u * 18) * 0.022 * t;
                double wave = Math.sin(time * (2.5 + speed * 7) - t * 5 + u * 2) * 0.05 * t * (0.35 + speed);
                grid[row][col] = p.body(u * (0.5 + 0.16 * t), top - t * length * (1 - 0.4 * speed),
                        -0.16 - t * (0.1 + 0.6 * speed) + wave + fold - (p.sneak() ? 0.18 * (1 - t) : 0));
            }
        }
        int cloth = Colors.mix(Colors.theme(0), 0x101018, 0.45f);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                boolean trim = row == rows - 1 || col == 0 || col == cols - 1;
                s.quad(grid[row][col], grid[row][col + 1], grid[row + 1][col + 1], grid[row + 1][col], trim ? GOLD : cloth);
            }
        }
    }

    private static void backpack(Solid s, Pose p) {
        double y = p.sneak() ? 0.88 : 1.08;
        double back = p.sneak() ? -0.38 : -0.26;
        s.box(p.body(0, y, back), p.bodyAxis(0.2, 0, 0), p.bodyAxis(0, 0.26, 0), p.bodyAxis(0, 0, 0.11), 0x7A5230);
        s.box(p.body(0, y + 0.2, back - 0.015), p.bodyAxis(0.215, 0, 0), p.bodyAxis(0, 0.075, 0), p.bodyAxis(0, 0, 0.125), 0x5E3D22);
        s.box(p.body(0, y - 0.1, back - 0.13), p.bodyAxis(0.14, 0, 0), p.bodyAxis(0, 0.1, 0), p.bodyAxis(0, 0, 0.035), 0x8C6038);
        s.box(p.body(0, y + 0.13, back - 0.145), p.bodyAxis(0.025, 0, 0), p.bodyAxis(0, 0.035, 0), p.bodyAxis(0, 0, 0.008), GOLD);
        for (int side = -1; side <= 1; side += 2) {
            s.box(p.body(side * 0.15, y + 0.12, 0.14), p.bodyAxis(0.03, 0, 0), p.bodyAxis(0, 0.2, 0), p.bodyAxis(0, 0, 0.012), 0x3F2916);
        }
    }

    /** Крылья из отдельных перьев в два ряда. */
    private static void wings(Solid s, Pose p, double time) {
        double size = Config.WINGS.get(0);
        double flap = 0.5 + 0.28 * Math.sin(time * 3 * Config.WINGS.get(1));
        double rootY = p.sneak() ? 1.05 : 1.27;
        for (int side = -1; side <= 1; side += 2) {
            for (int layer = 0; layer < 2; layer++) {
                int feathers = layer == 0 ? 11 : 8;
                for (int i = 0; i < feathers; i++) {
                    double t = i / (feathers - 1.0);
                    double out = (0.08 + t * (layer == 0 ? 0.85 : 0.62)) * size;
                    double up = (Math.sin(t * 2.4) * 0.42) * size;
                    double z = -0.17 - layer * 0.025 - Math.sin(flap) * out;
                    double x = side * Math.cos(flap) * out;
                    double length = (layer == 0 ? 0.35 + 0.45 * t : 0.2 + 0.22 * t) * size;
                    double tilt = 0.15 + 0.75 * t;
                    Vec3d root = p.body(x, rootY + up, z);
                    Vec3d end = p.body(x + side * Math.sin(tilt) * length * 0.8, rootY + up - Math.cos(tilt) * length, z - 0.03);
                    Vec3d mid = root.lerp(end, 0.55);
                    Vec3d across = p.bodyAxis(side * Math.cos(tilt) * 0.055 * size, Math.sin(tilt) * 0.055 * size, 0);
                    int rgb = layer == 0 ? Colors.mix(0xF4F4F8, 0xBFC3D4, (float) t) : 0xFFFFFF;
                    s.quad(root, mid.add(across), end, mid.subtract(across), rgb);
                    s.tri(root, end, mid, 0xC9C9D2);
                }
            }
        }
    }

    private static void tail(Solid s, Pose p, double time) {
        int n = 18;
        Vec3d[] path = new Vec3d[n];
        double[] radii = new double[n];
        int[] colors = new int[n];
        for (int i = 0; i < n; i++) {
            double t = i / (n - 1.0);
            path[i] = p.body(Math.sin(time * 2.5 - t * 3) * 0.24 * t, 0.75 - 0.42 * Math.sin(t * Math.PI) + 0.36 * t * t,
                    -0.13 - 0.8 * t);
            radii[i] = (0.05 + 0.085 * Math.sin(Math.PI * Math.pow(t, 0.8))) * (t > 0.95 ? 0.3 : 1) * p.k();
            colors[i] = t > 0.75 ? 0xF3EEE4 : Colors.mix(0xB5561E, 0xE07A2C, (float) t);
        }
        s.tube(path, radii, colors, 10);
    }

    /** Светящиеся части, идут в аддитивный проход. */
    public static void glow(Mesh mesh, MinecraftClient client, float delta, double time, boolean firstPerson) {
        ClientPlayerEntity player = client.player;
        if (player == null || player.isInvisible()) return;
        Pose p = pose(player, delta);

        if (Config.HALO.enabled && !firstPerson) {
            for (int i = 0; i < 16; i++) {
                double a = TAU * i / 16;
                mesh.glow(p.head(Math.cos(a) * 0.24, 0.68 + Math.sin(time * 2) * 0.02, Math.sin(a) * 0.24), 0.08, 0xFFC940, 0.35f);
            }
        }
        if (Config.PET.enabled) pet(mesh, p, time);
        if (Config.WEAPONSIZE.enabled && Config.WEAPONSIZE.idx(1) == 1 && !player.getMainHandStack().isEmpty() && !firstPerson) {
            Vec3d hand = p.body(-0.4, 0.8, 0.35);
            for (int i = 0; i < 6; i++) {
                double a = time * 4 + TAU * i / 6;
                mesh.glow(hand.add(Math.cos(a) * 0.2, Math.sin(a * 1.7) * 0.2, Math.sin(a) * 0.2), 0.07, Colors.theme(i / 6f), 0.9f);
            }
        }
        if (Config.WEAPONTRAIL.enabled) weaponTrail(mesh, player, p, delta);
    }

    private static void pet(Mesh mesh, Pose p, double time) {
        Vec3d at = p.body(0.85, 1.55 + Math.sin(time * 2.4) * 0.12, -0.3);
        int rgb = Colors.theme(0.2f);
        mesh.glow(at, 0.4, rgb, 0.35f);
        switch (Config.PET.idx(0)) {
            case 0 -> mesh.crystal(at, 0.13, 0.22, time * 2, rgb, 1f);
            case 1 -> mesh.cube(at, 0.13, (float) (time * 1.5), (float) time, rgb, 1f);
            case 2 -> mesh.star(at, 0.2, time * 1.5, rgb, 1f);
            default -> {
                mesh.glow(at, 0.22, 0xFFFFFF, 0.9f);
                for (int i = 1; i < 10; i++) {
                    mesh.glow(at.add(Math.sin(time * 5 - i * 0.6) * 0.05, -i * 0.045, 0), 0.18 * (1 - i / 10.0), rgb, 0.6f);
                }
            }
        }
    }

    private static void weaponTrail(Mesh mesh, ClientPlayerEntity player, Pose p, float delta) {
        float swing = player.getHandSwingProgress(delta);
        if (swing <= 0.01f || player.getMainHandStack().isEmpty()) return;
        double size = Config.WEAPONTRAIL.get(0);
        Vec3d prevIn = null, prevOut = null;
        for (int i = 0; i <= 18; i++) {
            double t = i / 18.0 * Math.min(1.0, swing * 1.4);
            double a = -1.3 + t * 2.6, y = 1.45 - t * 0.7;
            Vec3d in = p.body(Math.sin(a) * 0.75 * size, y, Math.cos(a) * 0.75 * size);
            Vec3d out = p.body(Math.sin(a) * 1.4 * size, y + 0.1, Math.cos(a) * 1.4 * size);
            if (prevIn != null) {
                float alpha = i / 18f * (1 - swing * 0.6f);
                int rgb = Colors.theme(i * 0.03f);
                mesh.quad(prevIn, prevOut, out, in, Colors.alpha(rgb, 0), Colors.alpha(rgb, alpha),
                        Colors.alpha(rgb, alpha), Colors.alpha(rgb, 0));
                mesh.line(prevOut, out, 0.03, Colors.alpha(0xFFFFFF, alpha), Colors.alpha(0xFFFFFF, alpha));
            }
            prevIn = in;
            prevOut = out;
        }
    }
}
