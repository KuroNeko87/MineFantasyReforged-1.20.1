/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

/** Crafting tool types used by the anvil, carpenter bench and later the other benches (1.12.2 constants.Tool) */
public enum Tool {
	HANDS("hands", false),
	OTHER("other", false),
	BRUSH("brush", false),
	HAMMER("hammer", true),
	HEAVY_HAMMER("heavy_hammer", true),
	NEEDLE("needle", true),
	KNIFE("knife", true),
	MALLET("mallet", true),
	SHEARS("shears", true),
	SAW("saw", true),
	SPANNER("spanner", true),
	SPOON("spoon", true),
	WASH("wash", false);

	private final String name;
	private final boolean hasTiers;

	Tool(String name, boolean hasTiers)
	{
		this.name = name;
		this.hasTiers = hasTiers;
	}

	public String getName()
	{
		return name;
	}

	/** Tools without tiers ignore the material tiers of custom material recipes */
	public boolean hasTiers()
	{
		return hasTiers;
	}

	public Component getDisplayName()
	{
		return Component.translatable("tooltype." + name);
	}

	@Nullable
	public static Tool byName(String name)
	{
		for (Tool tool : values())
			if (tool.name.equalsIgnoreCase(name))
				return tool;
		return null;
	}
}
