package com.peruna.perunamod.client;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.boat.BronzeBoats;
import com.peruna.perunamod.golem.BronzeGolems;
import com.peruna.perunamod.hero.Heroes;
import com.peruna.perunamod.realm.Realm;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Everything only a player's own game needs: how the mod's entities look. */
@EventBusSubscriber(modid = Peruna.MODID, value = Dist.CLIENT)
final class PerunaClient {
    // the renderer also takes the texture's path from this name: textures/entity/boat/bronze.png
    private static final ModelLayerLocation BRONZE_BOAT = layer("boat/bronze");
    static final ModelLayerLocation BRONZE_GOLEM = layer("bronze_golem");
    static final ModelLayerLocation MINOTAUR = layer("minotaur");

    @SubscribeEvent
    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BRONZE_BOAT, BoatModel::createBoatModel);
        event.registerLayerDefinition(BRONZE_GOLEM, BronzeGolemRenderer::createModel);
        event.registerLayerDefinition(MINOTAUR, MinotaurRenderer::createModel);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BronzeBoats.BRONZE_BOAT.get(), context -> new BoatRenderer(context, BRONZE_BOAT));
        event.registerEntityRenderer(BronzeGolems.BRONZE_GOLEM.get(), BronzeGolemRenderer::new);
        event.registerEntityRenderer(Heroes.HERO.get(), HeroRenderer::new);
        event.registerEntityRenderer(Realm.MINOTAUR.get(), MinotaurRenderer::new);
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name), "main");
    }

    private PerunaClient() {}
}
