package com.evirapo.diversityofcritters.common.entity.util;

import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.IDiggingCritter;
import com.evirapo.diversityofcritters.common.entity.custom.base.IScratchingCritter;
import net.minecraft.core.BlockPos;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CritterClaims {

    private CritterClaims() {
    }

    public static Set<BlockPos> digClaims(DiverseCritter seeker, double radius) {
        Set<BlockPos> claimed = null;
        for (DiverseCritter other : nearby(seeker, radius)) {
            if (!(other instanceof IDiggingCritter digger)) continue;
            BlockPos pos = digger.getDigTarget();
            if (pos == null) continue;
            if (claimed == null) claimed = new HashSet<>();
            claimed.add(pos);
        }
        return claimed == null ? Set.of() : claimed;
    }

    public static Set<BlockPos> scratchClaims(DiverseCritter seeker, double radius) {
        Set<BlockPos> claimed = null;
        for (DiverseCritter other : nearby(seeker, radius)) {
            if (!(other instanceof IScratchingCritter scratcher)) continue;
            BlockPos pos = scratcher.getScratchTarget();
            if (pos == null) continue;
            if (claimed == null) claimed = new HashSet<>();
            claimed.add(pos);
        }
        return claimed == null ? Set.of() : claimed;
    }

    private static List<DiverseCritter> nearby(DiverseCritter seeker, double radius) {
        return seeker.level().getEntitiesOfClass(
                DiverseCritter.class,
                seeker.getBoundingBox().inflate(radius),
                other -> other != seeker && other.isAlive());
    }
}
