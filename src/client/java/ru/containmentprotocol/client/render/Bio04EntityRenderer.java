package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio04Entity;

public class Bio04EntityRenderer extends BioRenderer<Bio04Entity, BioModels.Loader<Bio04Entity>> {
    public Bio04EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Loader<>(context.getPart(ModelLayers.BIO_04)), "bio_04", 0.9f, 1.0f, (e, t) -> 1.0f);
    }
}
