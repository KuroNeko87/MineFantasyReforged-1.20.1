/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gadget;

import minefantasy.mfr.item.MFRItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * MFR's spyglass (1.12.2 ItemSpyglass): hold right-click to look through it; sneak-right-click pulls it out to the
 * next length (half, three-quarter and full zoom). Vanilla's own spyglass is a different item.
 */
public class SpyglassItem extends MFRItem {

	private static final String MODE = "mode";

	public SpyglassItem(Properties properties)
	{
		super(properties.stacksTo(1));
	}

	/** 0 short, 1 medium, 2 long */
	public static int getMode(ItemStack stack)
	{
		return stack.getTag() != null ? Math.min(2, Math.max(0, stack.getTag().getInt(MODE))) : 0;
	}

	public float getZoom(ItemStack stack)
	{
		return 0.5F + 0.25F * getMode(stack);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown())
		{
			level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1F, 1F);
			stack.getOrCreateTag().putInt(MODE, (getMode(stack) + 1) % 3);
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public int getUseDuration(ItemStack stack)
	{
		return 72000;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack)
	{
		return UseAnim.SPYGLASS;
	}
}
