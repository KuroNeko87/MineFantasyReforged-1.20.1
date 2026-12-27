/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Draws a flat, upward facing textured quad from the block atlas (forge coals, trough water) */
final class QuadHelper {

	private QuadHelper() {}

	static TextureAtlasSprite sprite(ResourceLocation texture)
	{
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
	}

	/** Coordinates in block pixels (0-16) */
	static void topQuad(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite sprite, float x0, float z0, float x1, float z1,
			float y, int colour, int alpha, int light)
	{
		Matrix4f pose = poseStack.last().pose();
		Matrix3f normal = poseStack.last().normal();
		int r = colour >> 16 & 255;
		int g = colour >> 8 & 255;
		int b = colour & 255;
		float u0 = sprite.getU(x0);
		float u1 = sprite.getU(x1);
		float v0 = sprite.getV(z0);
		float v1 = sprite.getV(z1);
		float px0 = x0 / 16F, px1 = x1 / 16F, pz0 = z0 / 16F, pz1 = z1 / 16F, py = y / 16F;
		vertex(consumer, pose, normal, px0, py, pz0, r, g, b, alpha, u0, v0, light);
		vertex(consumer, pose, normal, px0, py, pz1, r, g, b, alpha, u0, v1, light);
		vertex(consumer, pose, normal, px1, py, pz1, r, g, b, alpha, u1, v1, light);
		vertex(consumer, pose, normal, px1, py, pz0, r, g, b, alpha, u1, v0, light);
	}

	private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float x, float y, float z,
			int r, int g, int b, int a, float u, float v, int light)
	{
		consumer.vertex(pose, x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
				.normal(normal, 0F, 1F, 0F).endVertex();
	}
}
