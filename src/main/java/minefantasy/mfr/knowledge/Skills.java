/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.network.LevelUpPacket;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;

/** Skill helpers (1.12.2 RPGElements + the XP half of Skill) */
public final class Skills {

	private Skills() {}

	public static boolean isEnabled()
	{
		return MFRConfig.get(MFRConfig.SKILLS_ENABLED);
	}

	public static int getLevel(Player player, Skill skill)
	{
		return PlayerData.get(player).getSkill(skill).getLevel();
	}

	/** True when skills are disabled, like 1.12.2 (requirements were only added while the system was active) */
	public static boolean hasLevel(Player player, Skill skill, int level)
	{
		return !isEnabled() || getLevel(player, skill) >= level;
	}

	/**
	 * Adds XP (scaled by the levelSpeed config; negative removes) and syncs. Server side only; level ups fire
	 * {@link LevelUpEvent} and tell the player.
	 */
	public static void addXP(Player player, Skill skill, int xp)
	{
		if (!isEnabled() || !(player instanceof ServerPlayer serverPlayer))
			return;
		// no early return for 0: like 1.12.2, a grant of 0 still levels up a bar that already holds a surplus (R4-01)
		int scaled = (int) (MFRConfig.get(MFRConfig.LEVEL_SPEED) * xp);
		SkillProgress progress = PlayerData.get(player).getSkill(skill);
		int before = progress.getLevel();
		int gained = progress.add(scaled);
		for (int level = before + 1; level <= before + gained; level++)
			levelUp(serverPlayer, skill, level);
		MFRNetwork.syncPlayerData(serverPlayer);
	}

	/** 1.12.2 manualLvlUp: jump straight to a level (skill books "max", commands) */
	public static void setLevel(Player player, Skill skill, int level)
	{
		SkillProgress progress = PlayerData.get(player).getSkill(skill);
		int before = progress.getLevel();
		progress.set(level, 0);
		if (player instanceof ServerPlayer serverPlayer)
		{
			if (progress.getLevel() > before)
				levelUp(serverPlayer, skill, progress.getLevel());
			MFRNetwork.syncPlayerData(serverPlayer);
		}
	}

	private static void levelUp(ServerPlayer player, Skill skill, int level)
	{
		MinecraftForge.EVENT_BUS.post(new LevelUpEvent(player, skill, level));
		minefantasy.mfr.advancement.MFRTriggers.SKILL_LEVEL.fire(player, skill, level);
		MFRNetwork.sendTo(player, new LevelUpPacket(skill, level));
	}

	/** 1.12.2 getWeaponModifier: no bonus until level 25, then up to x2 damage at level 100 (used by combat, M5) */
	public static float getWeaponModifier(Player player, Skill skill)
	{
		int minSkill = 25;
		int level = getLevel(player, skill);
		if (!isEnabled() || level <= minSkill)
			return 1.0F;
		return 1.0F + ((float) level - minSkill) / ((float) Skill.MAX_LEVEL - minSkill);
	}
}
