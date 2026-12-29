package com.evirapo.diversityofcritters.client.models;

import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.darkblade.deluxelib.anim.Animation;
import net.darkblade.deluxelib.anim.MobAnimator;
import net.darkblade.deluxelib.client.anim.AnimBlend;
import net.darkblade.deluxelib.client.rig.AnimContext;
import net.darkblade.deluxelib.client.rig.component.LookAtAdditive;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;

public class BearCuscusModel<T extends BearCuscusEntity> extends HierarchicalModel<T> {

    private static final float MODEL_SCALE = 0.5F;
    private static final float PAW_Y = 0.625F;
    private static final Set<Direction> FRONT_ONLY = EnumSet.of(Direction.NORTH);
    private static final Set<String> HEAD_TRACKING_ANIMS = Set.of("idle", "walk", "run", "ordered_sit_loop");

    private final LookAtAdditive<T, BearCuscusModel<T>> lookAt =
            new LookAtAdditive<T, BearCuscusModel<T>>(m -> m.head, 60.0F, 35.0F)
                    .enabledWhile(entity -> {
                        Animation current = entity.animator().getCurrent(0);
                        return current != MobAnimator.EMPTY && HEAD_TRACKING_ANIMS.contains(current.getName());
                    });

    private final ModelPart root;
    private final ModelPart whole;
    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightEye;
    private final ModelPart leftEye;
    private final ModelPart rightEyelid;
    private final ModelPart leftEyelid;

    public BearCuscusModel(ModelPart root) {
        this.root = root;
        this.whole = root.getChild("Bear_cuscus");
        this.head = this.whole.getChild("Body").getChild("Head");
        this.rightFrontLeg = this.whole.getChild("Leg4");
        ModelPart eyes = this.head.getChild("Eyes");
        this.rightEye = eyes.getChild("Eye1");
        this.leftEye = eyes.getChild("Eye2");
        this.rightEyelid = eyes.getChild("Sleep_eye1");
        this.leftEyelid = eyes.getChild("Sleep_eye2");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition Bear_cuscus = root.addOrReplaceChild("Bear_cuscus", CubeListBuilder.create(),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition Body = Bear_cuscus.addOrReplaceChild("Body", CubeListBuilder.create(),
                PartPose.offset(0.0F, -4.0F, 0.0F));
        PartDefinition Head = Body.addOrReplaceChild("Head", CubeListBuilder.create()
                        .texOffs(0, 54).addBox(-4.5F, -8.25F, -7.0F, 9.0F, 8.0F, 7.0F)
                        .texOffs(72, 20).addBox(-2.0F, -3.25F, -9.0F, 4.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, -1.75F, -10.0F));
        PartDefinition Eyes = Head.addOrReplaceChild("Eyes", CubeListBuilder.create(),
                PartPose.offset(0.0F, -4.75F, -7.025F));
        Eyes.addOrReplaceChild("Eye1", CubeListBuilder.create()
                        .texOffs(32, 54).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 1.0F, 0.0F, FRONT_ONLY),
                PartPose.offset(-2.5F, 0.0F, 0.0F));
        Eyes.addOrReplaceChild("Sleep_eye2", CubeListBuilder.create()
                        .texOffs(43, 63).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 0.0F, FRONT_ONLY),
                PartPose.offset(3.0F, 0.0F, 0.0F));
        Eyes.addOrReplaceChild("Sleep_eye1", CubeListBuilder.create()
                        .texOffs(37, 60).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 0.0F, FRONT_ONLY),
                PartPose.offset(-3.0F, 0.0F, 0.0F));
        Eyes.addOrReplaceChild("Eye2", CubeListBuilder.create()
                        .texOffs(32, 55).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 1.0F, 0.0F, FRONT_ONLY),
                PartPose.offset(2.5F, 0.0F, 0.0F));
        Head.addOrReplaceChild("Nose", CubeListBuilder.create(),
                PartPose.offset(-0.5F, -2.25F, -7.0F));
        PartDefinition Torse = Body.addOrReplaceChild("Torse", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        Torse.addOrReplaceChild("Torse2", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.5F, -7.0F, -10.0F, 13.0F, 12.0F, 23.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        Torse.addOrReplaceChild("Tail", CubeListBuilder.create(),
                PartPose.offset(0.0F, -2.5F, 10.0F));
        PartDefinition Tail2 = Body.addOrReplaceChild("Tail2", CubeListBuilder.create()
                        .texOffs(38, 35).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 15.0F)
                        .texOffs(0, 35).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 15.0F),
                PartPose.offset(0.0F, -1.5F, 13.0F));
        Tail2.addOrReplaceChild("Tail3", CubeListBuilder.create()
                        .texOffs(38, 53).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 15.0F)
                        .texOffs(0, 69).addBox(-1.5F, 1.5F, 7.0F, 3.0F, 6.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 15.0F));
        PartDefinition Leg4 = Bear_cuscus.addOrReplaceChild("Leg4", CubeListBuilder.create()
                        .texOffs(22, 69).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.5F, -2.0F, -6.0F));
        Leg4.addOrReplaceChild("bone", CubeListBuilder.create()
                        .texOffs(72, 10).addBox(-3.0F, 0.0F, -2.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(-2.0F, 9.0F, 0.0F));
        Leg4.addOrReplaceChild("bone7", CubeListBuilder.create()
                        .texOffs(72, 31).addBox(0.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offset(2.0F, 9.0F, 0.0F));
        PartDefinition Leg3 = Bear_cuscus.addOrReplaceChild("Leg3", CubeListBuilder.create()
                        .texOffs(38, 71).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.5F, -2.0F, -6.0F));
        Leg3.addOrReplaceChild("bone8", CubeListBuilder.create()
                        .texOffs(74, 34).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offset(-2.0F, 9.0F, 0.0F));
        Leg3.addOrReplaceChild("bone2", CubeListBuilder.create()
                        .texOffs(72, 15).addBox(0.0F, 0.0F, -2.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(2.0F, 9.0F, 0.0F));
        PartDefinition Leg = Bear_cuscus.addOrReplaceChild("Leg", CubeListBuilder.create()
                        .texOffs(54, 71).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.5F, -2.0F, 9.0F));
        Leg.addOrReplaceChild("bone3", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-3.0F, 0.0F, -2.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(-2.0F, 9.0F, 0.0F));
        Leg.addOrReplaceChild("bone6", CubeListBuilder.create()
                        .texOffs(72, 25).addBox(0.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offset(2.0F, 9.0F, 0.0F));
        PartDefinition Leg2 = Bear_cuscus.addOrReplaceChild("Leg2", CubeListBuilder.create()
                        .texOffs(70, 71).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.5F, -2.0F, 9.0F));
        Leg2.addOrReplaceChild("bone5", CubeListBuilder.create()
                        .texOffs(72, 28).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offset(-2.0F, 9.0F, 0.0F));
        Leg2.addOrReplaceChild("bone4", CubeListBuilder.create()
                        .texOffs(72, 5).addBox(0.0F, 0.0F, -2.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(2.0F, 9.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(@NotNull T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        AnimBlend.applyBlended(this, entity.animator(), ageInTicks, 200L, 0);
        showOneEye(this.rightEye, this.rightEyelid);
        showOneEye(this.leftEye, this.leftEyelid);
        this.lookAt.apply(entity, this, AnimContext.of(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch));
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, @NotNull VertexConsumer vertexConsumer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        this.applyRootTransform(poseStack);
        this.whole.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }

    @Override
    public @NotNull ModelPart root() {
        return this.root;
    }

    public void translateToFrontPaw(PoseStack poseStack) {
        this.applyRootTransform(poseStack);
        this.whole.translateAndRotate(poseStack);
        this.rightFrontLeg.translateAndRotate(poseStack);
        poseStack.translate(0.0F, PAW_Y, 0.0F);
    }

    private static void showOneEye(ModelPart eye, ModelPart eyelid) {
        eyelid.visible = eyelid.yScale >= 0.5F;
        eye.visible = !eyelid.visible;
    }

    private void applyRootTransform(PoseStack poseStack) {
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
        poseStack.translate(0.0F, 1.5F, 0.0F);
    }
}
