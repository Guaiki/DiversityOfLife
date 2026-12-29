package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Set;

public class CritterNavigation extends WallClimberNavigation {

    protected final DiverseCritter critter;

    private PathFinder checkPathFinder;

    public CritterNavigation(Mob mob, Level level) {
        super(mob, level);
        this.critter = (DiverseCritter) mob;
    }

    @Override
    public void tick() {
        if (this.isDone()) {
            ++this.tick;
            if (this.hasDelayedRecomputation) {
                this.recomputePath();
            }
            return;
        }
        super.tick();
    }

    @Override
    protected PathFinder createPathFinder(int pMaxVisitedNodes) {
        this.nodeEvaluator = new CritterNodeEvaluator(this.mob instanceof DiverseCritter c && c.canClimb());
        this.nodeEvaluator.setCanPassDoors(true);
        this.checkPathFinder = new PathFinder(this.nodeEvaluator, pMaxVisitedNodes);
        return this.checkPathFinder;
    }

    public boolean canPathNow() {
        return this.canUpdatePath();
    }

    public @Nullable Path findPathWithin(BlockPos target, int accuracy, float range) {
        if (!this.canUpdatePath() || this.mob.getY() < this.level.getMinBuildHeight()) return null;
        BlockPos self = this.mob.blockPosition();
        if (!this.level.hasChunk(target.getX() >> 4, target.getZ() >> 4)) return null;
        if (!this.level.hasChunk(self.getX() >> 4, self.getZ() >> 4)) return null;

        int r = (int) (range + 8);
        PathNavigationRegion region = new PathNavigationRegion(this.level, self.offset(-r, -r, -r), self.offset(r, r, r));
        return this.checkPathFinder.findPath(region, this.mob, ImmutableSet.of(target), range, accuracy, 1.0F);
    }

    public @Nullable Path createPathWithin(BlockPos target, int accuracy, float range) {
        this.stop();
        return this.createPath(ImmutableSet.of(target), 8, false, accuracy, range);
    }

    @Override
    protected Path createPath(Set<BlockPos> pTargets, int pRegionOffset,
                              boolean pOffsetUpward, int pAccuracy, float pFollowRange) {
        for (BlockPos target : pTargets) {
            if (!this.level.hasChunk(target.getX() >> 4, target.getZ() >> 4)) return null;
        }
        BlockPos self = this.mob.blockPosition();
        if (!this.level.hasChunk(self.getX() >> 4, self.getZ() >> 4)) return null;
        return super.createPath(pTargets, pRegionOffset, pOffsetUpward, pAccuracy, pFollowRange);
    }

    @Override
    protected boolean canUpdatePath() {
        return this.critter.isClimbing()
                || this.mob.onGround()
                || this.isInLiquid()
                || this.mob.isPassenger();
    }

    @Override
    protected double getGroundY(Vec3 pVec) {
        if (this.critter.isClimbing()) return pVec.y;
        return super.getGroundY(pVec);
    }

    @Override
    protected Vec3 getTempMobPos() {
        if (this.critter.isClimbing()) return this.mob.position();
        return super.getTempMobPos();
    }
}
