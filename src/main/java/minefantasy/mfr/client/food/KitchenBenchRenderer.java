/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.food;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.KitchenBenchBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Grime on top of a kitchen bench, as thick as the bench is dirty (1.12.2 TileEntityKitchenBenchRenderer) */
public class KitchenBenchRenderer implements BlockEntityRenderer<KitchenBenchBlockEntity> {

	private static final ResourceLocation DIRT = MineFantasyReforged.id("block/dirty_overlay");

	public KitchenBenchRenderer(BlockEntityRendererProvider.Context context)
	{
	}

	@Override
	public void render(KitchenBenchBlockEntity bench, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		float alpha = Math.min(1F, bench.getDirt() / KitchenBenchBlockEntity.getMaxDirt());
		if (alpha <= 0)
			return;
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(DIRT);
		VertexConsumer buffer = buffers.getBuffer(RenderType.translucent());
		Matrix4f matrix = poseStack.last().pose();
		float y = 1.0005F;
		int a = (int) (alpha * 255);
		vertex(buffer, matrix, 0, y, 0, sprite.getU0(), sprite.getV0(), a, light);
		vertex(buffer, matrix, 0, y, 1, sprite.getU0(), sprite.getV1(), a, light);
		vertex(buffer, matrix, 1, y, 1, sprite.getU1(), sprite.getV1(), a, light);
		vertex(buffer, matrix, 1, y, 0, sprite.getU1(), sprite.getV0(), a, light);
	}

	private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float z, float u, float v, int alpha, int light)
	{
		buffer.vertex(matrix, x, y, z).color(255, 255, 255, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
				.normal(0, 1, 0).endVertex();
	}
}
