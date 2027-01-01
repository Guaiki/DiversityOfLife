package com.evirapo.diversityofcritters.common.command;

import com.evirapo.diversityofcritters.common.entity.ai.mantle.MantleController;
import com.evirapo.diversityofcritters.common.entity.custom.base.DiverseCritter;
import com.evirapo.diversityofcritters.common.locomotion.LedgeSample;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public class MantleDebugCommand {

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("mantle")
                .executes(context -> mantle(context.getSource(), null));
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            node.then(Commands.literal(direction.getName())
                    .executes(context -> mantle(context.getSource(), direction)));
        }
        return node.then(Commands.literal("speed")
                .executes(context -> speed(context.getSource()))
                .then(Commands.argument("speed", FloatArgumentType.floatArg(
                                MantleController.MIN_TIME_SCALE, MantleController.MAX_TIME_SCALE))
                        .executes(context -> setSpeed(context.getSource(),
                                FloatArgumentType.getFloat(context, "speed")))));
    }

    private static int speed(CommandSourceStack source) {
        send(source, String.format(Locale.ROOT, "§a[Mantle] Speed %.2f (1 = normal, down to %.2f)",
                MantleController.debugTimeScale(), MantleController.MIN_TIME_SCALE));
        return 1;
    }

    private static int setSpeed(CommandSourceStack source, float speed) {
        final float set = MantleController.setDebugTimeScale(speed);
        send(source, String.format(Locale.ROOT,
                "§a[Mantle] Speed %.2f: applies to mantles that start from now on", set));
        return 1;
    }

    private static int mantle(CommandSourceStack source, Direction direction) {
        Vec3 pos = source.getPosition();
        DiverseCritter critter = source.getLevel().getEntitiesOfClass(DiverseCritter.class,
                        new AABB(pos.x - 10, pos.y - 10, pos.z - 10, pos.x + 10, pos.y + 10, pos.z + 10),
                        c -> c.mantle() != null)
                .stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(pos), b.distanceToSqr(pos)))
                .orElse(null);
        if (critter == null) {
            source.sendFailure(Component.literal("[Mantle] No critter that can mantle within 10 blocks."));
            return 0;
        }
        MantleController mantle = critter.mantle();
        if (mantle.isActive()) {
            source.sendFailure(Component.literal("[Mantle] Already mantling."));
            return 0;
        }

        float yaw = direction != null ? direction.toYRot() : critter.getYRot();
        if (direction != null) {
            critter.setYRot(yaw);
            critter.setYBodyRot(yaw);
            critter.setYHeadRot(yaw);
        }
        critter.getNavigation().stop();

        if (mantle.tryStart(yaw, false)) {
            LedgeSample s = mantle.lastSample();
            send(source, String.format(Locale.ROOT, "§a[Mantle] Mantling %s: lip +%.2f, confidence %.2f",
                    s.facing.getName(), s.lipHeight, s.confidence));
            return 1;
        }

        LedgeSample s = mantle.lastSample();
        String why;
        if (!critter.onGround() || critter.hurtTime > 0 || critter.isInWaterOrBubble() || critter.isLocomotionSuspended()) {
            why = "not standing free (onGround=" + critter.onGround() + ", busy=" + critter.isLocomotionSuspended() + ")";
        } else if (!s.found) {
            why = "no ledge: " + s.reason + (s.hasWall() ? String.format(Locale.ROOT, " (lip +%.2f)", s.lipHeight) : "");
        } else if (s.continuesUp) {
            why = "the wall carries on up: that is a climb";
        } else {
            why = String.format(Locale.ROOT, "confidence %.2f below %.2f", s.confidence, mantle.profile().minConfidence);
        }
        source.sendFailure(Component.literal("[Mantle] No mantle: " + why));
        return 0;
    }

    private static void send(CommandSourceStack source, String msg) {
        source.sendSuccess(() -> Component.literal(msg), false);
    }
}
