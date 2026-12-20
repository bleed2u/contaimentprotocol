package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio05Entity;

public class Bio05EntityRenderer extends BioRenderer<Bio05Entity, BioModels.Hollow<Bio05Entity>> {
    public Bio05EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Hollow<>(context.getPart(ModelLayers.BIO_05)), "bio_05", 0.45f, 1.0f, (e, t) -> 0.45f + 0.55f * (float) Math.abs(Math.sin(t * 0.07f)));
    }
}
