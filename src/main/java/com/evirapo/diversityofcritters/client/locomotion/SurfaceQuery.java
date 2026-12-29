package com.evirapo.diversityofcritters.client.locomotion;

@FunctionalInterface
public interface SurfaceQuery {

    double surfaceY(double x, double z, double footY);
}
