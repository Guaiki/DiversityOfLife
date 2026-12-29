package com.evirapo.diversityofcritters.common.locomotion;

public interface ILocomotionSubject {

    boolean isLocomotionSuspended();

    default boolean readMantle(MantleState out) {
        return false;
    }
}
