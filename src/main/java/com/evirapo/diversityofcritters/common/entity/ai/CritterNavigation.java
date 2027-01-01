package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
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

    private static final int STALL_TICKS = 40;
    private static final int AVOID_TICKS = 200;
    private static final double PROGRESS = 0.05D;

    private PathFinder checkPathFinder;

    private @Nullable BlockPos watchedNode;
    private double closestToNode;
    private int stalledTicks;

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
        this.watchProgress();
    }

    @Override
    public boolean moveTo(double x, double y, double z, double speed) {
        Path exact = this.createPath(x, y, z, 0);
        return this.moveTo(exact != null && exact.canReach() ? exact : this.createPath(x, y, z, 1), speed);
    }

    private void watchProgress() {
        if (this.isDone() || this.critter.isMantling()) return;
        BlockPos next = this.path.getNextNodePos();
        double distance = Vec3.atBottomCenterOf(next).distanceTo(this.mob.position());
        if (!next.equals(this.watchedNode) || distance < this.closestToNode - PROGRESS) {
            this.watchedNode = next;
            this.closestToNode = distance;
            this.stalledTicks = 0;
            return;
        }
        if (++this.stalledTicks < STALL_TICKS) return;

        this.watchedNode = null;
        ((CritterNodeEvaluator) this.nodeEvaluator).avoid(next, this.level.getGameTime() + AVOID_TICKS);
        BlockPos target = this.getTargetPos();
        this.stop();
        this.timeLastRecompute = this.level.getGameTime() - 21L;
        if (target != null && this.canUpdatePath()) {
            this.recomputePath();
            if (this.path != null && !this.path.canReach()) this.stop();
        }
    }

    @Override
    protected void followThePath() {
        Vec3 position = this.getTempMobPos();
        float width = this.mob.getBbWidth();
        this.maxDistanceToWaypoint = width > 0.75F ? width / 2.0F : 0.75F - width / 2.0F;
        BlockPos next = this.path.getNextNodePos();
        double dx = Math.abs(this.mob.getX() - (next.getX() + 0.5D));
        double dy = Math.abs(this.mob.getY() - next.getY());
        double dz = Math.abs(this.mob.getZ() - (next.getZ() + 0.5D));
        boolean reached = dx < this.maxDistanceToWaypoint && dz < this.maxDistanceToWaypoint && dy < 1.0D;
        if (reached || this.leftStartBehind(next, dy)
                || this.canCutCorner(this.path.getNextNode().type) && this.isPastNextNode(position)) {
            this.path.advance();
        }
        this.doStuckDetection(position);
    }

    private boolean leftStartBehind(BlockPos next, double dy) {
        return this.path.getNextNodeIndex() == 0 && dy >= 1.0D
                && Mth.floor(this.mob.getX()) == next.getX() && Mth.floor(this.mob.getZ()) == next.getZ();
    }

    private boolean isPastNextNode(Vec3 position) {
        int index = this.path.getNextNodeIndex();
        if (index + 1 >= this.path.getNodeCount()) return false;
        Vec3 next = Vec3.atBottomCenterOf(this.path.getNextNodePos());
        if (!position.closerThan(next, 2.0D)) return false;
        Vec3 toNext = next.subtract(position);
        Vec3 toFollowing = Vec3.atBottomCenterOf(this.path.getNodePos(index + 1)).subtract(position);
        if (toFollowing.lengthSqr() >= toNext.lengthSqr() && toNext.lengthSqr() >= 0.5D) return false;
        return toFollowing.normalize().dot(toNext.normalize()) < 0.0D;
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
