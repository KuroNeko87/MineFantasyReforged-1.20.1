/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.storage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.storage.StorageBoxBlock;
import minefantasy.mfr.storage.StorageBoxBlockEntity;
import minefantasy.mfr.storage.WoodDecorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.EntityModelSet;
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

import java.util.EnumMap;
import java.util.Map;

/**
 * Provisions box, ammunition box and crate (1.12.2 TileEntityAmmoBoxRenderer with ModelFoodBox, ModelAmmoBox and
 * ModelSmallCrate): the wood-tinted base texture, then the untinted detail (nails, straps and locks) over it. The lid
 * lifts as the box is used.
 */
public class StorageBoxRenderer implements BlockEntityRenderer<StorageBoxBlockEntity> {

	public static final Map<StorageBoxBlock.Type, ModelLayerLocation> LAYERS = new EnumMap<>(StorageBoxBlock.Type.class);
	private static final Map<StorageBoxBlock.Type, String> TEXTURES = Map.of(StorageBoxBlock.Type.FOOD, "food_box_basic",
			StorageBoxBlock.Type.AMMO, "ammo_box_basic", StorageBoxBlock.Type.CRATE, "crate_basic");

	static
	{
		for (StorageBoxBlock.Type type : StorageBoxBlock.Type.values())
			LAYERS.put(type, new ModelLayerLocation(MineFantasyReforged.id(TEXTURES.get(type)), "main"));
	}

	private final Map<StorageBoxBlock.Type, Model> models;

	public StorageBoxRenderer(BlockEntityRendererProvider.Context context)
	{
		this.models = bake(context.getModelSet());
	}

	private static Map<StorageBoxBlock.Type, Model> bake(EntityModelSet set)
	{
		Map<StorageBoxBlock.Type, Model> map = new EnumMap<>(StorageBoxBlock.Type.class);
		for (StorageBoxBlock.Type type : StorageBoxBlock.Type.values())
			map.put(type, new Model(set.bakeLayer(LAYERS.get(type)), type));
		return map;
	}

	/** ModelFoodBox */
	public static LayerDefinition createFoodLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("left", CubeListBuilder.create().texOffs(20, 0).addBox(-4F, -2F, -2F, 1, 3, 4), PartPose.ZERO);
		root.addOrReplaceChild("front", CubeListBuilder.create().texOffs(0, 5).addBox(-4F, -2F, -3F, 8, 3, 1), PartPose.ZERO);
		root.addOrReplaceChild("back", CubeListBuilder.create().texOffs(0, 5).addBox(-4F, -2F, 2F, 8, 3, 1), PartPose.ZERO);
		root.addOrReplaceChild("right", CubeListBuilder.create().texOffs(20, 0).mirror().addBox(3F, -2F, -2F, 1, 3, 4), PartPose.ZERO);
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-3F, 0F, -2F, 6, 1, 4), PartPose.ZERO);
		root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 11).addBox(-4F, -1F, -6F, 8, 1, 6), PartPose.offset(0F, -2F, 3F));
		root.addOrReplaceChild("lock1", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -1.5F, -6.5F, 1, 2, 1), PartPose.offset(0F, -2F, 3F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	/** ModelAmmoBox */
	public static LayerDefinition createAmmoLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("left", CubeListBuilder.create().texOffs(34, 0).addBox(-6F, -4F, -3F, 1, 5, 6), PartPose.ZERO);
		root.addOrReplaceChild("front", CubeListBuilder.create().texOffs(0, 7).addBox(-6F, -4F, -4F, 12, 5, 1), PartPose.ZERO);
		root.addOrReplaceChild("back", CubeListBuilder.create().texOffs(0, 7).addBox(-6F, -4F, 3F, 12, 5, 1), PartPose.ZERO);
		root.addOrReplaceChild("right", CubeListBuilder.create().texOffs(34, 0).mirror().addBox(5F, -4F, -3F, 1, 5, 6), PartPose.ZERO);
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(2, 0).addBox(-5F, 0F, -3F, 10, 1, 6), PartPose.ZERO);
		root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 13).addBox(-6F, -1F, -8F, 12, 1, 8), PartPose.offset(0F, -4F, 4F));
		root.addOrReplaceChild("lock1", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -1.5F, -9.5F, 2, 3, 2), PartPose.offset(0F, -4F, 5F));
		root.addOrReplaceChild("lock2", CubeListBuilder.create().texOffs(0, 0).addBox(2F, -1.5F, -9.5F, 2, 3, 2), PartPose.offset(0F, -4F, 5F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	/** ModelSmallCrate */
	public static LayerDefinition createCrateLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("left", CubeListBuilder.create().texOffs(40, 1).addBox(-8F, -7F, -5F, 1, 7, 10), PartPose.ZERO);
		root.addOrReplaceChild("front", CubeListBuilder.create().texOffs(0, 10).addBox(-7F, -7F, -6F, 14, 8, 1), PartPose.ZERO);
		root.addOrReplaceChild("back", CubeListBuilder.create().texOffs(0, 10).addBox(-7F, -7F, 5F, 14, 8, 1), PartPose.ZERO);
		root.addOrReplaceChild("right", CubeListBuilder.create().texOffs(40, 1).mirror().addBox(7F, -7F, -5F, 1, 7, 10), PartPose.ZERO);
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, -5F, 14, 1, 10), PartPose.ZERO);
		root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 19).addBox(-7F, -1F, -12F, 14, 1, 12), PartPose.offset(0F, -7F, 6F));
		root.addOrReplaceChild("lock1", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -1.5F, -12.5F, 2, 3, 2), PartPose.offset(0F, -7F, 6F));
		root.addOrReplaceChild("lock2", CubeListBuilder.create().texOffs(0, 0).addBox(2F, -1.5F, -12.5F, 2, 3, 2), PartPose.offset(0F, -7F, 6F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void render(StorageBoxBlockEntity box, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		StorageBoxBlock.Type type = box.getStorageType();
		Direction facing = box.getBlockState().hasProperty(StorageBoxBlock.FACING)
				? box.getBlockState().getValue(StorageBoxBlock.FACING) : Direction.NORTH;
		models.get(type).render(poseStack, buffers, -facing.toYRot(), box.getAngle(partialTick), box.getMaterial(), light, overlay);
	}

	static final class Model {
		private final ModelPart[] body;
		private final ModelPart[] lid;
		private final ResourceLocation base, detail;

		Model(ModelPart root, StorageBoxBlock.Type type)
		{
			body = new ModelPart[] {root.getChild("left"), root.getChild("right"), root.getChild("front"),
					root.getChild("back"), root.getChild("base")};
			lid = type == StorageBoxBlock.Type.FOOD ? new ModelPart[] {root.getChild("lid"), root.getChild("lock1")}
					: new ModelPart[] {root.getChild("lid"), root.getChild("lock1"), root.getChild("lock2")};
			base = MineFantasyReforged.id("textures/block/" + TEXTURES.get(type) + "_base.png");
			detail = MineFantasyReforged.id("textures/block/" + TEXTURES.get(type) + "_detail.png");
		}

		void render(PoseStack poseStack, MultiBufferSource buffers, float yRot, float angle, CustomMaterial wood, int light, int overlay)
		{
			for (ModelPart part : lid)
				part.xRot = -(float) Math.toRadians(angle);
			int colour = wood.getColour();
			float r = (colour >> 16 & 255) / 255F, g = (colour >> 8 & 255) / 255F, b = (colour & 255) / 255F;
			poseStack.pushPose();
			poseStack.translate(0.5D, 1D / 16D, 0.5D);
			poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
			poseStack.scale(1F, -1F, -1F);
			VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(base));
			for (ModelPart part : body)
				part.render(poseStack, consumer, light, overlay, r, g, b, 1F);
			for (ModelPart part : lid)
				part.render(poseStack, consumer, light, overlay, r, g, b, 1F);
			consumer = buffers.getBuffer(RenderType.entityCutout(detail));
			for (ModelPart part : body)
				part.render(poseStack, consumer, light, overlay);
			for (ModelPart part : lid)
				part.render(poseStack, consumer, light, overlay);
			poseStack.popPose();
		}
	}

	/** The box items, closed and tinted by their wood */
	public static class Item extends BlockEntityWithoutLevelRenderer {

		private Map<StorageBoxBlock.Type, Model> models;

		public Item()
		{
			super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
		}

		@Override
		public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
		{
			if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof StorageBoxBlock block))
				return;
			if (models == null)
				models = bake(Minecraft.getInstance().getEntityModels());
			CustomMaterial wood = MaterialHelper.getMain(stack);
			if (wood == CustomMaterialRegistry.NONE)
				wood = CustomMaterialRegistry.getMaterial(WoodDecorBlockEntity.SCRAP_WOOD);
			models.get(block.getType()).render(poseStack, buffers, 90F, 0F, wood, light, OverlayTexture.NO_OVERLAY);
		}
	}
}
