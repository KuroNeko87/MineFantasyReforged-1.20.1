/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.QuernBlockEntity;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Quern with its turning stone and handle (1.12.2 ModelQuern) */
public class QuernRenderer implements BlockEntityRenderer<QuernBlockEntity> {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("quern"), "main");
	private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/block/quern_basic.png");

	private final Model model;

	public QuernRenderer(BlockEntityRendererProvider.Context context)
	{
		this.model = new Model(context.bakeLayer(LAYER));
	}

	public static LayerDefinition createLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-8F, 3F, -8F, 16, 13, 16), PartPose.ZERO);
		root.addOrReplaceChild("top", CubeListBuilder.create().texOffs(0, 29).addBox(-6F, 2F, -6F, 12, 1, 12), PartPose.ZERO);
		root.addOrReplaceChild("handle", CubeListBuilder.create().texOffs(48, 29).addBox(3F, 0F, -5F, 2, 2, 2), PartPose.ZERO);
		root.addOrReplaceChild("core", CubeListBuilder.create().texOffs(48, 29).addBox(-1F, 0F, -1F, 2, 2, 2), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void render(QuernBlockEntity quern, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), quern.getTurnAngle(), light, overlay);
	}

	static final class Model {
		private final ModelPart base, top, handle, core;

		Model(ModelPart root)
		{
			base = root.getChild("base");
			top = root.getChild("top");
			handle = root.getChild("handle");
			core = root.getChild("core");
		}

		void render(PoseStack poseStack, VertexConsumer consumer, float turnAngle, int light, int overlay)
		{
			top.yRot = handle.yRot = (float) (Math.PI * 2 * turnAngle / QuernBlockEntity.REVOLUTION);
			poseStack.pushPose();
			poseStack.translate(0.5, 1, 0.5);
			poseStack.scale(1F, -1F, -1F);
			for (ModelPart part : new ModelPart[] {base, top, core, handle})
				part.render(poseStack, consumer, light, overlay);
			poseStack.popPose();
		}
	}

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
			model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), 0, light, OverlayTexture.NO_OVERLAY);
		}
	}
}
