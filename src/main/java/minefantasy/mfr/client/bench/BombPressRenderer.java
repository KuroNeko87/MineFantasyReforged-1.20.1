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
import minefantasy.mfr.block.BombPressBlock;
import minefantasy.mfr.blockentity.BombPressBlockEntity;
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

/** The bomb press (1.12.2 ModelBombPress, TileEntityBombPressRenderer): the ram drops 12 pixels as the lever is pulled */
public class BombPressRenderer implements BlockEntityRenderer<BombPressBlockEntity> {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("bomb_press"), "main");
	private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/block/bomb_press.png");
	private static final float QUARTER = 1.570796F;

	private final Model model;

	public BombPressRenderer(BlockEntityRendererProvider.Context context)
	{
		this.model = new Model(context.bakeLayer(LAYER));
	}

	/** Boxes copied from ModelBombPress */
	public static LayerDefinition createLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("frame1", CubeListBuilder.create().texOffs(0, 0).addBox(-8F, 0F, 5F, 16, 2, 1), PartPose.ZERO);
		root.addOrReplaceChild("frame2", CubeListBuilder.create().texOffs(0, 0).addBox(-8F, 0F, -6F, 16, 2, 1), PartPose.ZERO);
		root.addOrReplaceChild("frame3", CubeListBuilder.create().texOffs(0, 0).addBox(-8F, 2F, -8F, 16, 2, 1),
				PartPose.rotation(0F, QUARTER, 0F));
		root.addOrReplaceChild("frame4", CubeListBuilder.create().texOffs(0, 0).addBox(-8F, 2F, 7F, 16, 2, 1),
				PartPose.rotation(0F, QUARTER, 0F));
		root.addOrReplaceChild("socket", CubeListBuilder.create().texOffs(0, 21).addBox(-1F, 5F, -1F, 2, 3, 2), PartPose.ZERO);
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(14, 3).addBox(-2F, -5F, -5F, 4, 10, 5),
				PartPose.rotation(QUARTER, 0F, 0F));
		root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(0, 3).addBox(4F, 2F, 3F, 3, 14, 4), PartPose.ZERO);
		root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(0, 3).addBox(-7F, 2F, 3F, 3, 14, 4), PartPose.ZERO);
		root.addOrReplaceChild("lever", CubeListBuilder.create().texOffs(32, 3).addBox(0F, 0F, -1F, 1, 12, 1),
				PartPose.offsetAndRotation(7F, 3F, 6F, -1.308997F, 0F, 0F));
		root.addOrReplaceChild("handle", CubeListBuilder.create().texOffs(32, 16).addBox(-0.5F, 9.5F, -1.5F, 2, 3, 2),
				PartPose.offsetAndRotation(7F, 3F, 6F, -1.308997F, 0F, 0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void render(BombPressBlockEntity press, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		Direction facing = press.getBlockState().getValue(BombPressBlock.FACING);
		model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), facing, press.getAnimation(partialTick), light, overlay);
	}

	static final class Model {
		private final ModelPart frame1, frame2, frame3, frame4, socket, body, leg1, leg2, lever, handle;

		Model(ModelPart root)
		{
			frame1 = root.getChild("frame1");
			frame2 = root.getChild("frame2");
			frame3 = root.getChild("frame3");
			frame4 = root.getChild("frame4");
			socket = root.getChild("socket");
			body = root.getChild("body");
			leg1 = root.getChild("leg1");
			leg2 = root.getChild("leg2");
			lever = root.getChild("lever");
			handle = root.getChild("handle");
		}

		void render(PoseStack poseStack, VertexConsumer consumer, Direction facing, float pressed, int light, int overlay)
		{
			lever.xRot = handle.xRot = -0.75F + 0.55F * pressed;
			for (ModelPart part : new ModelPart[] {frame1, frame2, frame3, frame4, socket, body})
				part.y = 12F * pressed;
			poseStack.pushPose();
			poseStack.translate(0.5D, 1D, 0.5D);
			poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
			poseStack.scale(1F, -1F, -1F);
			for (ModelPart part : new ModelPart[] {frame1, frame2, frame3, frame4, socket, body, leg1, leg2, lever, handle})
				part.render(poseStack, consumer, light, overlay);
			poseStack.popPose();
		}
	}

	/** The press item, drawn with the block model at rest */
	public static class Item extends BlockEntityWithoutLevelRenderer {

		private Model model;

		public Item()
		{
			super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
		}

		@Override
		public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
		{
			if (model == null)
				model = new Model(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER));
			model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), Direction.SOUTH, 0F, light, OverlayTexture.NO_OVERLAY);
		}
	}
}
