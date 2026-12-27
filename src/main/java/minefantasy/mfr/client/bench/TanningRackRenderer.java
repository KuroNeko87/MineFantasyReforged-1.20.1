/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.block.TanningRackBlock;
import minefantasy.mfr.blockentity.TanningRackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The item hung on a tanning rack (1.12.2 TileEntityTanningRackRenderer.renderHungItem), and the whole advanced metal
 * rack, whose blades slam down when its lever is pulled (1.12.2 ModelEngTanningRack)
 */
public class TanningRackRenderer implements BlockEntityRenderer<TanningRackBlockEntity> {

	public static final ModelLayerLocation METAL_LAYER = new ModelLayerLocation(MineFantasyReforged.id("tanner_metal"), "main");
	private static final ResourceLocation METAL_TEXTURE = MineFantasyReforged.id("textures/block/tanner_metal.png");

	private final MetalModel metal;

	public TanningRackRenderer(BlockEntityRendererProvider.Context context)
	{
		this.metal = new MetalModel(context.bakeLayer(METAL_LAYER));
	}

	/** Boxes copied from ModelEngTanningRack */
	public static LayerDefinition createMetalLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("side1", CubeListBuilder.create().texOffs(50, 0).addBox(-8F, 5F, -2.5F, 2, 17, 5), PartPose.ZERO);
		root.addOrReplaceChild("side2", CubeListBuilder.create().texOffs(50, 0).addBox(6F, 5F, -2.5F, 2, 17, 5), PartPose.ZERO);
		root.addOrReplaceChild("top", CubeListBuilder.create().texOffs(0, 28).addBox(-6F, 5F, -0.5F, 12, 3, 1), PartPose.ZERO);
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-8F, 22F, -3.5F, 16, 2, 6), PartPose.ZERO);
		root.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(26, 28).addBox(-6F, 1F, -0.5F, 12, 3, 1),
				PartPose.offsetAndRotation(0F, 4F, -1F, 0.2443461F, 0F, 0F));
		root.addOrReplaceChild("blade2", CubeListBuilder.create().texOffs(26, 28).addBox(-6F, 1F, -0.5F, 12, 3, 1),
				PartPose.offsetAndRotation(0F, 4F, 1F, -0.2443461F, 0F, 0F));
		root.addOrReplaceChild("lever", CubeListBuilder.create().texOffs(0, 8).addBox(-1F, 1F, -0.5F, 1, 10, 1),
				PartPose.offsetAndRotation(5F, 5F, 0F, 0F, 0F, 1.570796F));
		root.addOrReplaceChild("pivot", CubeListBuilder.create().texOffs(4, 8).addBox(-1.5F, -1F, -1F, 2, 2, 2),
				PartPose.offsetAndRotation(5F, 5F, 0F, 0F, 0F, 1.570796F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void render(TanningRackBlockEntity rack, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		Direction facing = rack.getBlockState().getValue(TanningRackBlock.FACING);
		if (rack.getBlockState().getBlock() instanceof TanningRackBlock block && block.getTier() >= 2)
			metal.render(poseStack, buffers.getBuffer(RenderType.entityCutout(METAL_TEXTURE)), facing, rack.getLever(partialTick), light, overlay);
		ItemStack hung = rack.getHung();
		if (hung.isEmpty())
			return;
		poseStack.pushPose();
		poseStack.translate(0.5, 0.46, 0.5);
		poseStack.mulPose(Axis.YP.rotationDegrees(180F - facing.toYRot()));
		poseStack.scale(0.9F, 0.9F, 0.9F);
		Minecraft.getInstance().getItemRenderer().renderStatic(hung, ItemDisplayContext.FIXED, light, overlay, poseStack, buffers,
				rack.getLevel(), 0);
		poseStack.popPose();
	}

	static final class MetalModel {
		private final ModelPart side1, side2, top, base, blade, blade2, lever, pivot;

		MetalModel(ModelPart root)
		{
			side1 = root.getChild("side1");
			side2 = root.getChild("side2");
			top = root.getChild("top");
			base = root.getChild("base");
			blade = root.getChild("blade");
			blade2 = root.getChild("blade2");
			lever = root.getChild("lever");
			pivot = root.getChild("pivot");
		}

		void render(PoseStack poseStack, VertexConsumer consumer, Direction facing, float pulled, int light, int overlay)
		{
			poseStack.pushPose();
			poseStack.translate(0.5D, 1.45D, 0.5D);
			poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
			poseStack.scale(1F, -1F, -1F);
			for (ModelPart part : new ModelPart[] {base, top, side1, side2})
				part.render(poseStack, consumer, light, overlay);
			// The blades ride down with the pull
			poseStack.pushPose();
			poseStack.translate(0D, pulled, 0D);
			blade.render(poseStack, consumer, light, overlay);
			blade2.render(poseStack, consumer, light, overlay);
			poseStack.popPose();
			lever.xRot = pivot.xRot = (float) Math.toRadians(pulled * 45F);
			lever.render(poseStack, consumer, light, overlay);
			pivot.render(poseStack, consumer, light, overlay);
			poseStack.popPose();
		}
	}

	/** The advanced rack's item, drawn with the model at rest */
	public static class MetalItem extends BlockEntityWithoutLevelRenderer {

		private MetalModel model;

		public MetalItem()
		{
			super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
		}

		@Override
		public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
		{
			if (model == null)
				model = new MetalModel(Minecraft.getInstance().getEntityModels().bakeLayer(METAL_LAYER));
			model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(METAL_TEXTURE)), Direction.WEST, 0F, light, OverlayTexture.NO_OVERLAY);
		}
	}
}
