/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.jei;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.recipe.AlloyRecipe;
import minefantasy.mfr.recipe.AnvilRecipe;
import minefantasy.mfr.recipe.BigFurnaceRecipe;
import minefantasy.mfr.recipe.BlastFurnaceRecipe;
import minefantasy.mfr.recipe.BloomeryRecipe;
import minefantasy.mfr.recipe.CarpenterRecipe;
import minefantasy.mfr.recipe.KitchenBenchRecipe;
import minefantasy.mfr.recipe.QuernRecipe;
import minefantasy.mfr.recipe.RoastRecipe;
import minefantasy.mfr.recipe.SalvageRecipe;
import minefantasy.mfr.recipe.SpecialRecipe;
import minefantasy.mfr.recipe.TannerRecipe;
import minefantasy.mfr.recipe.TransformationRecipe;
import mezz.jei.api.recipe.RecipeType;

/** JEI recipe types: one per MineFantasy recipe type, plus heating and forge fuels from the smithing data */
public final class MFRJeiTypes {

	public static final RecipeType<AnvilRecipe> ANVIL = create("anvil", AnvilRecipe.class);
	public static final RecipeType<SpecialRecipe> SPECIAL = create("special", SpecialRecipe.class);
	public static final RecipeType<CarpenterRecipe> CARPENTER = create("carpenter", CarpenterRecipe.class);
	public static final RecipeType<KitchenBenchRecipe> KITCHEN_BENCH = create("kitchen_bench", KitchenBenchRecipe.class);
	public static final RecipeType<BloomeryRecipe> BLOOMERY = create("bloomery", BloomeryRecipe.class);
	public static final RecipeType<AlloyRecipe> ALLOY = create("alloy", AlloyRecipe.class);
	public static final RecipeType<BigFurnaceRecipe> BIG_FURNACE = create("big_furnace", BigFurnaceRecipe.class);
	public static final RecipeType<BlastFurnaceRecipe> BLAST_FURNACE = create("blast_furnace", BlastFurnaceRecipe.class);
	public static final RecipeType<RoastRecipe> ROAST = create("roast", RoastRecipe.class);
	public static final RecipeType<QuernRecipe> QUERN = create("quern", QuernRecipe.class);
	public static final RecipeType<TannerRecipe> TANNER = create("tanner", TannerRecipe.class);
	public static final RecipeType<SalvageRecipe> SALVAGE = create("salvage", SalvageRecipe.class);
	public static final RecipeType<TransformationRecipe> TRANSFORMATION = create("transformation", TransformationRecipe.class);
	public static final RecipeType<SmithingData.HeatableEntry> HEATING = create("heating", SmithingData.HeatableEntry.class);
	public static final RecipeType<SmithingData.ForgeFuel> FORGE_FUEL = create("forge_fuel", SmithingData.ForgeFuel.class);

	private MFRJeiTypes() {}

	private static <T> RecipeType<T> create(String path, Class<? extends T> type)
	{
		return RecipeType.create(MineFantasyReforged.MOD_ID, path, type);
	}
}
