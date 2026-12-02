/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import com.mojang.blaze3d.vertex.PoseStack;
import minefantasy.mfr.block.TroughBlock;
import minefantasy.mfr.blockentity.TroughBlockEntity;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** The water in a trough, in the biome's water colour (1.12.2 TileEntityTroughRenderer) */
public class TroughRenderer implements BlockEntityRenderer<TroughBlockEntity> {

	private static final ResourceLocation WATER = new ResourceLocation("block/water_still");

	public TroughRenderer(BlockEntityRendererProvider.Context context)
	{
	}

	@Override
	public void render(TroughBlockEntity trough, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		if (trough.getFill() <= 0 || trough.getCapacity() <= 0)
			return;
		float height = 1F + 5.5F * Math.min(1F, trough.getFill() / (float) trough.getCapacity());
		boolean northSouth = trough.getBlockState().getValue(TroughBlock.FACING).getAxis() == Direction.Axis.Z;
		int colour = trough.getLevel() != null ? BiomeColors.getAverageWaterColor(trough.getLevel(), trough.getBlockPos()) : 0x3F76E4;
		QuadHelper.topQuad(poseStack, buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS)),
				QuadHelper.sprite(WATER), northSouth ? 1F : 3F, northSouth ? 3F : 1F, northSouth ? 15F : 13F, northSouth ? 13F : 15F,
				height, colour, 200, light);
	}
}
