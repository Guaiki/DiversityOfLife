package com.evirapo.diversityofcritters.common.locomotion;

import net.minecraft.core.Direction;

public final class LedgeSample {

    public enum Reason {
        NONE,
        NO_WALL,
        STEPPED,
        TOO_HIGH,
        NO_HEADROOM,
        HAZARD
    }

    public boolean found;
    public Reason reason = Reason.NO_WALL;

    public Direction facing = Direction.SOUTH;
    public double wallCoord;
    public double lipY;
    public double topY;
    public double lipHeight;
    public double headroom;
    public boolean continuesUp;
    public float confidence;
    public int lipX;
    public int lipBlockY;
    public int lipZ;

    final double[] span = new double[3];
    final LedgeSampler.BlockWorld blocks = new LedgeSampler.BlockWorld();

    public boolean hasWall() {
        return this.lipHeight > 0.0;
    }

    void clear() {
        this.found = false;
        this.reason = Reason.NO_WALL;
        this.wallCoord = 0.0;
        this.lipY = 0.0;
        this.topY = 0.0;
        this.lipHeight = 0.0;
        this.headroom = 0.0;
        this.continuesUp = false;
        this.confidence = 0.0f;
        this.lipX = 0;
        this.lipBlockY = 0;
        this.lipZ = 0;
    }
}
