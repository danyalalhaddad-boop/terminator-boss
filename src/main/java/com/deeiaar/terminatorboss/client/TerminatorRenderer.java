package com.deeiaar.terminatorboss.client;

import com.deeiaar.terminatorboss.entity.TerminatorEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Uses the vanilla skeleton model with the vanilla wither skeleton texture: a black endoskeleton. */
public class TerminatorRenderer extends HumanoidMobRenderer<TerminatorEntity, HumanoidModel<TerminatorEntity>> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png");

    public TerminatorRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<TerminatorEntity>(context.bakeLayer(ModelLayers.SKELETON)), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(TerminatorEntity entity) {
        return TEXTURE;
    }
}
