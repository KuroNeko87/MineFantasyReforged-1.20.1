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
import minefantasy.mfr.storage.ComponentBlock;
import minefantasy.mfr.storage.ComponentBlockEntity;
import minefantasy.mfr.storage.ComponentPlacement.Shape;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Piles of items set down on the ground (1.12.2 TileEntityComponentRenderer with ModelBarStack, ModelPlankStack,
 * ModelSheetStack, ModelPotStack, ModelJugStack and ModelBigPlateStack): one box per item, in the order they were
 * stacked, tinted by the metal or wood.
 */
public class ComponentRenderer implements BlockEntityRenderer<ComponentBlockEntity> {

	public static final Map<Shape, ModelLayerLocation> LAYERS = new EnumMap<>(Shape.class);
	private static final float QUARTER = 1.570796F;
	private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

	static
	{
		for (Shape shape : Shape.values())
			LAYERS.put(shape, new ModelLayerLocation(MineFantasyReforged.id("component_" + shape.getSerializedName()), "main"));
	}

	private final Map<Shape, ModelPart[]> models = new EnumMap<>(Shape.class);

	public ComponentRenderer(BlockEntityRendererProvider.Context context)
	{
		for (Shape shape : Shape.values())
		{
			ModelPart root = context.bakeLayer(LAYERS.get(shape));
			ModelPart[] parts = new ModelPart[shape.getMax()];
			for (int i = 0; i < parts.length; i++)
				parts[i] = root.getChild("p" + i);
			models.put(shape, parts);
		}
	}

	public static Map<Shape, Supplier<LayerDefinition>> layerDefinitions()
	{
		Map<Shape, Supplier<LayerDefinition>> map = new EnumMap<>(Shape.class);
		map.put(Shape.BAR, ComponentRenderer::createBars);
		map.put(Shape.PLANK, ComponentRenderer::createPlanks);
		map.put(Shape.POT, ComponentRenderer::createPots);
		map.put(Shape.JUG, ComponentRenderer::createJugs);
		map.put(Shape.SHEET, ComponentRenderer::createSheets);
		map.put(Shape.BIGPLATE, ComponentRenderer::createBigPlates);
		return map;
	}

	/** ModelBarStack: four layers of 2x2 cells, each two bars one way and two across them */
	private static LayerDefinition createBars()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		int i = 0;
		for (int y = 0; y < 4; y++)
			for (int z = 0; z < 2; z++)
				for (int x = 0; x < 2; x++)
				{
					float px = -7.5F + x * 8F, py = 12F - y * 4F, pz = 7.5F - z * 8F;
					root.addOrReplaceChild("p" + i++, CubeListBuilder.create().texOffs(0, 0).addBox(0F, 2F, -7F, 3, 2, 7), PartPose.offset(px, py, pz));
					root.addOrReplaceChild("p" + i++, CubeListBuilder.create().texOffs(0, 0).addBox(4F, 2F, -7F, 3, 2, 7), PartPose.offset(px, py, pz));
					root.addOrReplaceChild("p" + i++, CubeListBuilder.create().texOffs(0, 0).addBox(-3F, 0F, -7F, 3, 2, 7),
							PartPose.offsetAndRotation(px, py, pz, 0F, -QUARTER, 0F));
					root.addOrReplaceChild("p" + i++, CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, -7F, 3, 2, 7),
							PartPose.offsetAndRotation(px, py, pz, 0F, -QUARTER, 0F));
				}
		return LayerDefinition.create(mesh, 32, 16);
	}

	/** ModelPlankStack: sixteen layers of four planks, alternate layers shifted */
	private static LayerDefinition createPlanks()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		int i = 0;
		for (int y = 0; y < 16; y++)
			for (int x = 0; x < 4; x++)
			{
				float px = -8F + x * 4F + (y % 2 == 0 ? 1F : 0F);
				root.addOrReplaceChild("p" + i++, CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 3, 16, 1),
						PartPose.offsetAndRotation(px, 15F - y, 8F, -QUARTER, 0F, 0F));
			}
		return LayerDefinition.create(mesh, 32, 32);
	}

	/** ModelPotStack: four layers of 4x4 pots */
	private static LayerDefinition createPots()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		int i = 0;
		for (int y = 0; y < 4; y++)
			for (int z = 0; z < 4; z++)
				for (int x = 0; x < 4; x++)
					root.addOrReplaceChild("p" + i++, CubeListBuilder.create().texOffs(0, 0).mirror().addBox(0F, 0F, -4F, 4, 4, 4),
							PartPose.offset(-8F + x * 4F, 12F - y * 4F, 8F - z * 4F));
		return LayerDefinition.create(mesh, 16, 8);
	}

	/** ModelJugStack: two layers of 4x4 jugs, each a body, a handle and a neck */
	private static LayerDefinition createJugs()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		int i = 0;
		for (int y = 0; y < 2; y++)
			for (int z = 0; z < 4; z++)
				for (int x = 0; x < 4; x++)
					root.addOrReplaceChild("p" + i++, CubeListBuilder.create()
							.texOffs(0, 4).addBox(0F, 2F, -3F, 3, 6, 3)
							.texOffs(12, 0).addBox(1F, 1F, -2F, 3, 6, 1)
							.texOffs(0, 0).addBox(0.5F, 0F, -2.5F, 2, 2, 2),
							PartPose.offset(-8F + x * 4F, 8F - y * 8F, 8F - z * 4F));
		return LayerDefinition.create(mesh, 32, 16);
	}

	/** ModelSheetStack: sixteen sheets, each a little askew */
	private static LayerDefinition createSheets()
	{
		float[] turns = {0F, -0.122173F, 0F, 0.1047198F, 0F, -0.0698132F, 0.0174533F, 0.122173F, 0.0349066F, -0.0523599F,
				0F, -0.0523599F, 0.0349066F, -0.0349066F, -0.122173F, 0F};
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		for (int i = 0; i < 16; i++)
			root.addOrReplaceChild("p" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, -7F, 14, 1, 14),
					PartPose.offsetAndRotation(0F, 15F - i, 0F, 0F, turns[i], 0F));
		return LayerDefinition.create(mesh, 64, 16);
	}

	/** ModelBigPlateStack: eight thick plates */
	private static LayerDefinition createBigPlates()
	{
		float[] turns = {0F, 0.0349066F, -0.0349066F, 0.1047198F, 0F, -0.0872665F, 0.0174533F, 0.0698132F};
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		for (int i = 0; i < 8; i++)
			root.addOrReplaceChild("p" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-6.5F, 0F, -6.5F, 13, 2, 13),
					PartPose.offsetAndRotation(0F, 14F - i * 2F, 0F, 0F, turns[i], 0F));
		return LayerDefinition.create(mesh, 64, 16);
	}

	@Override
	public void render(ComponentBlockEntity pile, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		ItemStack stack = pile.getStack();
		if (stack.isEmpty() || pile.isFlag())
			return;
		Direction facing = pile.getBlockState().hasProperty(ComponentBlock.FACING)
				? pile.getBlockState().getValue(ComponentBlock.FACING) : Direction.NORTH;
		CustomMaterial material = pile.getMaterial();
		float r = 1F, g = 1F, b = 1F;
		if (material != CustomMaterialRegistry.NONE)
		{
			int colour = material.getColour();
			r = (colour >> 16 & 255) / 255F;
			g = (colour >> 8 & 255) / 255F;
			b = (colour & 255) / 255F;
		}
		ResourceLocation texture = TEXTURES.computeIfAbsent(pile.getTexture(),
				name -> MineFantasyReforged.id("textures/models/object/component/placed_" + name + ".png"));
		VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(texture));
		ModelPart[] parts = models.get(pile.getShape());
		poseStack.pushPose();
		poseStack.translate(0.5D, 1D, 0.5D);
		poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
		poseStack.scale(1F, -1F, -1F);
		for (int i = 0; i < Math.min(stack.getCount(), parts.length); i++)
			parts[i].render(poseStack, consumer, light, overlay, r, g, b, 1F);
		poseStack.popPose();
	}
}
