package com.evirapo.diversityofcritters.client.locomotion;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class ModelSpace {

    static final float RENDER_OFFSET_Y = -1.501f;

    private final PoseStack base = new PoseStack();
    private final Matrix4f work = new Matrix4f();
    private final Vector3f point = new Vector3f();
    private double originX;
    private double originY;
    private double originZ;

    public <T extends LivingEntity> void begin(T entity, ILocomotionModel<T> model, float partialTick, float bodyYawDeg) {
        this.begin(Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ()),
                bodyYawDeg, model.rendererScale(entity), model);
    }

    public void begin(double x, double y, double z, float bodyYawDeg, float rendererScale, ILocomotionModel<?> model) {
        this.originX = x;
        this.originY = y;
        this.originZ = z;

        final PoseStack.Pose pose = this.base.last();
        pose.pose().identity().rotateY((float) Math.toRadians(180.0f - bodyYawDeg));
        pose.normal().identity();
        this.base.scale(-1.0f, -1.0f, 1.0f);
        this.base.scale(rendererScale, rendererScale, rendererScale);
        this.base.translate(0.0f, RENDER_OFFSET_Y, 0.0f);
        model.applyRootTransform(this.base);
    }

    public float modelUnitsPerBlock() {
        final Matrix4f m = this.base.last().pose();
        final float blocksPerRootUnit = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
        return ModelParts.UNITS_PER_BLOCK / blocksPerRootUnit;
    }

    public Vector3d toWorld(List<ModelPart> chain, float x, float y, float z, Vector3d out) {
        this.work.set(this.base.last().pose());
        for (int i = 0; i < chain.size(); i++) {
            applyPart(this.work, chain.get(i));
        }
        this.point.set(x / ModelParts.UNITS_PER_BLOCK, y / ModelParts.UNITS_PER_BLOCK, z / ModelParts.UNITS_PER_BLOCK);
        this.work.transformPosition(this.point);
        return out.set(this.originX + this.point.x, this.originY + this.point.y, this.originZ + this.point.z);
    }

    public Matrix4f frameToWorld(List<ModelPart> chain, Matrix4f out) {
        out.set(this.base.last().pose());
        for (int i = 0; i < chain.size(); i++) {
            applyPart(out, chain.get(i));
        }
        return out;
    }

    public Vector3f worldToFrame(Matrix4f worldToFrame, double x, double y, double z, Vector3f out) {
        out.set((float) (x - this.originX), (float) (y - this.originY), (float) (z - this.originZ));
        worldToFrame.transformPosition(out);
        return out.mul(ModelParts.UNITS_PER_BLOCK);
    }

    public static void applyPart(Matrix4f matrix, ModelPart part) {
        matrix.translate(part.x / ModelParts.UNITS_PER_BLOCK, part.y / ModelParts.UNITS_PER_BLOCK,
                part.z / ModelParts.UNITS_PER_BLOCK);
        if (part.xRot != 0.0f || part.yRot != 0.0f || part.zRot != 0.0f) {
            matrix.rotateZYX(part.zRot, part.yRot, part.xRot);
        }
        if (part.xScale != 1.0f || part.yScale != 1.0f || part.zScale != 1.0f) {
            matrix.scale(part.xScale, part.yScale, part.zScale);
        }
    }
}
