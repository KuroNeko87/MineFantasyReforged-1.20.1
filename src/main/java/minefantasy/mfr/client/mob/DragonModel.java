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
import minefantasy.mfr.mob.DragonEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Dragons in flight and on foot (1.12.2 ModelDragon and its frost, venom and ash variants' setRotationAngles): the
 * head follows the look, the jaw opens to roar and breathe, the wings beat while hovering, sweep with speed and fold
 * in a glide or on the ground, where the legs walk.
 */
public class DragonModel extends EntityModel<DragonEntity> {

	public enum Kind {
		RED("red", DragonLayers::createRed, "body", "body/neckbase/neckmid/neckend/headback",
				"body/neckbase/neckmid/neckend/headback/lowerjaw", -0.045553093477052F, -1F),
		FROST("frost", DragonLayers::createFrost, "body", "body/neckbase/neckmid/neckend/headback",
				"body/neckbase/neckmid/neckend/headback/mouthback_move_this_to_open_mouth", -3.141F / 9F, 1F),
		VENOM("venom", DragonLayers::createVenom, "body", "body/neckbase/neckmid/neckend/headback",
				"body/neckbase/neckmid/neckend/headback/shape151/lowerjawback/lowerjaw", 0.045553093477052F, 1F),
		ASH("ash", DragonLayers::createAsh, "bodyfront", "bodyfront/neck1/neck2/neck3/head1",
				"bodyfront/neck1/neck2/neck3/head1/mouthback_move_to_open", -3.141F / 9F, 1F);

		public final ModelLayerLocation layer;
		public final Supplier<LayerDefinition> definition;
		final String body, head, jaw;
		final float jawBase, jawSign;

		Kind(String name, Supplier<LayerDefinition> definition, String body, String head, String jaw, float jawBase, float jawSign)
		{
			this.layer = new ModelLayerLocation(MineFantasyReforged.id("dragon_" + name), "main");
			this.definition = definition;
			this.body = body;
			this.head = head;
			this.jaw = jaw;
			this.jawBase = jawBase;
			this.jawSign = jawSign;
		}
	}

	private static final float BODY_PITCH = 0.5462880558742251F;

	private final ModelPart root;
	private final Kind kind;
	private final ModelPart body, head, jaw, wingRight, wingLeft;
	@Nullable
	private final ModelPart upperArmRight, upperArmLeft, hipRight, hipLeft, shoulderA, shoulderB;

	public DragonModel(ModelPart root, Kind kind)
	{
		this.root = root;
		this.kind = kind;
		this.body = find(root, kind.body);
		this.head = find(root, kind.head);
		this.jaw = find(root, kind.jaw);
		this.wingRight = find(root, kind.body + "/wingshoulderright");
		this.wingLeft = find(root, kind.body + "/wingshoulderleft");
		if (kind == Kind.ASH)
		{
			this.upperArmRight = this.upperArmLeft = this.shoulderA = this.shoulderB = null;
			this.hipRight = find(root, "bodyfront/tail1/thighr");
			this.hipLeft = find(root, "bodyfront/tail1/thighl");
		}
		else
		{
			this.upperArmRight = find(root, "body/wingshoulderright/wingupperarmright");
			this.upperArmLeft = find(root, "body/wingshoulderleft/wingupperarmleft");
			this.hipRight = find(root, "body/tail1/righthip");
			this.hipLeft = find(root, "body/tail1/lefthip");
			this.shoulderA = find(root, "body/shoulderleft_1");
			this.shoulderB = find(root, "body/shoulderleft");
		}
	}

	private static ModelPart find(ModelPart root, String path)
	{
		ModelPart part = root;
		for (String name : path.split("/"))
			part = part.getChild(name);
		return part;
	}

	@Override
	public void setupAnim(DragonEntity dragon, float step1, float step2, float age, float yaw, float pitch)
	{
		root.getAllParts().forEach(ModelPart::resetPose);
		float jawAngle = (float) Math.toRadians(dragon.getJawMove());
		head.xRot = pitch * Mth.DEG_TO_RAD;
		head.yRot = yaw * Mth.DEG_TO_RAD;
		jaw.xRot = kind.jawBase + kind.jawSign * jawAngle;
		float walk = Mth.cos(step1 * 0.6662F) * 1.4F * step2;
		float walkOpposite = Mth.cos(step1 * 0.6662F + Mth.PI) * 1.4F * step2;
		if (!dragon.isTerrestrial())
		{
			body.xRot = dragon.onGround() ? BODY_PITCH : 0.546F - (float) Math.toRadians(dragon.getVertTailAngle());
			Vec3 motion = dragon.getDeltaMovement();
			float flap;
			if (motion.y < -0.01D)
				flap = 0F; // glide
			else if (motion.x == 0D && motion.z == 0D)
				flap = (float) Math.toRadians(dragon.getWingFlap()); // hover
			else
				flap = walk;
			if (kind == Kind.ASH)
			{
				wingLeft.zRot = flap * 0.25F;
				wingRight.zRot = -(flap * 0.25F);
				wingLeft.xRot = 0.5F;
				wingRight.xRot = 0.5F;
			}
			else
			{
				wingRight.zRot = flap * 0.75F;
				wingLeft.zRot = -(flap * 0.75F);
				upperArmRight.zRot = flap * 0.25F;
				upperArmLeft.zRot = -(flap * 0.25F);
			}
		}
		else
		{
			body.xRot = BODY_PITCH;
			hipRight.xRot = walk;
			hipLeft.xRot = walkOpposite;
			if (kind == Kind.ASH)
			{
				if (dragon.onGround())
				{
					wingRight.zRot = (float) -Math.toRadians(40);
					wingLeft.zRot = (float) Math.toRadians(40);
					wingLeft.xRot = walkOpposite;
					wingRight.xRot = walk;
				}
			}
			else
			{
				wingRight.zRot = (float) -Math.toRadians(40);
				wingLeft.zRot = (float) Math.toRadians(40);
				shoulderA.xRot = walkOpposite;
				shoulderB.xRot = walk;
			}
		}
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, float r, float g, float b, float a)
	{
		body.render(poseStack, consumer, light, overlay, r, g, b, a);
	}
}
