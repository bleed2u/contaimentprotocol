package ru.containmentprotocol.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.client.model.ModelLayers;

/** Draws the custom 3D gas mask on the wearer's head instead of the vanilla iron helmet. */
public class MaskArmorRenderer implements ArmorRenderer {
    private static final Identifier TEXTURE = new Identifier(ContainmentProtocol.MOD_ID, "textures/entity/protective_mask.png");
    private static final Identifier GLOW = new Identifier(ContainmentProtocol.MOD_ID, "textures/entity/protective_mask_glow.png");
    private ModelPart part;

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, ItemStack stack, LivingEntity entity,
                       EquipmentSlot slot, int light, BipedEntityModel<LivingEntity> contextModel) {
        if (slot != EquipmentSlot.HEAD) return;
        if (part == null) part = MinecraftClient.getInstance().getEntityModelLoader().getModelPart(ModelLayers.MASK).getChild("mask");
        matrices.push();
        contextModel.head.rotate(matrices);
        part.render(matrices, vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE)), light, OverlayTexture.DEFAULT_UV);
        part.render(matrices, vertexConsumers.getBuffer(RenderLayer.getEyes(GLOW)), 0xF000F0, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }
}
