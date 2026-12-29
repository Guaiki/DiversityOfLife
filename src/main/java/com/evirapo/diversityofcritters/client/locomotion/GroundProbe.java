package com.evirapo.diversityofcritters.client.locomotion;

public final class GroundProbe {

    public static final float CELL = 0.25f;
    public static final float SUPPORT_SHARE = 0.3f;

    static final int MAX_CELLS_PER_AXIS = 8;
    static final int MAX_CELLS = MAX_CELLS_PER_AXIS * MAX_CELLS_PER_AXIS;

    private GroundProbe() {
    }

    public static final class Reading {
        public double height;
        public double mainX;
        public double mainZ;

        final double[] heights = new double[MAX_CELLS];
        final double[] areas = new double[MAX_CELLS];
        final int[] order = new int[MAX_CELLS];
    }

    public static void sample(SurfaceQuery surface, double footX, double footY, double footZ, float bodyYawDeg,
                              float minX, float maxX, float minZ, float maxZ, Reading out) {
        final double yaw = Math.toRadians(bodyYawDeg);
        final double cos = Math.cos(yaw);
        final double sin = Math.sin(yaw);

        double lowX = Double.MAX_VALUE;
        double highX = -Double.MAX_VALUE;
        double lowZ = Double.MAX_VALUE;
        double highZ = -Double.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            final float mx = (corner & 1) == 0 ? minX : maxX;
            final float mz = (corner & 2) == 0 ? minZ : maxZ;
            final double wx = footX + mx * cos + mz * sin;
            final double wz = footZ + mx * sin - mz * cos;
            lowX = Math.min(lowX, wx);
            highX = Math.max(highX, wx);
            lowZ = Math.min(lowZ, wz);
            highZ = Math.max(highZ, wz);
        }

        final int firstCellX = (int) Math.floor(lowX / CELL);
        final int firstCellZ = (int) Math.floor(lowZ / CELL);
        final int lastCellX = Math.min((int) Math.floor(highX / CELL), firstCellX + MAX_CELLS_PER_AXIS - 1);
        final int lastCellZ = Math.min((int) Math.floor(highZ / CELL), firstCellZ + MAX_CELLS_PER_AXIS - 1);

        int count = 0;
        double largest = -1.0;
        double total = 0.0;
        for (int cx = firstCellX; cx <= lastCellX; cx++) {
            final double fromX = Math.max(lowX, cx * CELL);
            final double toX = Math.min(highX, (cx + 1) * CELL);
            for (int cz = firstCellZ; cz <= lastCellZ; cz++) {
                final double fromZ = Math.max(lowZ, cz * CELL);
                final double toZ = Math.min(highZ, (cz + 1) * CELL);

                final double area = Math.max(toX - fromX, 0.0) * Math.max(toZ - fromZ, 0.0);
                final double sampleX = (fromX + toX) * 0.5;
                final double sampleZ = (fromZ + toZ) * 0.5;

                out.heights[count] = surface.surfaceY(sampleX, sampleZ, footY);
                out.areas[count] = area;
                total += area;
                if (area > largest) {
                    largest = area;
                    out.mainX = sampleX;
                    out.mainZ = sampleZ;
                }
                count++;
            }
        }

        out.height = supportHeight(out, count, total);
    }

    private static double supportHeight(Reading out, int count, double total) {
        if (total <= 0.0) {
            double highest = out.heights[0];
            for (int i = 1; i < count; i++) {
                highest = Math.max(highest, out.heights[i]);
            }
            return highest;
        }

        final int[] order = out.order;
        for (int i = 0; i < count; i++) {
            order[i] = i;
        }
        for (int i = 1; i < count; i++) {
            final int current = order[i];
            final double h = out.heights[current];
            int j = i - 1;
            while (j >= 0 && out.heights[order[j]] < h) {
                order[j + 1] = order[j];
                j--;
            }
            order[j + 1] = current;
        }

        final double slice = SUPPORT_SHARE * total;
        double taken = 0.0;
        double sum = 0.0;
        for (int k = 0; k < count && taken < slice; k++) {
            final int i = order[k];
            final double share = Math.min(out.areas[i], slice - taken);
            sum += share * out.heights[i];
            taken += share;
        }
        return sum / taken;
    }
}
