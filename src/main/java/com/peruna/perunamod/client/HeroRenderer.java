package com.peruna.perunamod.client;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.hero.Hero;
import com.peruna.perunamod.hero.HeroEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

/** Heroes look like players, each with their own skin: textures/entity/hero/(name).png. */
class HeroRenderer extends HumanoidMobRenderer<HeroEntity, HeroRenderer.State, HumanoidModel<HeroRenderer.State>> {
    static class State extends HumanoidRenderState {
        Hero hero = Hero.HERACLES;
    }

    HeroRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(HeroEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.hero = entity.hero();
    }

    @Override
    public ResourceLocation getTextureLocation(State state) {
        return ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "textures/entity/hero/" + state.hero.getSerializedName() + ".png");
    }
}
