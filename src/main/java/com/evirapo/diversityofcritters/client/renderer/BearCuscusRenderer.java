package com.evirapo.diversityofcritters.client.renderer;

import com.evirapo.diversityofcritters.DiversityOfCritters;
import com.evirapo.diversityofcritters.client.models.BearCuscusModel;
import com.evirapo.diversityofcritters.client.models.ModelLayers;
import com.evirapo.diversityofcritters.client.renderer.layer.BearCuscusFoodLayer;
import com.evirapo.diversityofcritters.common.entity.custom.BearCuscusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class BearCuscusRenderer<T extends BearCuscusEntity> extends MobRenderer<T, BearCuscusModel<T>> {

    private static final float SHADOW = 0.35F;
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(DiversityOfCritters.MODID, "textures/entity/bear_cuscus/bear_cuscus.png");

    public BearCuscusRenderer(EntityRendererProvider.Context context) {
        super(context, new BearCuscusModel<>(context.bakeLayer(ModelLayers.BEAR_CUSCUS_LAYER)), SHADOW);
        this.addLayer(new BearCuscusFoodLayer<>(this));
    }

    @Override
    public void render(@NotNull T entity, float entityYaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffer, int packedLight) {
        this.shadowRadius = SHADOW * entity.growthScale();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    protected void scale(@NotNull T entity, @NotNull PoseStack poseStack, float partialTickTime) {
        final float scale = entity.growthScale();
        poseStack.scale(scale, scale, scale);
        super.scale(entity, poseStack, partialTickTime);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull T entity) {
        return TEXTURE;
    }
}
