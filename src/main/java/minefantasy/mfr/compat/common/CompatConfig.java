/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.common;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * [compat] switches, one per optional mod. All on by default: each only does anything when that mod is installed.
 * Progression enforcement and balance options for the integrations are added with their milestones and are off by
 * default (INTEGRATION_ROADMAP.md section 4). Client mods (JEI, Ponder) live in the client config, the rest in common.
 * <p>
 * Changing a switch needs a game restart (integration data is registered at startup); data-only parts (recipes,
 * tags) also follow a /reload.
 */
public final class CompatConfig {

	public static ForgeConfigSpec.BooleanValue JEI;
	public static ForgeConfigSpec.BooleanValue JEI_HIDE_LOCKED;
	public static ForgeConfigSpec.BooleanValue JEI_TRANSFER;
	public static ForgeConfigSpec.BooleanValue PONDER;
	public static ForgeConfigSpec.BooleanValue FARMERS_DELIGHT;
	public static ForgeConfigSpec.BooleanValue FD_PROGRESSION;
	public static ForgeConfigSpec.BooleanValue LEGENDARY_SURVIVAL;
	public static ForgeConfigSpec.BooleanValue EPIC_FIGHT;
	public static ForgeConfigSpec.BooleanValue BETTER_COMBAT;

	private CompatConfig() {}

	public static void defineCommon(ForgeConfigSpec.Builder common)
	{
		common.comment("Integration with other mods. Each switch only matters when that mod is installed; none of them is required.",
				"Changes need a restart.").push("compat");
		FARMERS_DELIGHT = common.comment("Farmer's Delight: MineFantasy knives mine Farmer's Delight's knife blocks and answer its",
				"knife actions. (The knife and food tags are data and stay either way; override them with a datapack.)")
				.define("farmersDelight", true);
		FD_PROGRESSION = common.comment("Progression enforcement, off by default: Farmer's Delight's skillet, cooking pot, stove and iron and golden",
				"knives are made at the anvil from hot bars instead of at the crafting table. Takes effect on /reload or restart")
				.define("farmersDelightProgression", false);
		LEGENDARY_SURVIVAL = common.comment("Legendary Survival Overhaul: forge and furnace heat, armour insulation, drinks and hot food")
				.define("legendarySurvivalOverhaul", true);
		EPIC_FIGHT = common.comment("Epic Fight: movesets for MineFantasy weapons and armour weights").define("epicFight", true);
		BETTER_COMBAT = common.comment("Better Combat: swing attributes for MineFantasy weapons").define("betterCombat", true);
		common.pop();
	}

	public static void defineClient(ForgeConfigSpec.Builder client)
	{
		client.comment("Client-side integration. Each switch only matters when that mod is installed; none of them is required.",
				"Changes need a restart.").push("compat");
		JEI = client.comment("JEI: recipe categories and information pages for MineFantasy's stations").define("jei", true);
		JEI_HIDE_LOCKED = client.comment("JEI hides MineFantasy recipes whose research you haven't unlocked (off: they show, marked locked)")
				.define("jeiHideLockedRecipes", false);
		JEI_TRANSFER = client.comment("JEI's move-items button fills the carpenter and kitchen bench grids. It only moves items: the",
				"tools, tiers and research are still checked when you craft").define("jeiRecipeTransfer", true);
		PONDER = client.comment("Ponder: MineFantasy scenes (needs the Ponder library, which ships with Create 6)").define("ponder", true);
		client.pop();
	}
}
