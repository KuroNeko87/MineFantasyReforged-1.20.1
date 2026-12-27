/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.mob.MinotaurEntity;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import java.util.List;

/**
 * Minotaurs (1.12.2 ModelMinotaur): a hunched bull-headed giant whose arms swing as it walks and sway as it breathes,
 * the head lowered to gore and both fists raised for a leaping smash. Horns, forearms, thighs, feet, mane and armour
 * are separate pieces that follow the head, arms, legs and body. A bloodied minotaur has lost a horn tip.
 */
public class MinotaurModel extends EntityModel<MinotaurEntity> implements ArmedModel {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("minotaur"), "main");

	private final ModelPart bipedHead, Nose, Mane, tailEnd, bipedBody, tail, shoulders, trapezius, Lhorn1, Lhorn2, bipedLeftArm,
			bipedLeftForearm, bipedLeftThigh, bipedLeftLeg, bipedLeftFoot, Rhorn1, Rhorn2, bipedRightArm, bipedRightForearm,
			bipedRightThigh, bipedRightLeg, bipedRightFoot, helmet, armour, warlordhelm;
	private final List<ModelPart> parts;
	private float swingProgress;

	public MinotaurModel(ModelPart root)
	{
		this.bipedHead = root.getChild("bipedhead");
		this.Nose = root.getChild("nose");
		this.Mane = root.getChild("mane");
		this.tailEnd = root.getChild("tailend");
		this.bipedBody = root.getChild("bipedbody");
		this.tail = root.getChild("tail");
		this.shoulders = root.getChild("shoulders");
		this.trapezius = root.getChild("trapezius");
		this.Lhorn1 = root.getChild("lhorn1");
		this.Lhorn2 = root.getChild("lhorn2");
		this.bipedLeftArm = root.getChild("bipedleftarm");
		this.bipedLeftForearm = root.getChild("bipedleftforearm");
		this.bipedLeftThigh = root.getChild("bipedleftthigh");
		this.bipedLeftLeg = root.getChild("bipedleftleg");
		this.bipedLeftFoot = root.getChild("bipedleftfoot");
		this.Rhorn1 = root.getChild("rhorn1");
		this.Rhorn2 = root.getChild("rhorn2");
		this.bipedRightArm = root.getChild("bipedrightarm");
		this.bipedRightForearm = root.getChild("bipedrightforearm");
		this.bipedRightThigh = root.getChild("bipedrightthigh");
		this.bipedRightLeg = root.getChild("bipedrightleg");
		this.bipedRightFoot = root.getChild("bipedrightfoot");
		this.helmet = root.getChild("helmet");
		this.armour = root.getChild("armour");
		this.warlordhelm = root.getChild("warlordhelm");
		this.parts = List.of(Nose, tailEnd, bipedLeftFoot, bipedRightFoot, shoulders, bipedLeftThigh, bipedRightThigh, tail, Rhorn1, Rhorn2,
				Lhorn1, Lhorn2, bipedHead, bipedLeftLeg, bipedRightLeg, bipedBody, bipedRightArm, bipedLeftArm, bipedRightForearm,
				bipedLeftForearm, Mane, trapezius, armour, helmet, warlordhelm);
	}

	/** Converted from ModelMinotaur by tools/convert_models.py */
	public static LayerDefinition createBodyLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("bipedhead", CubeListBuilder.create().texOffs(0, 0).mirror(false).addBox(-2F, -3F, -5F, 4F, 6F, 6F), PartPose.offsetAndRotation(0F, -9F, -2F, 0F, 0F, 0F));
		root.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(0, 54).mirror(false).addBox(-2F, -1F, -9F, 4F, 4F, 4F), PartPose.offsetAndRotation(0F, -9F, -2F, 0F, 0F, 0F));
		root.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(0, 88).mirror(false).addBox(-3F, -3F, -2F, 6F, 12F, 8F), PartPose.offsetAndRotation(0F, -8F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("tailend", CubeListBuilder.create().texOffs(64, 0).mirror(false).addBox(-1F, 4F, 10F, 2F, 2F, 11F), PartPose.offsetAndRotation(0F, 4F, 0F, -0.5363927F, 0F, 0F));
		root.addOrReplaceChild("bipedbody", CubeListBuilder.create().texOffs(0, 12).mirror(false).addBox(-5F, 0F, -5F, 10F, 14F, 9F), PartPose.offsetAndRotation(0F, -8F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(64, 17).mirror(false).addBox(-2F, -3F, 2F, 4F, 3F, 11F), PartPose.offsetAndRotation(0F, 4F, 0F, -1.182165F, 0F, 0F));
		root.addOrReplaceChild("shoulders", CubeListBuilder.create().texOffs(86, 50).mirror(false).addBox(-7.5F, -1F, -4F, 15F, 7F, 6F), PartPose.offsetAndRotation(0F, -8F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("trapezius", CubeListBuilder.create().texOffs(0, 64).mirror(false).addBox(-4F, -2F, -4F, 8F, 13F, 9F), PartPose.offsetAndRotation(0F, -8F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("lhorn1", CubeListBuilder.create().texOffs(20, 5).mirror().addBox(2F, -2F, -2F, 5F, 2F, 2F), PartPose.offsetAndRotation(0F, -9F, -2F, 0F, 0F, 0F));
		root.addOrReplaceChild("lhorn2", CubeListBuilder.create().texOffs(20, 0).mirror().addBox(6F, -6F, -2F, 1F, 4F, 1F), PartPose.offsetAndRotation(0F, -9F, -2F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedleftarm", CubeListBuilder.create().texOffs(38, 33).mirror().addBox(-1F, -2F, -3F, 5F, 10F, 7F), PartPose.offsetAndRotation(7F, -6F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedleftforearm", CubeListBuilder.create().texOffs(62, 33).mirror().addBox(0F, 8F, -1F, 4F, 10F, 4F), PartPose.offsetAndRotation(7F, -6F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedleftthigh", CubeListBuilder.create().texOffs(38, 0).mirror().addBox(-2F, 0F, -3F, 5F, 10F, 8F), PartPose.offsetAndRotation(3F, 4F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedleftleg", CubeListBuilder.create().texOffs(20, 50).mirror().addBox(-1F, 10F, 0F, 4F, 6F, 5F), PartPose.offsetAndRotation(3F, 4F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedleftfoot", CubeListBuilder.create().texOffs(20, 38).mirror().addBox(-1F, 13F, -2F, 4F, 7F, 5F), PartPose.offsetAndRotation(3F, 4F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("rhorn1", CubeListBuilder.create().texOffs(20, 5).mirror(false).addBox(-7F, -2F, -2F, 5F, 2F, 2F), PartPose.offsetAndRotation(0F, -9F, -2F, 0F, 0F, 0F));
		root.addOrReplaceChild("rhorn2", CubeListBuilder.create().texOffs(20, 0).mirror(false).addBox(-7F, -6F, -2F, 1F, 4F, 1F), PartPose.offsetAndRotation(0F, -9F, -2F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedrightarm", CubeListBuilder.create().texOffs(38, 33).mirror(false).addBox(-4F, -2F, -3F, 5F, 10F, 7F), PartPose.offsetAndRotation(-7F, -6F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedrightforearm", CubeListBuilder.create().texOffs(62, 33).mirror(false).addBox(-4F, 8F, -1F, 4F, 10F, 4F), PartPose.offsetAndRotation(-7F, -6F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedrightthigh", CubeListBuilder.create().texOffs(38, 0).mirror(false).addBox(-3F, 0F, -3F, 5F, 10F, 8F), PartPose.offsetAndRotation(-3F, 4F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedrightleg", CubeListBuilder.create().texOffs(20, 50).mirror(false).addBox(-3F, 10F, 0F, 4F, 6F, 5F), PartPose.offsetAndRotation(-3F, 4F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("bipedrightfoot", CubeListBuilder.create().texOffs(20, 38).mirror(false).addBox(-3F, 13F, -2F, 4F, 7F, 5F), PartPose.offsetAndRotation(-3F, 4F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("helmet", CubeListBuilder.create().texOffs(74, 98).mirror(false).addBox(-2.5F, -3.5F, -5.5F, 5F, 6F, 6F), PartPose.offsetAndRotation(0F, -9F, -2F, 0F, 0F, 0F));
		root.addOrReplaceChild("armour", CubeListBuilder.create().texOffs(86, 103).mirror(false).addBox(-5.5F, -0.5F, -5.5F, 11F, 15F, 10F).texOffs(90, 77).mirror(false).addBox(-4.5F, -4.5F, -2.5F, 9F, 16F, 10F).texOffs(34, 110).mirror(false).addBox(-8F, -1.5F, -5F, 16F, 8F, 10F), PartPose.offsetAndRotation(0F, -8F, 1F, 0F, 0F, 0F));
		root.addOrReplaceChild("warlordhelm", CubeListBuilder.create().texOffs(46, 97).mirror(false).addBox(-3.5F, -2F, -10F, 7F, 6F, 7F), PartPose.offsetAndRotation(-32F, -9F, -2F, 0F, 0F, 0F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void prepareMobModel(MinotaurEntity mino, float limbSwing, float limbSwingAmount, float partialTick)
	{
		swingProgress = mino.getAttackAnim(partialTick);
	}

	@Override
	public void setupAnim(MinotaurEntity mino, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch)
	{
		parts.forEach(ModelPart::resetPose);
		Lhorn2.visible = !mino.isBloodied();
		bipedHead.yRot = netHeadYaw * Mth.DEG_TO_RAD;
		bipedHead.xRot = headPitch * Mth.DEG_TO_RAD + (float) Math.toRadians(mino.getHeadChargeAngle());
		bipedRightArm.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 2F * limbSwingAmount * 0.5F;
		bipedLeftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 2F * limbSwingAmount * 0.5F;
		bipedRightArm.yRot = 0F;
		bipedLeftArm.yRot = 0F;
		bipedRightArm.zRot = 0F;
		bipedLeftArm.zRot = 0F;
		bipedRightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
		bipedLeftLeg.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 1.4F * limbSwingAmount;
		bipedRightLeg.yRot = 0F;
		bipedLeftLeg.yRot = 0F;
		tail.xRot = -1.182165F;
		tailEnd.xRot = -0.5363927F;
		for (ModelPart horn : new ModelPart[] {Nose, Rhorn1, Rhorn2, Lhorn1, Lhorn2})
		{
			horn.xRot = bipedHead.xRot;
			horn.yRot = bipedHead.yRot;
		}
		{
			// the punch: the body twists and the right arm swings through; this also sets where the arms hang (1.12.2
			// ran it every frame, so the shoulders sit five pixels out rather than the seven they were built at)
			float f6 = swingProgress;
			bipedBody.yRot = Mth.sin(Mth.sqrt(f6) * Mth.TWO_PI) * 0.2F;
			bipedRightArm.z = Mth.sin(bipedBody.yRot) * 5F;
			bipedRightArm.x = -Mth.cos(bipedBody.yRot) * 5F;
			bipedLeftArm.z = -Mth.sin(bipedBody.yRot) * 5F;
			bipedLeftArm.x = Mth.cos(bipedBody.yRot) * 5F;
			bipedRightArm.yRot += bipedBody.yRot;
			bipedLeftArm.yRot += bipedBody.yRot;
			bipedLeftArm.xRot += bipedBody.yRot;
			f6 = 1F - swingProgress;
			f6 *= f6;
			f6 *= f6;
			f6 = 1F - f6;
			float f8 = Mth.sin(f6 * Mth.PI);
			float f10 = Mth.sin(swingProgress * Mth.PI) * -(bipedHead.xRot - 0.7F) * 0.75F;
			bipedRightArm.xRot -= f8 * 1.2F + f10;
			bipedRightArm.yRot += bipedBody.yRot * 2F;
			bipedRightArm.zRot = Mth.sin(swingProgress * Mth.PI) * -0.4F;
		}
		if (mino.isVehicle())
			bipedLeftArm.xRot = (float) Math.toRadians(180F); // holding someone up
		if (mino.getAttack() == MinotaurEntity.ATTACK_POWER && mino.getMainHandItem().isEmpty())
		{
			bipedLeftArm.xRot = (float) Math.toRadians(-135F);
			bipedRightArm.xRot = (float) Math.toRadians(-135F);
		}
		bipedRightArm.zRot += Mth.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
		bipedLeftArm.zRot -= Mth.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
		bipedRightArm.xRot += Mth.sin(ageInTicks * 0.067F) * 0.05F;
		bipedLeftArm.xRot -= Mth.sin(ageInTicks * 0.067F) * 0.05F;
		copy(bipedLeftLeg, bipedLeftThigh);
		copy(bipedLeftLeg, bipedLeftFoot);
		copy(bipedRightLeg, bipedRightThigh);
		copy(bipedRightLeg, bipedRightFoot);
		follow(Mane, bipedBody);
		follow(trapezius, bipedBody);
		copy(bipedLeftArm, bipedLeftForearm);
		copy(bipedRightArm, bipedRightForearm);
		follow(armour, bipedBody);
		copy(bipedHead, helmet);
		copy(bipedHead, warlordhelm);
	}

	/** Same angles and pivot (1.12.2 joinBlocks2 / copyModelAngles) */
	private static void copy(ModelPart from, ModelPart to)
	{
		to.xRot = from.xRot;
		to.yRot = from.yRot;
		to.zRot = from.zRot;
		to.x = from.x;
		to.y = from.y;
		to.z = from.z;
	}

	/** Same angles only (1.12.2 joinBlocks) */
	private static void follow(ModelPart model, ModelPart anchor)
	{
		model.xRot = anchor.xRot;
		model.yRot = anchor.yRot;
		model.zRot = anchor.zRot;
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, float r, float g, float b, float a)
	{
		for (ModelPart part : parts)
			part.render(poseStack, consumer, light, overlay, r, g, b, a);
	}

	/** Weapons sit in the fist at the end of the forearm, which is longer than a player's */
	@Override
	public void translateToHand(HumanoidArm arm, PoseStack poseStack)
	{
		ModelPart forearm = arm == HumanoidArm.RIGHT ? bipedRightForearm : bipedLeftForearm;
		forearm.translateAndRotate(poseStack);
		poseStack.translate(arm == HumanoidArm.RIGHT ? -1F / 16F : 1F / 16F, 8F / 16F, 0F);
	}
}
