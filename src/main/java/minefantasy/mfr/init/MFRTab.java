/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.init;

/**
 * The 1.12.2 creative tabs. Each registered item names the tab it belongs to; {@link MFRTabs} only creates the tabs
 * that have items, so tabs appear as their milestone gets ported.
 */
public enum MFRTab {
	TOOLS("forgedtool"),
	WEAPONS("forgedweapon"),
	ARMOUR("forgedarmour"),
	ARCHERY("archery"),
	UTILITY("utility"),
	GADGETS("gadgets"),
	MATERIALS("materials"),
	ADVANCED_TOOLS("advancedtool"),
	CRAFT_TOOLS("crafttool"),
	ORES("ores"),
	FOOD("food"),
	DRAGONFORGED("dragonforged"),
	ORNATE("ornate"),
	PRIMITIVE("primitive"),
	BUILDING("building");

	private final String id;

	MFRTab(String id)
	{
		this.id = id;
	}

	public String getId()
	{
		return id;
	}
}
