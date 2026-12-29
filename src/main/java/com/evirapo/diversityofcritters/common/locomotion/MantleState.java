package com.evirapo.diversityofcritters.common.locomotion;

import net.minecraft.core.Direction;

public final class MantleState {

    public int lipX;
    public int lipBlockY;
    public int lipZ;
    public double lipY;
    public Direction facing = Direction.SOUTH;
    public double startY;
    public long startTick;
    public float timeScale = 1.0f;
    public boolean fromClimb;

    public MantleState set(int lipX, int lipBlockY, int lipZ, double lipY, Direction facing, double startY, long startTick) {
        this.lipX = lipX;
        this.lipBlockY = lipBlockY;
        this.lipZ = lipZ;
        this.lipY = lipY;
        this.facing = facing;
        this.startY = startY;
        this.startTick = startTick;
        this.timeScale = 1.0f;
        this.fromClimb = false;
        return this;
    }

    public double elapsed(double gameTime) {
        return (gameTime - this.startTick) * this.timeScale;
    }

    public double wallCoord() {
        return switch (this.facing) {
            case EAST -> this.lipX;
            case WEST -> this.lipX + 1.0;
            case NORTH -> this.lipZ + 1.0;
            default -> this.lipZ;
        };
    }

    public double pastFace(double x, double z) {
        return this.facing.getStepX() != 0
                ? this.facing.getStepX() * (x - this.wallCoord())
                : this.facing.getStepZ() * (z - this.wallCoord());
    }
}
