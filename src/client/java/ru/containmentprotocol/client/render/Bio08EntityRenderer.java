package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio08Entity;

public class Bio08EntityRenderer extends BioRenderer<Bio08Entity, BioModels.Carrier<Bio08Entity>> {
    public Bio08EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Carrier<>(context.getPart(ModelLayers.BIO_08)), "bio_08", 0.45f, 1.0f, (e, t) -> 0.7f + 0.3f * (float) Math.sin(t * 0.3f));
    }
}
