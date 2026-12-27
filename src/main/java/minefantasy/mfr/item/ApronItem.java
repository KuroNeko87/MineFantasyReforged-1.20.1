/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.armour.LeatherArmour;
import minefantasy.mfr.armour.MFRArmourItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/**
 * Blacksmith attire (1.12.2 ItemApron, "leather_apron"): light clothing for the chest that keeps a lit forge from
 * setting you on fire. Dyeable like other MFR armour.
 */
public class ApronItem extends MFRArmourItem {

	public ApronItem(Properties properties)
	{
		super(properties, Type.CHESTPLATE, LeatherArmour.APRON);
	}

	public static boolean isWorn(Player player)
	{
		return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ApronItem;
	}
}
