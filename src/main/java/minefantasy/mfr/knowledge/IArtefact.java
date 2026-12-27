/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import net.minecraft.world.item.ItemStack;

/** Items with their own study time at the research bench (1.12.2 IArtefact; the research list is now an item tag) */
public interface IArtefact {

	int getStudyTime(ItemStack stack);
}
