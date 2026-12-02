/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import com.mojang.blaze3d.vertex.PoseStack;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.ForgeBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** The bed of coals in a forge, rising with the fuel and glowing while lit (1.12.2 TileEntityForgeRenderer) */
public class ForgeRenderer implements BlockEntityRenderer<ForgeBlockEntity> {

	private static final ResourceLocation COAL = MineFantasyReforged.id("block/coal_fuel");
	private static final ResourceLocation COAL_LIT = MineFantasyReforged.id("block/coal_fuel_active");

	public ForgeRenderer(BlockEntityRendererProvider.Context context)
	{
	}

	@Override
	public void render(ForgeBlockEntity forge, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		if (forge.getFuel() <= 0 || forge.getMaxFuel() <= 0)
			return;
		float height = 1F + 3F * Math.min(1F, forge.getFuel() / forge.getMaxFuel());
		boolean lit = forge.isLit();
		QuadHelper.topQuad(poseStack, buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS)),
				QuadHelper.sprite(lit ? COAL_LIT : COAL), 0.5F, 0.5F, 15.5F, 15.5F, height, 0xFFFFFF, 255,
				lit ? LightTexture.FULL_BRIGHT : light);
	}
}
