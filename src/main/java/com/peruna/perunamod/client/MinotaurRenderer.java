package com.peruna.perunamod.client;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.realm.Minotaur;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

/** A man's body, half as big again, with a bull's head. */
class MinotaurRenderer extends HumanoidMobRenderer<Minotaur, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "textures/entity/minotaur.png");

    MinotaurRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(PerunaClient.MINOTAUR)), 0.7F);
    }

    static LayerDefinition createModel() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(32, 0).addBox(-3, -4, -7, 6, 4, 3)
                .texOffs(32, 8).addBox(-8, -8, -1, 4, 2, 2)
                .texOffs(44, 8).addBox(-9, -11, -1, 2, 4, 2)
                .texOffs(32, 12).addBox(-7, -5.5F, 0, 3, 2, 1)
                .mirror()
                .texOffs(32, 8).addBox(4, -8, -1, 4, 2, 2)
                .texOffs(44, 8).addBox(7, -11, -1, 2, 4, 2)
                .texOffs(32, 12).addBox(4, -5.5F, 0, 3, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO); // the humanoid model insists on one
        return LayerDefinition.create(mesh, 64, 64).apply(MeshTransformer.scaling(1.5F));
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public ResourceLocation getTextureLocation(HumanoidRenderState state) {
        return TEXTURE;
    }
}
