/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** 1.12.2 ItemBaseMFR: a plain item with an MFR rarity (POOR and UNIQUE included) */
public class MFRItem extends Item {

	protected final MFRRarity mfrRarity;

	public MFRItem(Properties properties)
	{
		this(properties, MFRRarity.COMMON);
	}

	public MFRItem(Properties properties, MFRRarity rarity)
	{
		super(properties);
		this.mfrRarity = rarity;
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return MaterialHelper.getRarity(stack, mfrRarity);
	}
}
