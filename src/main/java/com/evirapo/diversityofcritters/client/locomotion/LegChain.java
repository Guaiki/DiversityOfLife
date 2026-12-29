package com.evirapo.diversityofcritters.client.locomotion;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
public final class LegChain {

    private final List<ModelPart> bones;
    private final List<ModelPart> fromRoot;
    private final float soleOffset;
    private final float footMinX;
    private final float footMaxX;
    private final float footMinZ;
    private final float footMaxZ;

    private LegChain(List<ModelPart> bones, List<ModelPart> fromRoot, float[] tipBounds) {
        this.bones = Collections.unmodifiableList(bones);
        this.fromRoot = Collections.unmodifiableList(fromRoot);
        this.footMinX = tipBounds[0];
        this.footMaxX = tipBounds[1];
        this.soleOffset = tipBounds[3];
        this.footMinZ = tipBounds[4];
        this.footMaxZ = tipBounds[5];
    }

    public static @Nullable LegChain of(HierarchicalModel<?> model, String... boneNames) {
        if (boneNames.length == 0) {
            return null;
        }
        final List<ModelPart> bones = new ArrayList<>(boneNames.length);
        for (String name : boneNames) {
            final Optional<ModelPart> bone = model.getAnyDescendantWithName(name);
            if (bone.isEmpty()) {
                return null;
            }
            bones.add(bone.get());
        }

        final ModelPart tip = bones.get(bones.size() - 1);
        final List<ModelPart> fromRoot = ModelParts.chain(model.root(), tip);
        final float[] tipBounds = ModelParts.localBounds(tip);
        if (fromRoot == null || tipBounds == null) {
            return null;
        }
        return new LegChain(bones, fromRoot, tipBounds);
    }

    public ModelPart hip() {
        return this.bones.get(0);
    }

    public ModelPart tip() {
        return this.bones.get(this.bones.size() - 1);
    }

    public List<ModelPart> bones() {
        return this.bones;
    }

    public List<ModelPart> fromRoot() {
        return this.fromRoot;
    }

    public float soleOffset() {
        return this.soleOffset;
    }

    public float footMinX() {
        return this.footMinX;
    }

    public float footMaxX() {
        return this.footMaxX;
    }

    public float footMinZ() {
        return this.footMinZ;
    }

    public float footMaxZ() {
        return this.footMaxZ;
    }

    public float soleModelY(Matrix4f scratch) {
        return modelY(scratch, this.fromRoot, this.soleOffset);
    }

    public static float modelY(Matrix4f scratch, List<ModelPart> chain, float localY) {
        scratch.identity();
        for (int i = 0; i < chain.size(); i++) {
            ModelSpace.applyPart(scratch, chain.get(i));
        }
        final float y = scratch.m11() * (localY / ModelParts.UNITS_PER_BLOCK) + scratch.m31();
        return y * ModelParts.UNITS_PER_BLOCK;
    }
}
