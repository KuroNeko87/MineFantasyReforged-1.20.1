/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Where and how often MFR structures generate (1.12.2 ConfigWorldGen's structure sections), in the common config
 * under "structures". Each kind generates only in chunks on its grid (every Nth chunk each way), with this chance.
 */
public final class StructureConfig {

	/** Stronghold pieces fit where at most this much of their room is open (1.12.2 WorldGenDwarvenStronghold.maxAir) */
	public static final float MAX_AIR = 0.25F;

	public static ForgeConfigSpec.IntValue TICK_RATE;
	public static ForgeConfigSpec.DoubleValue FORGE_CHANCE;
	public static ForgeConfigSpec.IntValue FORGE_GRID;
	public static ForgeConfigSpec.DoubleValue ALTAR_CHANCE;
	public static ForgeConfigSpec.IntValue ALTAR_GRID;
	public static ForgeConfigSpec.DoubleValue STRONGHOLD_CHANCE;
	public static ForgeConfigSpec.IntValue STRONGHOLD_GRID;
	public static ForgeConfigSpec.IntValue STRONGHOLD_LENGTH;
	public static ForgeConfigSpec.IntValue STRONGHOLD_DEVIATIONS;
	public static ForgeConfigSpec.BooleanValue STRONGHOLD_FURNACE;
	public static ForgeConfigSpec.BooleanValue STRONGHOLD_CAULDRON;

	private StructureConfig() {}

	public static void define(ForgeConfigSpec.Builder builder)
	{
		builder.push("structures");
		TICK_RATE = builder.comment("Ticks between building each piece of a structure").defineInRange("tickRate", 1, 1, 1200);
		builder.push("ancientForge");
		FORGE_CHANCE = builder.comment("Chance (0-1) of an ancient forge in a chunk on its grid").defineInRange("chance", 0.025D, 0D, 1D);
		FORGE_GRID = builder.comment("Grid size in chunks: at most one ancient forge per this many chunks each way").defineInRange("grid", 2, 1, 1000);
		builder.pop();
		builder.push("ancientAltar");
		ALTAR_CHANCE = builder.defineInRange("chance", 0.02D, 0D, 1D);
		ALTAR_GRID = builder.defineInRange("grid", 6, 1, 1000);
		builder.pop();
		builder.push("dwarvenStronghold");
		STRONGHOLD_CHANCE = builder.defineInRange("chance", 0.08D, 0D, 1D);
		STRONGHOLD_GRID = builder.defineInRange("grid", 12, 1, 1000);
		STRONGHOLD_LENGTH = builder.comment("How many halls deep a stronghold can go").defineInRange("length", 8, 1, 100);
		STRONGHOLD_DEVIATIONS = builder.comment("How many times its halls can branch").defineInRange("deviations", 1, 0, 100);
		STRONGHOLD_FURNACE = builder.comment("Homes get a vanilla furnace; if false, an MFR oven over a forge").define("furnace", true);
		STRONGHOLD_CAULDRON = builder.comment("Homes and forges get a cauldron").define("cauldron", false);
		builder.pop();
		builder.pop();
	}
}
