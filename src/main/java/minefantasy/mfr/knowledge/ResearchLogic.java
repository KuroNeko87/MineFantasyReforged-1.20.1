/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import minefantasy.mfr.config.MFRConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Research unlock rules (1.12.2 ResearchLogic + the logic half of InformationBase) */
public final class ResearchLogic {

	private ResearchLogic() {}

	public static boolean easyResearch()
	{
		return MFRConfig.get(MFRConfig.EASY_RESEARCH);
	}

	/** Pre-unlocked entries need no research (perks always do) */
	public static boolean isPreUnlocked(KnowledgeEntry entry)
	{
		return !entry.isPerk() && (MFRConfig.get(MFRConfig.UNLOCK_ALL_RESEARCH) || entry.startsUnlocked());
	}

	/** Bought from the research book instead of studied at the bench */
	public static boolean isEasy(KnowledgeEntry entry)
	{
		return entry.isPerk() || entry.getArtefactCount() == 0 || easyResearch();
	}

	public static boolean hasUnlocked(Player player, KnowledgeEntry entry)
	{
		if (isPreUnlocked(entry))
			return entry.getParent() == null || hasUnlocked(player, entry.getParent());
		return PlayerData.get(player).hasResearch(entry.getName());
	}

	/** Unknown names count as unlocked, so recipes asking for research from a missing addon still work */
	public static boolean hasUnlocked(Player player, String name)
	{
		KnowledgeEntry entry = KnowledgeRegistry.get(name);
		return entry == null || hasUnlocked(player, entry);
	}

	/** Creative players bypass research (1.12.2 getResearchCheck) */
	public static boolean check(Player player, KnowledgeEntry entry)
	{
		return player.isCreative() || hasUnlocked(player, entry);
	}

	/** The parent is unlocked, or there is none */
	public static boolean canUnlock(Player player, KnowledgeEntry entry)
	{
		return entry.getParent() == null || hasUnlocked(player, entry.getParent());
	}

	public static boolean canPurchase(Player player, KnowledgeEntry entry)
	{
		return !isPreUnlocked(entry) && canUnlock(player, entry) && !PlayerData.get(player).hasResearch(entry.getName());
	}

	public static boolean hasSkills(Player player, KnowledgeEntry entry)
	{
		for (Map.Entry<Skill, Integer> requirement : entry.getSkillRequirements().entrySet())
			if (!Skills.hasLevel(player, requirement.getKey(), requirement.getValue()))
				return false;
		return true;
	}

	/** How many locked ancestors stand between the player and this entry (0 = unlocked) */
	public static int getVisibility(Player player, KnowledgeEntry entry)
	{
		if (hasUnlocked(player, entry))
			return 0;
		int depth = 0;
		for (KnowledgeEntry parent = entry.getParent(); parent != null && !hasUnlocked(player, parent); parent = parent.getParent())
			depth++;
		return depth;
	}

	/** "Requires 25 Artisanry" lines */
	public static List<Component> getRequirementLines(KnowledgeEntry entry)
	{
		List<Component> lines = new ArrayList<>();
		if (!Skills.isEnabled())
			return lines;
		entry.getSkillRequirements().forEach((skill, level) -> lines.add(Component.translatable("rpg.required", level, skill.getDisplayName())));
		return lines;
	}

	/** Unlocks and syncs; used by easy research, the bench and commands */
	public static void unlock(Player player, KnowledgeEntry entry)
	{
		PlayerData.get(player).addResearch(entry.getName());
		if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
			minefantasy.mfr.advancement.MFRTriggers.RESEARCH.fire(serverPlayer, entry.getName());
	}
}
