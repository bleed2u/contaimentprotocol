package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import ru.containmentprotocol.client.model.BioModels;
import ru.containmentprotocol.client.model.ModelLayers;
import ru.containmentprotocol.entity.Bio07Entity;

public class Bio07EntityRenderer extends BioRenderer<Bio07Entity, BioModels.Incubator<Bio07Entity>> {
    public Bio07EntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BioModels.Incubator<>(context.getPart(ModelLayers.BIO_07)), "bio_07", 1.1f, 1.0f,
                (e, t) -> 0.5f + 0.5f * (float) Math.abs(Math.sin(t * 0.09f)));
    }

    @Override
    protected void scale(Bio07Entity entity, MatrixStack matrices, float amount) {
        // The whole organism slowly swells and contracts.
        float breathe = 1.0f + 0.025f * (float) Math.sin((entity.age + amount) * 0.09f);
        matrices.scale(breathe, 1.0f + (breathe - 1.0f) * 1.6f, breathe);
    }
}
