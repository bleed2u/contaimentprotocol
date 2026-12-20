package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio02Entity;

public class Bio02EntityRenderer extends BioRenderer<Bio02Entity, BioModels.Echo<Bio02Entity>> {
    public Bio02EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Echo<>(context.getPart(ModelLayers.BIO_02)), "bio_02", 0.45f, 1.0f, (e, t) -> e.isAttacking() ? 1.0f : 0.55f + 0.45f * (float) Math.sin(t * 0.2f));
    }
}
