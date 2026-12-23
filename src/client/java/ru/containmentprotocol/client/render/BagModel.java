package ru.containmentprotocol.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.client.model.ModelLayers;

/** The EIDOS belt bag. Closed: lid = 0, zip = 0. Open: lid = 1 (flap rises at the far edge), zip = 1 (slider at the far end). */
public final class BagModel {
    public static final Identifier TEXTURE = new Identifier(ContainmentProtocol.MOD_ID, "textures/entity/eidos_bag.png");
    private static ModelPart root;

    private BagModel() {}

    public static void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, int overlay, float lid, float zip) {
        if (root == null) root = MinecraftClient.getInstance().getEntityModelLoader().getModelPart(ModelLayers.BAG);
        root.getChild("lid").pitch = lid * 1.95f;
        root.getChild("slider").pivotX = 10f - zip * 20f;
        root.render(matrices, vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE)), light, overlay);
    }
}
