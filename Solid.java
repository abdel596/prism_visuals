package com.abdel.prism.render;

import net.minecraft.util.math.Vec3d;

/** Непрозрачные объёмные фигуры с простым освещением. */
public final class Solid {
    private static final Vec3d SUN = new Vec3d(0.42, 0.82, 0.38).normalize();
    private final Mesh mesh;
    private final float world;

    /** @param world освещённость места, 0..1 */
    public Solid(Mesh mesh, float world) {
        this.mesh = mesh;
        this.world = world;
    }

    private int shade(int rgb, double diffuse) {
        float k = (float) (0.48 + 0.62 * Math.max(0, diffuse)) * world;
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * k));
        int g = Math.min(255, (int) (((rgb >> 8) & 255) * k));
        int b = Math.min(255, (int) ((rgb & 255) * k));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Двусторонний треугольник. */
    public void tri(Vec3d a, Vec3d b, Vec3d c, int rgb) {
        Vec3d n = b.subtract(a).crossProduct(c.subtract(a)).normalize();
        int col = shade(rgb, Math.abs(n.dotProduct(SUN)));
        mesh.tri(a, b, c, col, col, col);
    }

    public void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb) {
        tri(a, b, c, rgb);
        tri(a, c, d, rgb);
    }

    /** Трубка вдоль пути с переменным радиусом и цветом, с гладкими тенями. */
    public void tube(Vec3d[] path, double[] radius, int[] colors, int sides) {
        Vec3d[][] points = new Vec3d[path.length][sides];
        int[][] shaded = new int[path.length][sides];
        for (int i = 0; i < path.length; i++) {
            Vec3d axis = path[Math.min(path.length - 1, i + 1)].subtract(path[Math.max(0, i - 1)]).normalize();
            Vec3d u = axis.crossProduct(new Vec3d(0.31, 0.2, 0.93)).normalize();
            Vec3d v = axis.crossProduct(u);
            for (int s = 0; s < sides; s++) {
                double a = Math.PI * 2 * s / sides;
                Vec3d n = u.multiply(Math.cos(a)).add(v.multiply(Math.sin(a)));
                points[i][s] = path[i].add(n.multiply(radius[i]));
                shaded[i][s] = shade(colors[i], n.dotProduct(SUN));
            }
        }
        for (int i = 0; i + 1 < path.length; i++) {
            for (int s = 0; s < sides; s++) {
                int t = (s + 1) % sides;
                mesh.quad(points[i][s], points[i][t], points[i + 1][t], points[i + 1][s],
                        shaded[i][s], shaded[i][t], shaded[i + 1][t], shaded[i + 1][s]);
            }
        }
    }

    /** Параллелепипед: x, y, z это половины сторон как векторы. */
    public void box(Vec3d c, Vec3d x, Vec3d y, Vec3d z, int rgb) {
        Vec3d[] v = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            v[i] = c.add(x.multiply((i & 1) == 0 ? -1 : 1)).add(y.multiply((i & 2) == 0 ? -1 : 1))
                    .add(z.multiply((i & 4) == 0 ? -1 : 1));
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int[] f : faces) quad(v[f[0]], v[f[1]], v[f[2]], v[f[3]], rgb);
    }
}
