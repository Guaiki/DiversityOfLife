package com.evirapo.diversityofcritters.common.entity.ai;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.misc.tags.DoCTags;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

public class CritterNodeEvaluator extends WalkNodeEvaluator {

    private static final float CLIMB_COST_MALUS = 0.5F;

    private final boolean climbs;
    private final Long2LongOpenHashMap avoidedUntil = new Long2LongOpenHashMap();

    public CritterNodeEvaluator(boolean climbs) {
        this.climbs = climbs;
    }

    public void avoid(BlockPos pos, long untilTick) {
        this.avoidedUntil.put(pos.asLong(), untilTick);
    }

    @Override
    public void prepare(PathNavigationRegion pLevel, Mob pMob) {
        super.prepare(pLevel, pMob);
        long now = pMob.level().getGameTime();
        this.avoidedUntil.values().removeIf(tick -> tick <= now);
    }

    @Override
    public int getNeighbors(Node[] pOutputArray, Node pNode) {
        boolean newborn = this.mob instanceof DiverseCritter critter && critter.isNewborn();
        int count = super.getNeighbors(pOutputArray, pNode);
        if (this.climbs && !newborn) count = this.addClimbNeighbors(pOutputArray, pNode, count);

        double floor = newborn ? this.getFloorLevel(pNode.asBlockPos()) : 0.0D;
        int kept = 0;
        for (int i = 0; i < count; i++) {
            Node node = pOutputArray[i];
            BlockPos pos = node.asBlockPos();
            if (this.avoidedUntil.containsKey(pos.asLong())) continue;
            if (newborn && this.getFloorLevel(pos) - floor > this.mob.maxUpStep()) continue;
            pOutputArray[kept++] = node;
        }
        return kept;
    }

    private int addClimbNeighbors(Node[] pOutputArray, Node pNode, int count) {

        BlockPos here = new BlockPos(pNode.x, pNode.y, pNode.z);

        if (hasAdjacentClimbable(here) && isOpenSpace(here.above())) {
            Node upNode = getNode(pNode.x, pNode.y + 1, pNode.z);
            if (!upNode.closed) {
                upNode.type = BlockPathTypes.WALKABLE;
                upNode.costMalus = CLIMB_COST_MALUS;
                if (count < pOutputArray.length) {
                    pOutputArray[count++] = upNode;
                }
            }
        }

        if (hasAdjacentClimbable(here) && isOpenSpace(here.below())
                && hasAdjacentClimbable(here.below())) {
            Node downNode = getNode(pNode.x, pNode.y - 1, pNode.z);
            if (!downNode.closed) {
                downNode.type = BlockPathTypes.WALKABLE;
                downNode.costMalus = CLIMB_COST_MALUS;
                if (count < pOutputArray.length) {
                    pOutputArray[count++] = downNode;
                }
            }
        }

        if (isClimbable(here.below()) && !hasAdjacentClimbable(here)) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int faceX = pNode.x + dir.getStepX();
                int faceZ = pNode.z + dir.getStepZ();
                BlockPos facePos      = new BlockPos(faceX, pNode.y - 1, faceZ);
                BlockPos aboveFacePos = new BlockPos(faceX, pNode.y,     faceZ);
                if (!isOpenSpace(facePos) || !isOpenSpace(aboveFacePos)) continue;
                Node stepNode = getNode(faceX, pNode.y - 1, faceZ);
                if (!stepNode.closed) {
                    stepNode.type = BlockPathTypes.WALKABLE;
                    stepNode.costMalus = CLIMB_COST_MALUS;
                    if (count < pOutputArray.length) {
                        pOutputArray[count++] = stepNode;
                    }
                }
            }
        }

        return count;
    }

    private boolean hasAdjacentClimbable(BlockPos pos) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (isClimbable(pos.relative(dir))) return true;
        }
        return false;
    }

    private boolean isClimbable(BlockPos pos) {
        return this.level.getBlockState(pos).is(DoCTags.Blocks.CIVET_CLIMBABLE);
    }

    private boolean isOpenSpace(BlockPos pos) {
        net.minecraft.world.level.block.state.BlockState state = this.level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) return false;
        return state.isAir() || !state.isSolid();
    }
}
