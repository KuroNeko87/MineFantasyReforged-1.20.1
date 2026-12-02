/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import minefantasy.mfr.config.MFRConfig;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

/** The five skills (1.12.2 constants.Skill). Progress lives in {@link PlayerData}; XP rules live here. */
public enum Skill {
	ARTISANRY("artisanry"),
	CONSTRUCTION("construction"),
	PROVISIONING("provisioning"),
	ENGINEERING("engineering"),
	COMBAT("combat");

	public static final int MAX_LEVEL = 100;
	public static final int START_LEVEL = 1;

	private final String name;

	Skill(String name)
	{
		this.name = name;
	}

	public String getName()
	{
		return name;
	}

	public Component getDisplayName()
	{
		return Component.translatable("skill." + name + ".name");
	}

	/** XP needed to finish the given level: 20% more per level by default */
	public static int getLevelXP(int level)
	{
		float rise = 0.2F * (float) MFRConfig.get(MFRConfig.LEVEL_UP_DIFFICULTY);
		return (int) Math.floor(10F * (1.0F + (rise * (level - 1))));
	}

	@Nullable
	public static Skill byName(String name)
	{
		for (Skill skill : values())
			if (skill.name.equalsIgnoreCase(name))
				return skill;
		return null;
	}
}
