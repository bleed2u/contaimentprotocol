package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio01Entity;

public class Bio01EntityRenderer extends BioRenderer<Bio01Entity, BioModels.Observer<Bio01Entity>> {
    public Bio01EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Observer<>(context.getPart(ModelLayers.BIO_01)), "bio_01", 0.45f, 1.0f, null);
    }
}
