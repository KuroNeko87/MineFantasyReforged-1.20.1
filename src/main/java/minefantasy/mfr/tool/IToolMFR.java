/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import net.minecraft.world.item.ItemStack;

/** An item that works as a crafting tool on the MFR benches (1.12.2 api.tool.IToolMFR) */
public interface IToolMFR {

	Tool getToolType(ItemStack stack);

	/** Crafter tier: recipes ask for a minimum tier */
	int getCrafterTier(ItemStack stack);

	/** Progress added per hit */
	float getCrafterEfficiency(ItemStack stack);
}
