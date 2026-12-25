package com.peruna.perunamod.client;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.boat.BronzeBoats;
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

    @SubscribeEvent
    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BRONZE_BOAT, BoatModel::createBoatModel);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BronzeBoats.BRONZE_BOAT.get(), context -> new BoatRenderer(context, BRONZE_BOAT));
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name), "main");
    }

    private PerunaClient() {}
}
