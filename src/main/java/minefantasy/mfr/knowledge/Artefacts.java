/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Artefacts: items that teach research when studied at the research bench (1.12.2 ResearchArtefacts, which used
 * "Artefact-research" ore dictionary names). Here an item is an artefact of a research when it is in the item tag
 * {@code minefantasyreforged:artefacts/<research>}, so datapacks can add or remove them.
 */
public final class Artefacts {

	public static final String TAG_PREFIX = "artefacts/";

	private Artefacts() {}

	/** Research entries this item can teach */
	public static List<KnowledgeEntry> getResearch(ItemStack stack)
	{
		if (stack.isEmpty())
			return List.of();
		return stack.getTags()
				.map(TagKey::location)
				.filter(id -> id.getNamespace().equals(MineFantasyReforged.MOD_ID) && id.getPath().startsWith(TAG_PREFIX))
				.map(id -> KnowledgeRegistry.get(id.getPath().substring(TAG_PREFIX.length())))
				.filter(entry -> entry != null)
				.toList();
	}

	public static boolean isArtefact(ItemStack stack)
	{
		return !getResearch(stack).isEmpty();
	}

	/** Seconds-ish of study (bench clicks) an item needs: 10 unless the item says otherwise (ancient jewels) */
	public static int getStudyTime(ItemStack stack)
	{
		Item item = stack.getItem();
		if (item instanceof IArtefact artefact)
			return artefact.getStudyTime(stack);
		return 10;
	}
}
