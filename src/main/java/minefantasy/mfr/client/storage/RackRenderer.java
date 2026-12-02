/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.storage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import minefantasy.mfr.storage.RackBlock;
import minefantasy.mfr.storage.RackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Items hung on a tool rack (1.12.2 TileEntityRackRenderer): four hooks along the face, each item tilted 45 degrees;
 * long weapons drawn bigger, hanging over the racks below them.
 */
public class RackRenderer implements BlockEntityRenderer<RackBlockEntity> {

	private static final float START = 2F / 16F;
	private static final float GAP = 4F / 16F;
	private static final float OFFSET = 12F / 16F;

	public RackRenderer(BlockEntityRendererProvider.Context context)
	{
	}

	@Override
	public void render(RackBlockEntity rack, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay)
	{
		Direction facing = rack.getBlockState().hasProperty(RackBlock.FACING) ? rack.getBlockState().getValue(RackBlock.FACING) : Direction.NORTH;
		for (int slot = 0; slot < RackBlockEntity.SLOTS; slot++)
		{
			ItemStack stack = rack.getItem(slot);
			if (stack.isEmpty())
				continue;
			RackBlockEntity.RackProfile profile = RackBlockEntity.getProfile(stack);
			float scale = profile.scale();
			float rotation = -45F + profile.rotation();
			float y = 0.3F + profile.offsetY();
			float x, z;
			boolean special = profile != RackBlockEntity.RackProfile.DEFAULT || stack.getItem() instanceof minefantasy.mfr.weapon.WeaponItem;
			// 1.12.2 TileEntityRackRenderer, with IRackItem offsets
			switch (facing)
			{
				case EAST ->
				{
					x = 17F / 16F - profile.offsetX();
					z = START - slot * GAP + OFFSET;
				}
				case WEST ->
				{
					x = -1F / 16F + profile.offsetX();
					z = START + slot * GAP;
				}
				case SOUTH ->
				{
					x = START + slot * GAP;
					z = (special ? -8F : -9F) / 16F + profile.offsetZ();
				}
				default ->
				{
					x = START - slot * GAP + OFFSET;
					z = 24F / 16F - profile.offsetZ();
				}
			}
			boolean flip = profile.flip() && facing.getAxis() == Direction.Axis.X;
			poseStack.pushPose();
			poseStack.translate(x, y, z);
			poseStack.mulPose(Axis.YP.rotationDegrees(90F + horizontalAngle(flip ? facing.getOpposite() : facing)));
			poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));
			poseStack.scale(scale, scale, 1F);
			poseStack.scale(0.85F, 0.85F, 0.85F);
			poseStack.translate(-0.9375F, -0.3625F, 0F);
			// bows turn about their middle so the string faces out from the wall
			if (stack.getItem() instanceof BowItem)
				poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
			Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
					poseStack, buffers, rack.getLevel(), (int) rack.getBlockPos().asLong() + slot);
			poseStack.popPose();
		}
	}

	/** 1.12.2 EnumFacing.getHorizontalAngle: south 0, west 90, north 180, east 270 */
	private static float horizontalAngle(Direction facing)
	{
		return facing.toYRot();
	}

	@Override
	public boolean shouldRenderOffScreen(RackBlockEntity rack)
	{
		return true;
	}
}
