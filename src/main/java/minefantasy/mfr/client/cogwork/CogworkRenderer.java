/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.cogwork;

import com.mojang.blaze3d.vertex.PoseStack;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.cogwork.CogworkEntity;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Draws a cogwork suit (1.12.2 RenderPowerArmour): the frame, then the plating tinted with its metal's colour. It
 * swings its arms with its wearer and holds what the wearer holds; unworn it stands a little higher, hanging from
 * a frame holder if it's under one. Its wearer looking out of it doesn't see its helmet or arms.
 */
public class CogworkRenderer extends LivingEntityRenderer<CogworkEntity, CogworkModel> {

	private static final ResourceLocation BASE = MineFantasyReforged.id("textures/models/armour/cogwork/cogwork_suit_base.png");
	private static final ResourceLocation PLATING = MineFantasyReforged.id("textures/models/armour/cogwork/cogwork_suit_plating.png");

	public CogworkRenderer(EntityRendererProvider.Context context)
	{
		super(context, new CogworkModel(context.bakeLayer(CogworkModel.LAYER)), 1F);
		addLayer(new PlatingLayer(this));
	}

	@Override
	public void render(CogworkEntity suit, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light)
	{
		LivingEntity wearer = suit.getControllingPassenger();
		Minecraft minecraft = Minecraft.getInstance();
		boolean insideView = wearer != null && wearer == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
		model.head.visible = model.hat.visible = model.rightArm.visible = model.leftArm.visible = !insideView;
		model.rightArmPose = wearer != null && !wearer.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.ITEM : HumanoidModel.ArmPose.EMPTY;
		super.render(suit, yaw, partialTick, poseStack, buffers, light);
	}

	@Override
	protected float getAttackAnim(CogworkEntity suit, float partialTick)
	{
		LivingEntity wearer = suit.getControllingPassenger();
		return wearer != null ? wearer.getAttackAnim(partialTick) : 0F;
	}

	@Override
	protected void scale(CogworkEntity suit, PoseStack poseStack, float partialTick)
	{
		if (suit.getControllingPassenger() == null)
			poseStack.translate(0D, suit.isUnderRepairFrame() ? -0.65625D : -0.15625D, 0D);
	}

	@Override
	protected boolean shouldShowName(CogworkEntity suit)
	{
		return false;
	}

	@Override
	public ResourceLocation getTextureLocation(CogworkEntity suit)
	{
		return BASE;
	}

	static final class PlatingLayer extends RenderLayer<CogworkEntity, CogworkModel> {

		PlatingLayer(RenderLayerParent<CogworkEntity, CogworkModel> parent)
		{
			super(parent);
		}

		@Override
		public void render(PoseStack poseStack, MultiBufferSource buffers, int light, CogworkEntity suit, float limbSwing, float limbSwingAmount,
				float partialTick, float ageInTicks, float headYaw, float headPitch)
		{
			CustomMaterial plating = suit.getPlating();
			if (plating == CustomMaterialRegistry.NONE)
				return;
			int colour = plating.getColour();
			renderColoredCutoutModel(getParentModel(), PLATING, poseStack, buffers, light, suit,
					(colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F, (colour & 255) / 255F);
		}
	}
}
