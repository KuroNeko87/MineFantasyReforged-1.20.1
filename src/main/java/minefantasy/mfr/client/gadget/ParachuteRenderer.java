/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.gadget;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.gadget.ParachuteEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** An open parachute: canopy, harness and four cords (1.12.2 ModelParachute, RenderParachute); it rocks when hit */
public class ParachuteRenderer extends EntityRenderer<ParachuteEntity> {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("parachute"), "main");
	private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/models/object/parachute.png");
	private static final float TILT = 0.5235988F;

	private final ModelPart model;

	public ParachuteRenderer(EntityRendererProvider.Context context)
	{
		super(context);
		this.model = context.bakeLayer(LAYER);
	}

	/** Boxes copied from ModelParachute */
	public static LayerDefinition createLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("harness", CubeListBuilder.create().texOffs(28, -9).addBox(-4.5F, -4.5F, -4.5F, 9, 9, 9), PartPose.ZERO);
		root.addOrReplaceChild("chute1", CubeListBuilder.create().texOffs(28, 14).addBox(-4.5F, -41F, -4.5F, 9, 9, 9), PartPose.ZERO);
		root.addOrReplaceChild("chute2", CubeListBuilder.create().texOffs(28, 14).addBox(-13.5F, -32F, -4.5F, 9, 9, 9), PartPose.ZERO);
		root.addOrReplaceChild("chute3", CubeListBuilder.create().texOffs(28, 14).addBox(4.5F, -32F, -4.5F, 9, 9, 9), PartPose.ZERO);
		root.addOrReplaceChild("chute4", CubeListBuilder.create().texOffs(28, 14).addBox(-4.5F, -32F, 4.5F, 9, 9, 9), PartPose.ZERO);
		root.addOrReplaceChild("chute5", CubeListBuilder.create().texOffs(28, 14).addBox(-4.5F, -32F, -13.5F, 9, 9, 9), PartPose.ZERO);
		CubeListBuilder cord = CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -23F, -0.5F, 1, 24, 1);
		root.addOrReplaceChild("cable1", cord, PartPose.offsetAndRotation(0F, -4F, 0F, TILT, 0F, 0F));
		root.addOrReplaceChild("cable2", cord, PartPose.offsetAndRotation(0F, -4F, 0F, -TILT, 0F, 0F));
		root.addOrReplaceChild("cable3", cord, PartPose.offsetAndRotation(0F, -4F, 0F, 0F, 0F, TILT));
		root.addOrReplaceChild("cable4", cord, PartPose.offsetAndRotation(0F, -4F, 0F, 0F, 0F, -TILT));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void render(ParachuteEntity chute, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light)
	{
		poseStack.pushPose();
		poseStack.translate(0D, 1.5D, 0D);
		poseStack.mulPose(Axis.YP.rotationDegrees(180F - yaw));
		float hurt = chute.getHurtTime() - partialTick;
		float damage = Math.max(0F, chute.getDamage() - partialTick);
		if (hurt > 0F)
			poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10F));
		poseStack.scale(-1F, -1F, 1F);
		model.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
		poseStack.popPose();
		super.render(chute, yaw, partialTick, poseStack, buffers, light);
	}

	@Override
	public ResourceLocation getTextureLocation(ParachuteEntity chute)
	{
		return TEXTURE;
	}
}
