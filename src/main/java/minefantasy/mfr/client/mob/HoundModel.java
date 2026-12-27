/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.client.mob;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.mob.HoundEntity;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.List;

/** Hounds (1.12.2 ModelHound): a rangier wolf with a jaw, sitting, trotting, running and shaking off water like one */
public class HoundModel extends AgeableListModel<HoundEntity> {

	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MineFantasyReforged.id("hound"), "main");

	private final ModelPart Collar, Body, Mane, Leg1, Leg2, Leg3, Leg4, Tail, Ear1, Ear2, Jaw, Nose, WolfHead;
	private final List<ModelPart> head;

	public HoundModel(ModelPart root)
	{
		super(false, 5F, 2F);
		this.Collar = root.getChild("collar");
		this.Body = root.getChild("body");
		this.Mane = root.getChild("mane");
		this.Leg1 = root.getChild("leg1");
		this.Leg2 = root.getChild("leg2");
		this.Leg3 = root.getChild("leg3");
		this.Leg4 = root.getChild("leg4");
		this.Tail = root.getChild("tail");
		this.Ear1 = root.getChild("ear1");
		this.Ear2 = root.getChild("ear2");
		this.Jaw = root.getChild("jaw");
		this.Nose = root.getChild("nose");
		this.WolfHead = root.getChild("wolfhead");
		this.head = List.of(WolfHead, Collar, Ear1, Ear2, Jaw, Nose);
	}

	/** Converted from ModelHound by tools/convert_models.py */
	public static LayerDefinition createBodyLayer()
	{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(20, 24).mirror(false).addBox(-3.5F, -3.5F, 0.5F, 7F, 7F, 1F), PartPose.offsetAndRotation(-1F, 12.5F, -7F, 0F, 0F, 0F));
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(38, 17).mirror(false).addBox(-4F, -2F, -3F, 6F, 8F, 7F), PartPose.offsetAndRotation(-1F, 15F, 3F, 1.570796F, 0F, 0F));
		root.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(32, 0).mirror(false).addBox(-4F, -3F, -4F, 8F, 8F, 8F), PartPose.offsetAndRotation(0F, 14F, -3F, 1.570796F, 0F, 0F));
		root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(0, 18).mirror(false).addBox(-3F, 0F, -2F, 3F, 8F, 3F), PartPose.offsetAndRotation(-1.5F, 16F, 7F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(0, 18).mirror(false).addBox(0F, 0F, -2F, 3F, 8F, 3F), PartPose.offsetAndRotation(-0.5F, 16F, 7F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(0, 18).mirror(false).addBox(-3F, 0F, -1F, 3F, 8F, 3F), PartPose.offsetAndRotation(-1.5F, 16F, -4F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(0, 18).mirror(false).addBox(0F, 0F, -1F, 3F, 8F, 3F), PartPose.offsetAndRotation(-0.5F, 16F, -4F, 0F, 0F, 0F));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 27).mirror(false).addBox(-1F, 0F, -1F, 2F, 3F, 2F), PartPose.offsetAndRotation(-1F, 13F, 8F, 1.130069F, 0F, 0F));
		root.addOrReplaceChild("ear1", CubeListBuilder.create().texOffs(16, 11).mirror(false).addBox(-3F, -6F, 0F, 2F, 5F, 1F), PartPose.offsetAndRotation(-1F, 12.5F, -7F, 0F, 0F, 0F));
		root.addOrReplaceChild("ear2", CubeListBuilder.create().texOffs(16, 11).mirror().addBox(1F, -6F, 0F, 2F, 5F, 1F), PartPose.offsetAndRotation(-1F, 12.5F, -7F, 0F, 0F, 0F));
		root.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(12, 17).mirror(false).addBox(-1.5F, 2F, -7F, 3F, 1F, 4F), PartPose.offsetAndRotation(-1F, 12.5F, -7F, 0F, 0F, 0F));
		root.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(0, 11).mirror(false).addBox(-1.5F, 0F, -7F, 3F, 2F, 4F), PartPose.offsetAndRotation(-1F, 12.5F, -7F, 0F, 0F, 0F));
		root.addOrReplaceChild("wolfhead", CubeListBuilder.create().texOffs(0, 0).mirror(false).addBox(-3F, -3F, -3F, 6F, 6F, 5F), PartPose.offsetAndRotation(-1F, 12.5F, -7F, 0F, 0F, 0F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	protected Iterable<ModelPart> headParts()
	{
		return head;
	}

	@Override
	protected Iterable<ModelPart> bodyParts()
	{
		return List.of(Body, Leg1, Leg2, Leg3, Leg4, Tail, Mane);
	}

	/** Sitting or walking, wagging, tilting the head and shaking (1.12.2 setLivingAnimations) */
	@Override
	public void prepareMobModel(HoundEntity hound, float step1, float step2, float partialTick)
	{
		float walk1 = Mth.cos(step1 * 0.6662F + Mth.PI) * 1.4F * step2;
		float walk2 = Mth.cos(step1 * 0.6662F) * 1.4F * step2;
		Tail.yRot = hound.isAngry() ? 0F : walk2;
		if (hound.isInSittingPose())
		{
			Mane.setPos(-1F, 16F, -2F);
			Mane.xRot = Mth.PI * 2F / 5F;
			Mane.yRot = 0F;
			Body.setPos(0F, 18F, 0F);
			Body.xRot = Mth.PI / 4F;
			Tail.setPos(-1F, 21F, 6F);
			Leg1.setPos(-2.5F, 22F, 2F);
			Leg1.xRot = Mth.PI * 3F / 2F;
			Leg2.setPos(0.5F, 22F, 2F);
			Leg2.xRot = Mth.PI * 3F / 2F;
			Leg3.xRot = 5.811947F;
			Leg3.setPos(-2.49F, 17F, -4F);
			Leg4.xRot = 5.811947F;
			Leg4.setPos(0.51F, 17F, -4F);
		}
		else
		{
			Body.setPos(0F, 14F, 2F);
			Body.xRot = Mth.PI / 2F;
			Mane.setPos(-1F, 14F, -2F);
			Mane.xRot = Body.xRot;
			Tail.setPos(-1F, 12F, 8F);
			Leg1.setPos(-2.5F, 16F, 7F);
			Leg2.setPos(0.5F, 16F, 7F);
			Leg3.setPos(-2.5F, 16F, -4F);
			Leg4.setPos(0.5F, 16F, -4F);
			if (hound.isBaby() || hound.isSprinting())
			{
				// galloping
				Leg1.xRot = walk1;
				Leg2.xRot = walk1;
				Leg3.xRot = walk2;
				Leg4.xRot = walk2;
			}
			else
			{
				Leg2.xRot = walk1;
				Leg3.xRot = walk1;
				Leg1.xRot = walk2;
				Leg4.xRot = walk2;
			}
		}
		float tilt = hound.getHeadRollAngle(partialTick) + hound.getBodyRollAngle(partialTick, 0F);
		for (ModelPart part : head)
			part.zRot = tilt;
		Mane.zRot = hound.getBodyRollAngle(partialTick, -0.08F);
		Body.zRot = hound.getBodyRollAngle(partialTick, -0.16F);
		Tail.zRot = hound.getBodyRollAngle(partialTick, -0.2F);
	}

	@Override
	public void setupAnim(HoundEntity hound, float step1, float step2, float age, float yaw, float pitch)
	{
		for (ModelPart part : head)
		{
			part.xRot = pitch * Mth.DEG_TO_RAD;
			part.yRot = yaw * Mth.DEG_TO_RAD;
		}
		Tail.xRot = hound.getTailAngle();
	}
}
