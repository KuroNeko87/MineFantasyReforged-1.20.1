/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.knowledge.IArtefact;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.world.item.ItemStack;

/**
 * Ancient jewels (1.12.2 ItemJewel): rare dungeon loot that teaches mythic metallurgy at the research bench. Which
 * research a jewel teaches is the item tag minefantasyreforged:artefacts/*; loot tables come with the structures (M8).
 */
public class JewelItem extends MFRItem implements IArtefact {

	private final int studyTime;

	public JewelItem(Properties properties, MFRRarity rarity, int studyTime)
	{
		super(properties, rarity);
		this.studyTime = studyTime;
	}

	@Override
	public int getStudyTime(ItemStack stack)
	{
		return studyTime > 0 ? studyTime : 10;
	}
}
