/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import minefantasy.mfr.block.AnvilBlock;
import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.item.MaterialComponentItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.Tags;

/**
 * Items on the anvil (1.12.2 TileEntityAnvilRenderer): the grid laid out small on the face while nothing is being
 * worked, otherwise the piece being forged (or the finished one), glowing with the metal's heat.
 */
public class AnvilRenderer implements BlockEntityRenderer<AnvilBlockEntity> {

	private final ItemRenderer itemRenderer;

	public AnvilRenderer(BlockEntityRendererProvider.Context context)
	{
		this.itemRenderer = context.getItemRenderer();
	}

	@Override
	public void render(AnvilBlockEntity anvil, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		Direction facing = anvil.getBlockState().getValue(AnvilBlock.FACING);
		ItemStack output = anvil.getInventory().getStackInSlot(AnvilBlockEntity.OUTPUT);
		if (anvil.getProgress() <= 0 && output.isEmpty())
		{
			poseStack.pushPose();
			poseStack.translate(0.5, 0, 0.5);
			poseStack.mulPose(Axis.YP.rotationDegrees(gridRotation(facing)));
			poseStack.translate(-0.5, 0, -0.5);
			for (int i = 0; i < AnvilBlockEntity.WIDTH; i++)
				for (int j = 0; j < AnvilBlockEntity.HEIGHT; j++)
				{
					ItemStack stack = anvil.getInventory().getStackInSlot(i + j * AnvilBlockEntity.WIDTH);
					if (stack.isEmpty())
						continue;
					poseStack.pushPose();
					poseStack.translate(0.25 + i / 10.0, 0.82, 0.35 + j / 10.0);
					poseStack.mulPose(Axis.XP.rotationDegrees(90));
					poseStack.mulPose(Axis.ZP.rotationDegrees(90));
					poseStack.scale(0.075F, 0.075F, 0.075F);
					itemRenderer.renderStatic(stack, ItemDisplayContext.NONE, light, overlay, poseStack, buffers, anvil.getLevel(), 0);
					poseStack.popPose();
				}
			poseStack.popPose();
			return;
		}
		ItemStack shown = !output.isEmpty() ? output : anvil.getResultStack();
		if (shown.isEmpty() || shown.getItem() instanceof BlockItem)
			return;
		if (!Heatable.isHot(shown))
			shown = Heatable.createHot(shown, anvil.calcAverageTemp());
		float[] place = resultPlace(facing);
		float scale = resultScale(Heatable.unwrap(shown));
		poseStack.pushPose();
		poseStack.translate(place[0], 0.83, place[1]);
		poseStack.mulPose(Axis.XP.rotationDegrees(90));
		poseStack.mulPose(Axis.ZP.rotationDegrees(place[2]));
		poseStack.scale(scale, scale, scale);
		itemRenderer.renderStatic(shown, ItemDisplayContext.NONE, light, overlay, poseStack, buffers, anvil.getLevel(), 0);
		poseStack.popPose();
	}

	/** 1.12.2 grid rotations: north 0, south 180, west 90, east 270 */
	private static float gridRotation(Direction facing)
	{
		return switch (facing)
		{
			case SOUTH -> 180F;
			case WEST -> 90F;
			case EAST -> 270F;
			default -> 0F;
		};
	}

	/** x, z and spin of the worked piece (1.12.2 renderResultStack) */
	private static float[] resultPlace(Direction facing)
	{
		return switch (facing)
		{
			case SOUTH -> new float[] {0.4F, 0.5F, 300F};
			case WEST -> new float[] {0.5F, 0.4F, 30F};
			case EAST -> new float[] {0.5F, 0.6F, 210F};
			default -> new float[] {0.6F, 0.5F, 120F};
		};
	}

	private static float resultScale(ItemStack stack)
	{
		if (stack.getItem() instanceof MaterialComponentItem)
			return stack.getItem().getDescriptionId().contains("head") ? 0.25F : 0.4F;
		if (stack.is(Tags.Items.INGOTS))
			return 0.25F;
		return 0.5F;
	}
}
