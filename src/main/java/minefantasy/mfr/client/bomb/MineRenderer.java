/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bomb;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import minefantasy.mfr.bomb.MineEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** A mine lies flat on the ground, drawn as its item (1.12.2 RenderMine) */
public class MineRenderer extends EntityRenderer<MineEntity> {

	private final ItemRenderer items;

	public MineRenderer(EntityRendererProvider.Context context)
	{
		super(context);
		this.items = context.getItemRenderer();
		this.shadowRadius = 0.2F;
	}

	@Override
	public void render(MineEntity mine, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light)
	{
		poseStack.pushPose();
		poseStack.translate(0D, 0.03D, 0D);
		poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
		poseStack.mulPose(Axis.XP.rotationDegrees(90F));
		poseStack.scale(0.75F, 0.75F, 0.75F);
		items.renderStatic(mine.getItem(), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, mine.level(), mine.getId());
		poseStack.popPose();
		super.render(mine, yaw, partialTick, poseStack, buffers, light);
	}

	@Override
	@SuppressWarnings("deprecation")
	public ResourceLocation getTextureLocation(MineEntity mine)
	{
		return TextureAtlas.LOCATION_BLOCKS;
	}
}
