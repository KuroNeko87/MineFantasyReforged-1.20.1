/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.archery;

import com.mojang.blaze3d.vertex.PoseStack;
import minefantasy.mfr.archery.CrossbowItem;
import minefantasy.mfr.archery.CrossbowPartItem;
import minefantasy.mfr.init.MFRItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import javax.annotation.Nullable;

/**
 * Draws a custom crossbow from its parts' item models (1.12.2 RenderCrossbow): stock, muzzle and mod flat, the arms
 * and string turned a quarter about the diagonal so they stand across the stock. The string is drawn back while
 * bolts are loaded.
 */
public class CrossbowRenderer extends BlockEntityWithoutLevelRenderer {

	private static final float DIAGONAL = (float) (1D / Math.sqrt(2D));
	@Nullable
	private static CrossbowRenderer instance;

	private CrossbowRenderer()
	{
		super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
	}

	public static CrossbowRenderer getInstance()
	{
		if (instance == null)
			instance = new CrossbowRenderer();
		return instance;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffer, int light, int overlay)
	{
		ItemRenderer items = Minecraft.getInstance().getItemRenderer();
		pose.pushPose();
		pose.translate(0.5F, 0.5F, 0.5F);
		render(items, CrossbowItem.getPart(stack, CrossbowPartItem.Slot.STOCK), pose, buffer, light, overlay);
		render(items, CrossbowItem.getPart(stack, CrossbowPartItem.Slot.MUZZLE), pose, buffer, light, overlay);
		render(items, CrossbowItem.getPart(stack, CrossbowPartItem.Slot.MOD), pose, buffer, light, overlay);

		pose.pushPose();
		pose.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(90D), -DIAGONAL, DIAGONAL, 0F));
		render(items, CrossbowItem.getPart(stack, CrossbowPartItem.Slot.MECHANISM), pose, buffer, light, overlay);
		boolean loaded = !CrossbowItem.getLoaded(stack).isEmpty();
		render(items, (loaded ? MFRItems.CROSSBOW_STRING_LOADED : MFRItems.CROSSBOW_STRING_UNLOADED).get(), pose, buffer, light, overlay);
		pose.popPose();

		pose.popPose();
	}

	private static void render(ItemRenderer items, @Nullable Item part, PoseStack pose, MultiBufferSource buffer, int light, int overlay)
	{
		if (part != null)
			items.renderStatic(new ItemStack(part), ItemDisplayContext.NONE, light, overlay, pose, buffer, Minecraft.getInstance().level, 0);
	}
}
