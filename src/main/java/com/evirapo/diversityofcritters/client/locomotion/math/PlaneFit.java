package com.evirapo.diversityofcritters.client.locomotion.math;

public final class PlaneFit {

    public static final float LEVEL_BIAS = 0.02f;

    private PlaneFit() {
    }

    public static final class Plane {
        public float slopeX;
        public float slopeZ;
        public float height;

        void set(float slopeX, float slopeZ, float height) {
            this.slopeX = slopeX;
            this.slopeZ = slopeZ;
            this.height = height;
        }
    }

    public static void fit(float[] xs, float[] zs, float[] ys, float[] weights, int count, Plane out) {
        float total = 0.0f;
        float meanX = 0.0f;
        float meanZ = 0.0f;
        float meanY = 0.0f;
        for (int i = 0; i < count; i++) {
            final float w = weights[i];
            if (w > 0.0f) {
                total += w;
                meanX += w * xs[i];
                meanZ += w * zs[i];
                meanY += w * ys[i];
            }
        }
        if (total <= 0.0f) {
            out.set(0.0f, 0.0f, 0.0f);
            return;
        }
        meanX /= total;
        meanZ /= total;
        meanY /= total;

        float cxx = 0.0f;
        float cxz = 0.0f;
        float czz = 0.0f;
        float cxy = 0.0f;
        float czy = 0.0f;
        for (int i = 0; i < count; i++) {
            final float w = weights[i];
            if (w <= 0.0f) {
                continue;
            }
            final float dx = xs[i] - meanX;
            final float dz = zs[i] - meanZ;
            final float dy = ys[i] - meanY;
            cxx += w * dx * dx;
            cxz += w * dx * dz;
            czz += w * dz * dz;
            cxy += w * dx * dy;
            czy += w * dz * dy;
        }

        final float ridge = LEVEL_BIAS * footprintSpread(xs, zs, count);
        final float m00 = cxx + ridge;
        final float m11 = czz + ridge;
        final float det = m00 * m11 - cxz * cxz;
        final float scale = Math.max(m00, m11);

        if (scale <= 0.0f || det <= 1.0e-6f * scale * scale) {
            out.set(0.0f, 0.0f, meanY);
            return;
        }

        final float slopeX = (m11 * cxy - cxz * czy) / det;
        final float slopeZ = (m00 * czy - cxz * cxy) / det;
        out.set(slopeX, slopeZ, meanY - slopeX * meanX - slopeZ * meanZ);
    }

    private static float footprintSpread(float[] xs, float[] zs, int count) {
        if (count <= 0) {
            return 0.0f;
        }
        float cx = 0.0f;
        float cz = 0.0f;
        for (int i = 0; i < count; i++) {
            cx += xs[i];
            cz += zs[i];
        }
        cx /= count;
        cz /= count;

        float sum = 0.0f;
        for (int i = 0; i < count; i++) {
            final float dx = xs[i] - cx;
            final float dz = zs[i] - cz;
            sum += dx * dx + dz * dz;
        }
        return sum / count;
    }
}
