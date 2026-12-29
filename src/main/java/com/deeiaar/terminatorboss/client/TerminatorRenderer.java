package com.deeiaar.terminatorboss.client;

import com.deeiaar.terminatorboss.entity.TerminatorEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Uses the vanilla skeleton model with the vanilla wither skeleton texture: a black endoskeleton. */
public class TerminatorRenderer
        extends HumanoidMobRenderer<TerminatorEntity, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {

    private static final Identifier TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png");

    public TerminatorRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<HumanoidRenderState>(context.bakeLayer(ModelLayers.SKELETON)), 0.7F);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return TEXTURE;
    }
}
