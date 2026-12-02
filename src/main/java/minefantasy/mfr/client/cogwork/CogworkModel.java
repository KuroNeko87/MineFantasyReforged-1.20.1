/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.cogwork;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.cogwork.CogworkEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The cogwork suit (1.12.2 ModelCogwork): a biped one pixel bigger all round, with a helmet, pack, pauldrons and boots */
public class CogworkModel extends HumanoidModel<CogworkEntity> {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("cogwork"), "main");
	private static final float PAULDRON = 0.2792527F;

	public CogworkModel(ModelPart root)
	{
		super(root);
	}

	/** Boxes copied from ModelCogwork (scale 1, every part 2 pixels higher than a player's) */
	public static LayerDefinition createLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation grow = new CubeDeformation(1F);
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8, 8, 8, grow),
				PartPose.offset(0F, -2F, 0F));
		head.addOrReplaceChild("head_armour", CubeListBuilder.create().texOffs(78, 0).addBox(-4.5F, -8.5F, -4.5F, 9, 9, 9, grow), PartPose.ZERO);
		PartDefinition hat = root.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
				.addBox(-4F, -8F, -4F, 8, 8, 8, new CubeDeformation(1.5F)), PartPose.offset(0F, -2F, 0F));
		hat.addOrReplaceChild("head_mask", CubeListBuilder.create().texOffs(76, 18).addBox(-2F, -3.5F, -6.5F, 4, 5, 3, grow), PartPose.ZERO);
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4F, 0F, -2F, 8, 12, 4, grow),
				PartPose.offset(0F, -2F, 0F));
		body.addOrReplaceChild("body_armour", CubeListBuilder.create().texOffs(0, 32).addBox(-4.5F, -0.5F, -4F, 9, 13, 8, grow), PartPose.ZERO);
		body.addOrReplaceChild("body_back", CubeListBuilder.create().texOffs(34, 32).addBox(-3.5F, -0.5F, 4F, 7, 9, 3, grow), PartPose.ZERO);
		PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
				.addBox(-3F, -2F, -2F, 4, 12, 4, grow), PartPose.offset(-5F, 0F, 0F));
		rightArm.addOrReplaceChild("right_pauldron", CubeListBuilder.create().texOffs(76, 27).addBox(-5F, -4F, -3F, 5, 5, 6, grow),
				PartPose.rotation(0F, 0F, -PAULDRON));
		rightArm.addOrReplaceChild("right_arm_armour", CubeListBuilder.create().texOffs(76, 38).addBox(-4F, -2.5F, -2.5F, 5, 9, 5, grow),
				PartPose.ZERO);
		PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror()
				.addBox(-1F, -2F, -2F, 4, 12, 4, grow), PartPose.offset(5F, 0F, 0F));
		leftArm.addOrReplaceChild("left_pauldron", CubeListBuilder.create().texOffs(76, 27).mirror().addBox(0F, -4F, -3F, 5, 5, 6, grow),
				PartPose.rotation(0F, 0F, PAULDRON));
		leftArm.addOrReplaceChild("left_arm_armour", CubeListBuilder.create().texOffs(76, 38).mirror()
				.addBox(-1F, -2.5F, -2.5F, 5, 9, 5, grow), PartPose.ZERO);
		PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16)
				.addBox(-2F, 0F, -2F, 4, 8, 4, grow), PartPose.offset(-1.9F, 10F, 0F));
		rightLeg.addOrReplaceChild("right_leg_armour", CubeListBuilder.create().texOffs(56, 16).addBox(-2.5F, -0.5F, -2.5F, 5, 9, 5, grow),
				PartPose.ZERO);
		rightLeg.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(0, 53).addBox(-2F, 0F, -3F, 4, 3, 5, grow),
				PartPose.offset(0F, 10F, 0F));
		PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror()
				.addBox(-2F, 0F, -2F, 4, 8, 4, grow), PartPose.offset(1.9F, 10F, 0F));
		leftLeg.addOrReplaceChild("left_leg_armour", CubeListBuilder.create().texOffs(56, 16).mirror()
				.addBox(-2.5F, -0.5F, -2.5F, 5, 9, 5, grow), PartPose.ZERO);
		leftLeg.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(0, 53).mirror().addBox(-2F, 0F, -3F, 4, 3, 5, grow),
				PartPose.offset(0F, 10F, 0F));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(CogworkEntity suit, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch)
	{
		super.setupAnim(suit, limbSwing, limbSwingAmount, ageInTicks, headYaw, headPitch);
		// HumanoidModel puts the parts back at a player's heights every frame
		head.y = hat.y = -2F;
		body.y = -2F;
		rightArm.y = leftArm.y = 0F;
		rightLeg.y = leftLeg.y = 10F;
	}
}
