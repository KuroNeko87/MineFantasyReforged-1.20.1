/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.client.ClientHooks;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Opens the research tree (1.12.2 ItemResearchBook). Stays in the grid when used in crafting. */
public class ResearchBookItem extends MFRItem {

	public ResearchBookItem(Properties properties)
	{
		super(properties.stacksTo(1), MFRRarity.UNCOMMON);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		if (player instanceof ServerPlayer serverPlayer)
			MFRNetwork.syncPlayerData(serverPlayer);
		else
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::openResearchBook);
		return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
	}

	@Override
	public boolean hasCraftingRemainingItem(ItemStack stack)
	{
		return true;
	}

	@Override
	public ItemStack getCraftingRemainingItem(ItemStack stack)
	{
		return stack.copyWithCount(1);
	}
}
