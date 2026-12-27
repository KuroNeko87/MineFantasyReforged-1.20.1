/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.food;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import minefantasy.mfr.blockentity.RoastBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** What's cooking, lying flat on the stove or in the oven, lit by the fire (1.12.2 TileEntityRoastRenderer) */
public class RoastRenderer implements BlockEntityRenderer<RoastBlockEntity> {

	public RoastRenderer(BlockEntityRendererProvider.Context context)
	{
	}

	@Override
	public void render(RoastBlockEntity roast, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		ItemStack stack = roast.getInventory().getStackInSlot(0);
		if (stack.isEmpty())
			return;
		poseStack.pushPose();
		poseStack.translate(0.5, 0.139, 0.5);
		poseStack.mulPose(Axis.XP.rotationDegrees(90));
		poseStack.scale(0.4F, 0.4F, 0.4F);
		Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
				poseStack, buffers, roast.getLevel(), 0);
		poseStack.popPose();
	}
}
