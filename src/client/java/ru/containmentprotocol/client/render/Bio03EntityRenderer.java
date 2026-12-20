package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio03Entity;

public class Bio03EntityRenderer extends BioRenderer<Bio03Entity, BioModels.Blind<Bio03Entity>> {
    public Bio03EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Blind<>(context.getPart(ModelLayers.BIO_03)), "bio_03", 0.7f, 1.0f, null);
    }
}
