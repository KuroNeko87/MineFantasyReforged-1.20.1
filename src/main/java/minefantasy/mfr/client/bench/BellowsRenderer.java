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
import minefantasy.mfr.block.BellowsBlock;
import minefantasy.mfr.blockentity.BellowsBlockEntity;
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
 * Bellows model and squeeze animation (1.12.2 ModelBellows + TileEntityBellowsRenderer). Also draws the item, through
 * {@link Item}.
 */
public class BellowsRenderer implements BlockEntityRenderer<BellowsBlockEntity> {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("bellows"), "main");
	private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/block/bellows.png");

	private final Model model;

	public BellowsRenderer(BlockEntityRendererProvider.Context context)
	{
		this.model = new Model(context.bakeLayer(LAYER));
	}

	/** Boxes and starting angles copied from ModelBellows (rotation point -8, 23, 0 for every part) */
	public static LayerDefinition createLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("flap4", CubeListBuilder.create().texOffs(0, 23).mirror().addBox(0F, 0F, -4F, 10, 1, 8),
				PartPose.offsetAndRotation(-8F, 23F, 0F, 0F, 0F, -0.418879F));
		root.addOrReplaceChild("handle", CubeListBuilder.create().texOffs(40, 0).mirror().addBox(7F, -1F, -1F, 10, 2, 2),
				PartPose.offsetAndRotation(-8F, 23F, 0F, 0F, 0F, -0.5235988F));
		root.addOrReplaceChild("flap1", CubeListBuilder.create().texOffs(34, 23).mirror().addBox(0F, 0F, -3F, 9, 1, 6),
				PartPose.offsetAndRotation(-8F, 23F, 0F, 0F, 0F, -0.1047198F));
		root.addOrReplaceChild("flap2", CubeListBuilder.create().texOffs(0, 23).mirror().addBox(0F, 0F, -4F, 10, 1, 8),
				PartPose.offsetAndRotation(-8F, 23F, 0F, 0F, 0F, -0.2094395F));
		root.addOrReplaceChild("flap3", CubeListBuilder.create().texOffs(34, 23).mirror().addBox(0F, 0F, -3F, 9, 1, 6),
				PartPose.offsetAndRotation(-8F, 23F, 0F, 0F, 0F, -0.3141593F));
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(0F, 0F, -5F, 11, 1, 10),
				PartPose.offset(-8F, 23F, 0F));
		root.addOrReplaceChild("top", CubeListBuilder.create().texOffs(0, 14).mirror().addBox(0F, 0F, -4F, 11, 1, 8),
				PartPose.offsetAndRotation(-8F, 23F, 0F, 0F, 0F, -0.5235988F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void render(BellowsBlockEntity bellows, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		Direction facing = bellows.getBlockState().getValue(BellowsBlock.FACING);
		float press = Math.max(0F, bellows.getPress() - 2F * partialTick);
		model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), facing, press, light, overlay);
	}

	static final class Model {
		private final ModelPart flap1, flap2, flap3, flap4, handle, base, top;

		Model(ModelPart root)
		{
			flap1 = root.getChild("flap1");
			flap2 = root.getChild("flap2");
			flap3 = root.getChild("flap3");
			flap4 = root.getChild("flap4");
			handle = root.getChild("handle");
			base = root.getChild("base");
			top = root.getChild("top");
		}

		/** 1.12.2 getRotationForPart: each flap opens a fifth more than the one below */
		private static float angle(float press, int part)
		{
			return (float) Math.toRadians(50 - press) / 5F * part;
		}

		void render(PoseStack poseStack, VertexConsumer consumer, Direction facing, float press, int light, int overlay)
		{
			top.zRot = handle.zRot = -angle(press, 5);
			flap4.zRot = -angle(press, 4);
			flap3.zRot = -angle(press, 3);
			flap2.zRot = -angle(press, 2);
			flap1.zRot = -angle(press, 1);
			Direction turned = facing.getAxis() == Direction.Axis.X ? facing.getCounterClockWise() : facing.getClockWise();
			poseStack.pushPose();
			poseStack.translate(0.5, 1.525, 0.5);
			poseStack.mulPose(Axis.YP.rotationDegrees(turned.toYRot()));
			poseStack.scale(1F, -1F, -1F);
			for (ModelPart part : new ModelPart[] {flap4, handle, flap1, flap2, flap3, base, top})
				part.render(poseStack, consumer, light, overlay);
			poseStack.popPose();
		}
	}

	/** The bellows item, drawn with the block model at rest */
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
