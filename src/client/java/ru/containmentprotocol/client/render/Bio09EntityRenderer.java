package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio09Entity;

public class Bio09EntityRenderer extends BioRenderer<Bio09Entity, BioModels.Source<Bio09Entity>> {
    public Bio09EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Source<>(context.getPart(ModelLayers.BIO_09)), "bio_09", 2.2f, 1.0f, (e, t) -> (e.isAttacking() ? 0.85f : 0.5f) + 0.15f * (float) Math.sin(t * 0.12f));
    }
}
