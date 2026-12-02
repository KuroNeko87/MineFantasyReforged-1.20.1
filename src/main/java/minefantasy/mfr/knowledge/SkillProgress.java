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

	void set(int level, int xp)
	{
		this.level = Math.max(Skill.START_LEVEL, Math.min(Skill.MAX_LEVEL, level));
		this.xp = Math.max(0, xp);
	}

	/**
	 * Adds (or with a negative value removes) XP, carrying over into the next or previous level like 1.12.2.
	 * @return the levels gained (negative for levels lost)
	 */
	int add(int amount)
	{
		if (level >= Skill.MAX_LEVEL && amount > 0)
			return 0;
		int start = level;
		xp += amount;
		while (xp >= getXPForLevel() && level < Skill.MAX_LEVEL)
		{
			xp -= getXPForLevel();
			level++;
		}
		if (level >= Skill.MAX_LEVEL)
			xp = 0;
		while (xp < 0)
		{
			if (level <= Skill.START_LEVEL)
			{
				xp = 0;
				break;
			}
			level--;
			xp += getXPForLevel();
		}
		return level - start;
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
