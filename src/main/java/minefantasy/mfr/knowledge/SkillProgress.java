/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import net.minecraft.nbt.CompoundTag;

/** Level and XP of one skill for one player */
public final class SkillProgress {

	private int level = Skill.START_LEVEL;
	private int xp;

	public int getLevel()
	{
		return level;
	}

	public int getXP()
	{
		return xp;
	}

	public int getXPForLevel()
	{
		return Skill.getLevelXP(level);
	}

	/** Level clamped to 1..100; the XP is kept as given, negative included (1.12.2 stores it, R4-01) */
	void set(int level, int xp)
	{
		this.level = Math.max(Skill.START_LEVEL, Math.min(Skill.MAX_LEVEL, level));
		this.xp = xp;
	}

	/**
	 * Adds (or with a negative value removes) XP exactly like 1.12.2 Skill.addXP (R4-01, D-R4-07): nothing changes at
	 * level 100; one grant raises or lowers at most one level, keeping the rest in the bar (which may stay above the
	 * next threshold or below zero); at level 1 a negative bar is stored as it is.
	 * @return the levels gained (1), lost (-1) or 0
	 */
	int add(int amount)
	{
		int max = getXPForLevel();
		if (max <= 0 || level >= Skill.MAX_LEVEL)
			return 0;
		int value = xp + amount;
		if (value >= max)
		{
			level++;
			xp = value - max;
			return 1;
		}
		if (value < 0)
		{
			if (level - 1 < Skill.START_LEVEL)
			{
				xp = value;
				return 0;
			}
			level--;
			xp = value + getXPForLevel();
			return -1;
		}
		xp = value;
		return 0;
	}

	CompoundTag save()
	{
		CompoundTag tag = new CompoundTag();
		tag.putInt("level", level);
		tag.putInt("xp", xp);
		return tag;
	}

	void load(CompoundTag tag)
	{
		set(tag.contains("level") ? tag.getInt("level") : Skill.START_LEVEL, tag.getInt("xp"));
	}
}
