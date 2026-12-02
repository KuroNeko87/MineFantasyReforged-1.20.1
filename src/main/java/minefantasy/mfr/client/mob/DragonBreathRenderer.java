/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.mob.DragonBreathEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** A puff of dragon breath, a picture always facing the camera (1.12.2 RenderDragonBreath) */
public class DragonBreathRenderer extends EntityRenderer<DragonBreathEntity> {

	public DragonBreathRenderer(EntityRendererProvider.Context context)
	{
		super(context);
	}

	@Override
	public void render(DragonBreathEntity breath, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light)
	{
		poseStack.pushPose();
		poseStack.scale(2F, 2F, 2F);
		poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
		poseStack.mulPose(Axis.YP.rotationDegrees(180F));
		PoseStack.Pose pose = poseStack.last();
		Matrix4f matrix = pose.pose();
		Matrix3f normal = pose.normal();
		VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(breath)));
		vertex(consumer, matrix, normal, light, -0.5F, -0.25F, 0F, 1F);
		vertex(consumer, matrix, normal, light, 0.5F, -0.25F, 1F, 1F);
		vertex(consumer, matrix, normal, light, 0.5F, 0.75F, 1F, 0F);
		vertex(consumer, matrix, normal, light, -0.5F, 0.75F, 0F, 0F);
		poseStack.popPose();
		super.render(breath, yaw, partialTick, poseStack, buffers, light);
	}

	private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, int light, float x, float y, float u, float v)
	{
		consumer.vertex(matrix, x, y, 0F).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
				.normal(normal, 0F, 1F, 0F).endVertex();
	}

	@Override
	public ResourceLocation getTextureLocation(DragonBreathEntity breath)
	{
		return MineFantasyReforged.id(breath.getBreath().getTexture());
	}
}
