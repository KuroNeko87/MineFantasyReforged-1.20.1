/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Creative tools that build an ancient forge, ancient altar or dwarven stronghold at the clicked column (1.12.2
 * ItemWorldGenPlacer), if it fits there.
 */
public class WorldGenPlacerItem extends MFRItem {

	private final MFRStructureFeature.Kind kind;

	public WorldGenPlacerItem(Properties properties, MFRStructureFeature.Kind kind)
	{
		super(properties, MFRRarity.EPIC);
		this.kind = kind;
	}

	@Override
	public InteractionResult useOn(UseOnContext context)
	{
		if (context.getPlayer() == null || !context.getPlayer().mayUseItemAt(context.getClickedPos(), context.getClickedFace(), context.getItemInHand()))
			return InteractionResult.FAIL;
		if (!context.getLevel().isClientSide && !MFRStructureFeature.placeAt(context.getLevel(), context.getLevel().random, context.getClickedPos(), kind))
			context.getPlayer().displayClientMessage(Component.literal("It doesn't fit here").withStyle(ChatFormatting.RED), true);
		return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
	}
}
