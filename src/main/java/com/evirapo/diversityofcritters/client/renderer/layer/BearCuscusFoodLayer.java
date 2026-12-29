package com.evirapo.diversityofcritters.client.renderer.layer;

import com.evirapo.diversityofcritters.client.models.BearCuscusModel;
import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class BearCuscusFoodLayer<T extends BearCuscusEntity> extends RenderLayer<T, BearCuscusModel<T>> {

    public BearCuscusFoodLayer(RenderLayerParent<T, BearCuscusModel<T>> renderer) {
        super(renderer);
    }

    @Override
    public void render(@NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight,
                       @NotNull T entity, float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack stack = entity.getEatingItem();
        if (!entity.isEatingPlant() || stack.isEmpty()) return;

        poseStack.pushPose();
        this.getParentModel().translateToFrontPaw(poseStack);
        Minecraft.getInstance().getItemRenderer().renderStatic(entity, stack,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, poseStack, bufferSource,
                entity.level(), packedLight, OverlayTexture.NO_OVERLAY, entity.getId());
        poseStack.popPose();
    }
}
