package com.peruna.perunamod.client;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.golem.BronzeGolem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The bronze golem's looks: a small hoplite with a pick for a hand and a chest on its back. */
class BronzeGolemRenderer extends MobRenderer<BronzeGolem, BronzeGolemRenderer.State, BronzeGolemRenderer.Model> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "textures/entity/golem/bronze.png");

    static class State extends LivingEntityRenderState {
        /** 0 to 1 through a swing of the pick. */
        float swing;
    }

    static class Model extends EntityModel<State> {
        private final ModelPart head = root.getChild("head");
        private final ModelPart pickArm = root.getChild("pick_arm");
        private final ModelPart arm = root.getChild("arm");
        private final ModelPart rightLeg = root.getChild("right_leg");
        private final ModelPart leftLeg = root.getChild("left_leg");

        Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(State state) {
            super.setupAnim(state);
            head.yRot = state.yRot * Mth.DEG_TO_RAD;
            head.xRot = state.xRot * Mth.DEG_TO_RAD;
            float step = Mth.cos(state.walkAnimationPos) * state.walkAnimationSpeed;
            rightLeg.xRot = step;
            leftLeg.xRot = -step;
            arm.xRot = step * 0.8F;
            pickArm.xRot = -step * 0.8F - Mth.sin(state.swing * Mth.PI) * 1.8F;
        }
    }

    BronzeGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(PerunaClient.BRONZE_GOLEM)), 0.4F);
    }

    static LayerDefinition createModel() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -7, -4, 8, 7, 8).texOffs(32, 0).addBox(-1, -10, -4.5F, 2, 3, 9), PartPose.offset(0, 10, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 15).addBox(-5, 0, -3, 10, 9, 6).texOffs(32, 15).addBox(-4, 1, 3, 8, 7, 4), PartPose.offset(0, 10, 0));
        root.addOrReplaceChild("pick_arm", CubeListBuilder.create().texOffs(0, 30).addBox(-3, -1, -1.5F, 3, 9, 3).texOffs(0, 44).addBox(-2, 6.5F, -5.5F, 1, 2, 11), PartPose.offset(-5, 11, 0));
        root.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(12, 30).addBox(0, -1, -1.5F, 3, 9, 3), PartPose.offset(5, 11, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(24, 30).addBox(-2, 0, -2, 4, 5, 4), PartPose.offset(-2.6F, 19, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(24, 30).mirror().addBox(-2, 0, -2, 4, 5, 4), PartPose.offset(2.6F, 19, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BronzeGolem golem, State state, float partialTick) {
        super.extractRenderState(golem, state, partialTick);
        state.swing = golem.getAttackAnim(partialTick);
    }

    @Override
    public ResourceLocation getTextureLocation(State state) {
        return TEXTURE;
    }
}
