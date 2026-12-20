package ru.containmentprotocol.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.client.model.BioModel;

/** Shared renderer for all organisms: custom texture, emissive layer, optional scale. */
public class BioRenderer<T extends HostileEntity, M extends BioModel<T>> extends MobEntityRenderer<T, M> {
    private final Identifier texture;
    private final float scale;

    public BioRenderer(EntityRendererFactory.Context ctx, M model, String name, float shadow, float scale,
                       GlowFeature.Intensity<T> glow) {
        super(ctx, model, shadow);
        this.texture = new Identifier(ContainmentProtocol.MOD_ID, "textures/entity/" + name + ".png");
        this.scale = scale;
        if (glow != null) {
            addFeature(new GlowFeature<>(this, new Identifier(ContainmentProtocol.MOD_ID,
                    "textures/entity/" + name + "_glow.png"), glow));
        }
    }

    @Override
    public Identifier getTexture(T entity) { return texture; }

    @Override
    protected void scale(T entity, MatrixStack matrices, float amount) {
        if (scale != 1.0f) matrices.scale(scale, scale, scale);
    }
}
