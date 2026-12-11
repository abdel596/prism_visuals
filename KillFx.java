package com.abdel.prism.render;

import net.minecraft.util.math.Vec3d;

/**
 * Эффекты килла. Всё считается из возраста эффекта, состояния частиц нет.
 * Три прохода: solid (обломки), smoke (обычное смешивание), glow (свет).
 */
public final class KillFx {
    public static final int TICKS = 55;
    private static final double TAU = Math.PI * 2;

    /** Постоянное случайное число 0..1 для частицы i. */
    private static double rnd(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7) * 43758.5453;
        return v - Math.floor(v);
    }

    private static Vec3d sphere(int i, int salt) {
        double y = rnd(i, salt) * 2 - 1, a = rnd(i, salt + 1) * TAU, r = Math.sqrt(1 - y * y);
        return new Vec3d(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    private static float clamp(double v) { return (float) Math.max(0, Math.min(1, v)); }

    public static void solid(Solid s, int type, Vec3d pos, double t) {
        if (type != 1 || t > 2.2) return;
        Vec3d center = pos.add(0, 0.9, 0);
        for (int i = 0; i < 26; i++) {
            Vec3d v = sphere(i, 3).multiply(3 + rnd(i, 5) * 3);
            Vec3d at = center.add(v.x * t, Math.abs(v.y) * t - 7 * t * t, v.z * t);
            if (at.y < pos.y) at = new Vec3d(at.x, pos.y + 0.04, at.z);
            double size = 0.04 + rnd(i, 7) * 0.05;
            float spin = (float) (t * 8 + i);
            s.box(at, new Vec3d(size, 0, 0).rotateY(spin), new Vec3d(0, size, 0).rotateX(spin).rotateY(spin),
                    new Vec3d(0, 0, size).rotateX(spin).rotateY(spin), i % 3 == 0 ? 0x5A4636 : 0x2E2A27);
        }
    }

    public static void smoke(Mesh mesh, int type, Vec3d pos, double t) {
        if (type != 1 && type != 3) return;
        int puffs = type == 1 ? 28 : 12;
        Vec3d base = pos.add(0, type == 1 ? 0.8 : 0.2, 0);
        for (int i = 0; i < puffs; i++) {
            double age = t - rnd(i, 11) * 0.35;
            if (age <= 0) continue;
            Vec3d dir = sphere(i, 13);
            double spread = (type == 1 ? 1.5 : 0.7) * (1 - Math.exp(-age * 3));
            Vec3d at = base.add(dir.x * spread, dir.y * spread * 0.5 + age * (0.5 + rnd(i, 15) * 0.5), dir.z * spread);
            float alpha = clamp(age * 4) * clamp(1 - age / 2.4) * 0.65f;
            mesh.glow(at, 0.35 + age * 0.45, Colors.mix(0x1E1C1B, 0x77726E, (float) rnd(i, 17)), alpha);
        }
        // след гари на земле
        for (int i = 0; i < 6; i++) {
            double a = TAU * i / 6;
            mesh.glow(pos.add(Math.cos(a) * 0.35, 0.05, Math.sin(a) * 0.35), 0.6, 0x0A0806, 0.5f * clamp(1 - t / 2.7));
        }
    }

    public static void glow(Mesh mesh, int type, Vec3d pos, double t) {
        switch (type) {
            case 0 -> beam(mesh, pos, t);
            case 1 -> explosion(mesh, pos, t);
            case 2 -> soul(mesh, pos, t);
            case 3 -> lightning(mesh, pos, t);
            case 4 -> fireworks(mesh, pos, t);
            case 5 -> blackHole(mesh, pos, t);
            default -> hearts(mesh, pos, t);
        }
    }

    private static void beam(Mesh mesh, Vec3d pos, double t) {
        float a = clamp(1 - t / 2.0) * clamp(t * 8);
        for (int i = 0; i < 4; i++) {
            mesh.line(pos, pos.add(0, 40, 0), 0.12 + i * i * 0.18,
                    Colors.alpha(i == 0 ? 0xFFFFFF : Colors.theme(i * 0.1f), a / (i + 1)), Colors.alpha(Colors.theme(0), 0));
        }
        for (int i = 0; i < 40; i++) {
            double h = (rnd(i, 21) * 6 + t * 4) % 6, a2 = rnd(i, 22) * TAU + t * 2;
            mesh.glow(pos.add(Math.cos(a2) * 0.7, h, Math.sin(a2) * 0.7), 0.09, Colors.theme((float) rnd(i, 23)), a);
        }
        mesh.ring(pos.add(0, 0.05, 0), Math.min(4, t * 6), 0.8, 48, clamp(1 - t));
    }

    private static void explosion(Mesh mesh, Vec3d pos, double t) {
        Vec3d center = pos.add(0, 0.9, 0);
        mesh.glow(center, 4.5, 0xFFF2C0, clamp(1 - t * 7));
        // огненные клубы: белый, жёлтый, оранжевый, тёмно-красный
        for (int i = 0; i < 40; i++) {
            double life = t / (0.45 + rnd(i, 31) * 0.5);
            if (life >= 1) continue;
            Vec3d at = center.add(sphere(i, 32).multiply((0.4 + rnd(i, 34) * 1.5) * (1 - Math.exp(-t * 7))));
            int rgb = life < 0.25 ? Colors.mix(0xFFFFE0, 0xFFC030, (float) (life * 4))
                    : Colors.mix(0xFFC030, 0x8A1500, clamp((life - 0.25) * 1.4));
            mesh.glow(at, 0.35 + life * 0.55, rgb, (float) (1 - life) * 0.85f);
        }
        for (int i = 0; i < 50; i++) {
            if (t > 1.1) break;
            Vec3d v = sphere(i, 36).multiply(5 + rnd(i, 38) * 5);
            Vec3d now = center.add(v.x * t, v.y * t - 6 * t * t, v.z * t);
            double back = Math.max(0, t - 0.04);
            Vec3d before = center.add(v.x * back, v.y * back - 6 * back * back, v.z * back);
            float a = clamp(1 - t / 1.1);
            mesh.line(now, before, 0.035, Colors.alpha(0xFFE9A0, a), Colors.alpha(0xFF6A00, 0));
        }
        if (t < 0.5) mesh.ring(pos.add(0, 0.1, 0), t * 11, 1.2, 56, clamp(1 - t * 2));
    }

    /** Полупрозрачный силуэт игрока поднимается вверх. */
    private static void soul(Mesh mesh, Vec3d pos, double t) {
        float a = clamp(t * 3) * clamp((2.7 - t) / 1.2);
        double lift = t * t * 0.45 + t * 0.2;
        Vec3d base = pos.add(Math.sin(t * 3) * 0.12, lift, 0);
        double[][] body = {{0, 1.62, 0.28}, {0, 1.25, 0.3}, {0, 0.95, 0.28}, {-0.36, 1.2, 0.15}, {0.36, 1.2, 0.15},
                {-0.44, 0.95, 0.12}, {0.44, 0.95, 0.12}, {-0.14, 0.6, 0.17}, {0.14, 0.6, 0.17}, {-0.14, 0.3, 0.13}, {0.14, 0.3, 0.13}};
        for (double[] part : body) {
            Vec3d at = base.add(part[0], part[1], 0);
            mesh.glow(at, part[2] * 1.5, 0x8FD8FF, a * 0.55f);
            mesh.glow(at, part[2] * 0.7, 0xFFFFFF, a * 0.4f);
        }
        for (int i = 0; i < 30; i++) {
            double life = (rnd(i, 41) + t) % 1.0;
            mesh.glow(pos.add((rnd(i, 42) - 0.5) * 0.8, lift - life * 1.2 + 0.6, (rnd(i, 43) - 0.5) * 0.8), 0.05,
                    0xBFEAFF, a * (float) (1 - life));
        }
    }

    private static void bolt(Mesh mesh, Vec3d from, Vec3d to, int steps, double jitter, int seed, double width, float alpha) {
        Vec3d prev = from;
        for (int i = 1; i <= steps; i++) {
            Vec3d next = from.lerp(to, i / (double) steps);
            if (i < steps) next = next.add((rnd(seed + i, 51) - 0.5) * jitter, (rnd(seed + i, 52) - 0.5) * jitter * 0.4,
                    (rnd(seed + i, 53) - 0.5) * jitter);
            mesh.line(prev, next, width, Colors.alpha(0xFFFFFF, alpha), Colors.alpha(0xFFFFFF, alpha));
            mesh.line(prev, next, width * 5, Colors.alpha(0x7A9CFF, alpha * 0.35f), Colors.alpha(0x7A9CFF, alpha * 0.35f));
            if (width > 0.08 && i % 4 == 0 && i < steps) {
                bolt(mesh, next, next.add((rnd(seed + i, 54) - 0.5) * 5, -2 - rnd(seed + i, 55) * 2, (rnd(seed + i, 56) - 0.5) * 5),
                        6, 0.7, seed + i * 17, width * 0.35, alpha * 0.7f);
            }
            prev = next;
        }
    }

    private static void lightning(Mesh mesh, Vec3d pos, double t) {
        // два разряда подряд, как у настоящей молнии
        float a = t < 0.18 ? 1 : t < 0.26 ? 0 : clamp(1 - (t - 0.26) / 0.35);
        if (a <= 0) return;
        bolt(mesh, pos.add(1.5, 26, -1), pos, 18, 1.5, t < 0.2 ? 100 : 400, 0.13, a);
        mesh.glow(pos.add(0, 0.4, 0), 3.5, 0xBFD0FF, a);
        mesh.ring(pos.add(0, 0.06, 0), 1 + t * 5, 0.7, 40, a * 0.7f);
    }

    private static void fireworks(Mesh mesh, Vec3d pos, double t) {
        int[] colors = {0xFF4560, 0x38E08A, 0x4DA6FF, 0xFFD23F};
        for (int burst = 0; burst < 4; burst++) {
            double start = burst * 0.35;
            Vec3d center = pos.add((rnd(burst, 61) - 0.5) * 4, 3.5 + rnd(burst, 62) * 2, (rnd(burst, 63) - 0.5) * 4);
            double local = t - start - 0.3;
            if (local < 0) {
                double rise = clamp((t - start) / 0.3);
                if (t > start) {
                    Vec3d head = pos.lerp(center, rise);
                    mesh.line(head, pos.lerp(center, Math.max(0, rise - 0.25)), 0.06,
                            Colors.alpha(0xFFE6A0, 1), Colors.alpha(0xFF8000, 0));
                }
                continue;
            }
            if (local > 1.4) continue;
            float a = clamp(1 - local / 1.4);
            mesh.glow(center, 2.2, colors[burst], clamp(1 - local * 5));
            for (int i = 0; i < 60; i++) {
                Vec3d v = sphere(i + burst * 100, 64).multiply(4.5);
                double drag = 1 - Math.exp(-local * 2.5), before = 1 - Math.exp(-Math.max(0, local - 0.09) * 2.5);
                Vec3d now = center.add(v.multiply(drag / 2.5 * 1.6)).add(0, -local * local * 0.9, 0);
                Vec3d old = center.add(v.multiply(before / 2.5 * 1.6)).add(0, -Math.pow(Math.max(0, local - 0.09), 2) * 0.9, 0);
                float flicker = local > 0.8 && (i + (int) (t * 20)) % 3 == 0 ? 0.2f : 1f;
                mesh.line(now, old, 0.045, Colors.alpha(colors[burst], a * flicker), Colors.alpha(colors[burst], 0));
                mesh.glow(now, 0.07, 0xFFFFFF, a * flicker * 0.7f);
            }
        }
    }

    private static void blackHole(Mesh mesh, Vec3d pos, double t) {
        Vec3d center = pos.add(0, 1.2, 0);
        float a = clamp(t * 4) * clamp((2.7 - t) / 0.7);
        for (int i = 0; i < 220; i++) {
            double d = 0.45 + ((rnd(i, 71) * 2.4 - t * 0.9) % 2.4 + 2.4) % 2.4;
            double angle = rnd(i, 72) * TAU + t * 5 / d;
            Vec3d p = center.add(Math.cos(angle) * d, (rnd(i, 73) - 0.5) * 0.12 + Math.cos(angle) * d * 0.18, Math.sin(angle) * d);
            mesh.glow(p, 0.08, Colors.mix(0xFFF2C0, 0xFF4A10, clamp((d - 0.45) / 2)), a * 0.9f);
        }
        for (int i = 0; i < 40; i++) {
            mesh.glow(mesh.billboard(center, 0.46, TAU * i / 40), 0.13, 0xFFD890, a * 0.8f);
        }
    }

    private static void hearts(Mesh mesh, Vec3d pos, double t) {
        for (int i = 0; i < 16; i++) {
            double life = t - rnd(i, 81) * 0.8;
            if (life < 0 || life > 1.8) continue;
            Vec3d at = pos.add((rnd(i, 82) - 0.5) * 1.6 + Math.sin(life * 5 + i) * 0.12, 0.4 + life * 1.6,
                    (rnd(i, 83) - 0.5) * 1.6);
            float a = clamp(life * 5) * clamp((1.8 - life) / 0.6);
            int col = Colors.alpha(i % 2 == 0 ? 0xFF2E63 : 0xFF7AA8, a);
            Vec3d prev = null;
            for (int s = 0; s <= 16; s++) {
                double u = TAU * s / 16;
                double x = 16 * Math.pow(Math.sin(u), 3);
                double y = 13 * Math.cos(u) - 5 * Math.cos(2 * u) - 2 * Math.cos(3 * u) - Math.cos(4 * u);
                Vec3d next = mesh.billboard(at, Math.hypot(x, y) * 0.011, Math.atan2(y, x));
                if (prev != null) mesh.tri(at, prev, next, col, col, col);
                prev = next;
            }
        }
    }
}
