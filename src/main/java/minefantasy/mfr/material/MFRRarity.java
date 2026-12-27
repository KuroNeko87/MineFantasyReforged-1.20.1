/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.material;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Rarity;

/**
 * MineFantasy rarity ladder (1.12.2 constants.Rarity). POOR and UNIQUE are not vanilla rarities, so they are added to
 * the vanilla enum through Forge's extensible enum support; the others map onto vanilla.
 */
public enum MFRRarity {
	POOR(-1),
	COMMON(0),
	UNCOMMON(1),
	RARE(2),
	EPIC(3),
	UNIQUE(4);

	private static Rarity poor;
	private static Rarity unique;

	private final int value;

	MFRRarity(int value)
	{
		this.value = value;
	}

	public int getValue()
	{
		return value;
	}

	public static MFRRarity byValue(int value)
	{
		for (MFRRarity rarity : values())
			if (rarity.value == value)
				return rarity;
		return value > UNIQUE.value ? UNIQUE : POOR;
	}

	public static MFRRarity byName(String name)
	{
		try
		{
			return valueOf(name.toUpperCase());
		}
		catch (IllegalArgumentException e)
		{
			return COMMON;
		}
	}

	public Rarity toVanilla()
	{
		return switch (this)
		{
			case POOR -> poor();
			case COMMON -> Rarity.COMMON;
			case UNCOMMON -> Rarity.UNCOMMON;
			case RARE -> Rarity.RARE;
			case EPIC -> Rarity.EPIC;
			case UNIQUE -> unique();
		};
	}

	/** One step up the ladder (1.12.2 bumped the rarity of enchanted items), capped at UNIQUE */
	public MFRRarity next()
	{
		return byValue(Math.min(UNIQUE.value, value + 1));
	}

	private static synchronized Rarity poor()
	{
		if (poor == null)
			poor = Rarity.create("MINEFANTASYREFORGED_POOR", ChatFormatting.DARK_GRAY);
		return poor;
	}

	private static synchronized Rarity unique()
	{
		if (unique == null)
			unique = Rarity.create("MINEFANTASYREFORGED_UNIQUE", ChatFormatting.DARK_GREEN);
		return unique;
	}
}
