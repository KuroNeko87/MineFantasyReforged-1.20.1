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
import net.minecraft.world.level.Level;

/** A packed parachute (1.12.2 ItemParachute): right-click, ideally mid-fall, to open it and hang from it */
public class ParachuteItem extends MFRItem {

	public ParachuteItem(Properties properties)
	{
		super(properties.stacksTo(1));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (player.isPassenger())
			return InteractionResultHolder.pass(stack);
		if (!level.isClientSide)
		{
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.HORSE_SADDLE, SoundSource.PLAYERS, 1F, 1F);
			ParachuteEntity chute = new ParachuteEntity(level, player.getX(), player.getY(), player.getZ());
			chute.setYRot(player.getYRot());
			chute.setDeltaMovement(player.getDeltaMovement());
			level.addFreshEntity(chute);
			player.startRiding(chute);
			if (!player.getAbilities().instabuild)
				stack.shrink(1);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
