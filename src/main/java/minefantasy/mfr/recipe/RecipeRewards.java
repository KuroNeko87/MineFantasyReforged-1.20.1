/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** Skill and vanilla XP for a crafted count (1.12.2 IRecipeMFR giveSkillXpPerCount/giveVanillaXp) */
public final class RecipeRewards {

	private RecipeRewards() {}

	/** Skill XP per item; vanilla XP is a chance per item, whole points always paid */
	public static void give(Player player, @Nullable Skill skill, int skillXp, float vanillaXp, int count)
	{
		if (player.level().isClientSide || count <= 0)
			return;
		if (skill != null && skillXp > 0)
			Skills.addXP(player, skill, skillXp * count);
		float xp = vanillaXp * count;
		int orbs = (int) xp + (player.getRandom().nextFloat() < xp - (int) xp ? 1 : 0);
		if (orbs > 0 && player.level() instanceof ServerLevel server)
			ExperienceOrb.award(server, player.position(), orbs);
	}
}
