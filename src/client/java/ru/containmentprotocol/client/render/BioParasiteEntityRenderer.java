package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.BioParasiteEntity;

public class BioParasiteEntityRenderer extends BioRenderer<BioParasiteEntity, BioModels.Parasite<BioParasiteEntity>> {
    public BioParasiteEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Parasite<>(context.getPart(ModelLayers.PARASITE)), "bio_parasite", 0.25f, 1.0f, (e, t) -> 1.0f);
    }
}
