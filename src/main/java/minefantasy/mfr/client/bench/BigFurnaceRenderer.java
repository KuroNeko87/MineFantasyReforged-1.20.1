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
import minefantasy.mfr.block.BigFurnaceBlock;
import minefantasy.mfr.blockentity.BigFurnaceBlockEntity;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Big furnace model with the opening door and the glow inside when lit (1.12.2 ModelBigFurnace) */
public class BigFurnaceRenderer implements BlockEntityRenderer<BigFurnaceBlockEntity> {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("big_furnace"), "main");
	private static final ResourceLocation HEATER = MineFantasyReforged.id("textures/block/furnace_heater.png");
	private static final ResourceLocation FURNACE = MineFantasyReforged.id("textures/block/furnace_rock.png");

	private final Model model;

	public BigFurnaceRenderer(BlockEntityRendererProvider.Context context)
	{
		this.model = new Model(context.bakeLayer(LAYER));
	}

	public static LayerDefinition createLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		float quarter = (float) (Math.PI / 2);
		root.addOrReplaceChild("wall4t", CubeListBuilder.create().texOffs(76, 50).mirror().addBox(-6F, -1.5F, -1F, 12, 3, 2),
				PartPose.offset(0F, 11.5F, -7F));
		root.addOrReplaceChild("wall1", CubeListBuilder.create().texOffs(0, 27).mirror().addBox(-8F, -6F, -1F, 16, 12, 2),
				PartPose.offsetAndRotation(7F, 16F, 0F, 0F, quarter, 0F));
		root.addOrReplaceChild("wall2", CubeListBuilder.create().texOffs(0, 27).mirror().addBox(-8F, -6F, 0F, 16, 12, 2),
				PartPose.offsetAndRotation(-6F, 16F, 0F, 0F, -quarter, 0F));
		root.addOrReplaceChild("top", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-8F, -1F, -8F, 16, 2, 16),
				PartPose.offset(0F, 9F, 0F));
		root.addOrReplaceChild("wall3", CubeListBuilder.create().texOffs(48, 50).mirror().addBox(-6F, -6F, -1F, 12, 12, 2),
				PartPose.offset(0F, 16F, 7F));
		root.addOrReplaceChild("wall4", CubeListBuilder.create().texOffs(76, 60).mirror().addBox(-6F, -1F, -1F, 12, 2, 2),
				PartPose.offset(0F, 21F, -7F));
		root.addOrReplaceChild("lava", CubeListBuilder.create().texOffs(26, 27).mirror().addBox(-5F, 0F, -5F, 10, 0, 10),
				PartPose.offset(0F, 20F, 0F));
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-8F, -1F, -8F, 16, 2, 16),
				PartPose.offsetAndRotation(0F, 23F, 0F, (float) Math.PI, 0F, 0F));
		root.addOrReplaceChild("contents", CubeListBuilder.create().texOffs(0, 41).mirror().addBox(-6F, -0.5F, -6F, 12, 1, 12),
				PartPose.offset(0F, 21.5F, 0F));
		root.addOrReplaceChild("door", CubeListBuilder.create().texOffs(73, 15).addBox(-1.1F, -9F, -6F, 1, 9, 12),
				PartPose.offsetAndRotation(0F, 21F, -7F, 0F, -quarter, 0F));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void render(BigFurnaceBlockEntity furnace, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		Direction facing = furnace.getBlockState().getValue(BigFurnaceBlock.FACING);
		boolean lit = furnace.getBlockState().getValue(BigFurnaceBlock.BURNING);
		VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(furnace.isHeater() ? HEATER : FURNACE));
		model.render(poseStack, consumer, facing, lit, furnace.getDoorAngle(partialTick), light, overlay);
	}

	static final class Model {
		private final ModelPart lava, door;
		private final ModelPart[] body;

		Model(ModelPart root)
		{
			lava = root.getChild("lava");
			door = root.getChild("door");
			body = new ModelPart[] {root.getChild("top"), root.getChild("contents"), root.getChild("base"), root.getChild("wall4t"),
					root.getChild("wall1"), root.getChild("wall2"), root.getChild("wall3"), root.getChild("wall4")};
		}

		/** Door angle 0..20 swings the door down to 90 degrees */
		void render(PoseStack poseStack, VertexConsumer consumer, Direction facing, boolean lit, float doorAngle, int light, int overlay)
		{
			poseStack.pushPose();
			poseStack.translate(0.5, 1.5, 0.5);
			poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
			poseStack.scale(1F, -1F, -1F);
			if (lit)
				lava.render(poseStack, consumer, 0xF000F0, overlay);
			door.zRot = (float) Math.toRadians(-doorAngle * 4.5F);
			door.render(poseStack, consumer, light, overlay);
			for (ModelPart part : body)
				part.render(poseStack, consumer, light, overlay);
			poseStack.popPose();
		}
	}

	/** The furnace items, drawn closed and unlit */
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
			boolean heater = stack.getItem() instanceof BlockItem item && item.getBlock() instanceof BigFurnaceBlock furnace && furnace.isHeater();
			model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(heater ? HEATER : FURNACE)), Direction.SOUTH, false, 0F,
					light, OverlayTexture.NO_OVERLAY);
		}
	}
}
