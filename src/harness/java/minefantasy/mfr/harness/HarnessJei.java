/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.compat.jei.MFRJeiTypes;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * J-jei (R8): what JEI shows for MineFantasy in the scripted client's singleplayer world. Found by JEI itself
 * (@JeiPlugin), so it is only loaded where JEI is; the client reaches it only after checking that JEI is installed.
 * <p>
 * Every MineFantasy category is registered and shows exactly as many recipes as the client's recipe manager holds for
 * its recipe type (heating and forge fuels: as many as the smithing data lists), with at least one station except for
 * tool-on-block transformations, which have none. Visible recipes are counted: with the default settings nothing is
 * hidden, so a recipe that JEI rejected or hid shows up as a difference.
 */
@JeiPlugin
public final class HarnessJei implements IModPlugin {

	private static volatile IJeiRuntime runtime;
	/** Increases with each runtime JEI hands out, so a check can wait for the one of the current world */
	private static volatile int generation;

	@Override
	public ResourceLocation getPluginUid()
	{
		return new ResourceLocation("mfr_testharness", "jei_probe");
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime)
	{
		runtime = jeiRuntime;
		generation++;
	}

	@Override
	public void onRuntimeUnavailable()
	{
		runtime = null;
	}

	static int generation()
	{
		return generation;
	}

	static boolean ready()
	{
		return runtime != null;
	}

	/** Expected counts per JEI recipe type: the client's loaded recipes, and the smithing data for heating and fuels */
	private static Map<RecipeType<?>, Supplier<Integer>> expected()
	{
		RecipeManager recipes = Minecraft.getInstance().level.getRecipeManager();
		Map<RecipeType<?>, Supplier<Integer>> map = new LinkedHashMap<>();
		map.put(MFRJeiTypes.ANVIL, () -> recipes.getAllRecipesFor(MFRRecipes.ANVIL.get()).size());
		map.put(MFRJeiTypes.SPECIAL, () -> recipes.getAllRecipesFor(MFRRecipes.SPECIAL.get()).size());
		map.put(MFRJeiTypes.CARPENTER, () -> recipes.getAllRecipesFor(MFRRecipes.CARPENTER.get()).size());
		map.put(MFRJeiTypes.KITCHEN_BENCH, () -> recipes.getAllRecipesFor(MFRRecipes.KITCHEN_BENCH.get()).size());
		map.put(MFRJeiTypes.BLOOMERY, () -> recipes.getAllRecipesFor(MFRRecipes.BLOOMERY.get()).size());
		map.put(MFRJeiTypes.ALLOY, () -> recipes.getAllRecipesFor(MFRRecipes.ALLOY.get()).size());
		map.put(MFRJeiTypes.BIG_FURNACE, () -> recipes.getAllRecipesFor(MFRRecipes.BIG_FURNACE.get()).size());
		map.put(MFRJeiTypes.BLAST_FURNACE, () -> recipes.getAllRecipesFor(MFRRecipes.BLAST_FURNACE.get()).size());
		map.put(MFRJeiTypes.ROAST, () -> recipes.getAllRecipesFor(MFRRecipes.ROAST.get()).size());
		map.put(MFRJeiTypes.QUERN, () -> recipes.getAllRecipesFor(MFRRecipes.QUERN.get()).size());
		map.put(MFRJeiTypes.TANNER, () -> recipes.getAllRecipesFor(MFRRecipes.TANNER.get()).size());
		map.put(MFRJeiTypes.SALVAGE, () -> recipes.getAllRecipesFor(MFRRecipes.SALVAGE.get()).size());
		map.put(MFRJeiTypes.TRANSFORMATION, () -> recipes.getAllRecipesFor(MFRRecipes.TRANSFORMATION.get()).size());
		map.put(MFRJeiTypes.HEATING, () -> SmithingData.getHeatables().size());
		map.put(MFRJeiTypes.FORGE_FUEL, () -> SmithingData.getFuels().size());
		return map;
	}

	/** True once every category shows its expected count (the smithing data can arrive a little after JEI starts) */
	static boolean settled()
	{
		IJeiRuntime jei = runtime;
		if (jei == null || Minecraft.getInstance().level == null)
			return false;
		for (Map.Entry<RecipeType<?>, Supplier<Integer>> entry : expected().entrySet())
			if (count(jei.getRecipeManager(), entry.getKey()) != entry.getValue().get())
				return false;
		return true;
	}

	private static long count(IRecipeManager manager, RecipeType<?> type)
	{
		return manager.createRecipeLookup(type).get().count();
	}

	/** The check; summary gets the counts */
	static List<String> check(StringBuilder summary)
	{
		List<String> problems = new ArrayList<>();
		IJeiRuntime jei = runtime;
		if (jei == null)
		{
			problems.add("no JEI runtime in the singleplayer world");
			return problems;
		}
		IRecipeManager manager = jei.getRecipeManager();
		long categories = manager.createRecipeCategoryLookup().get()
				.filter(category -> MineFantasyReforged.MOD_ID.equals(category.getRecipeType().getUid().getNamespace())).count();
		Map<RecipeType<?>, Supplier<Integer>> expected = expected();
		if (categories != expected.size())
			problems.add(categories + " MineFantasy categories visible, expected " + expected.size());
		long total = 0;
		for (Map.Entry<RecipeType<?>, Supplier<Integer>> entry : expected.entrySet())
		{
			RecipeType<?> type = entry.getKey();
			String name = type.getUid().getPath();
			int want = entry.getValue().get();
			long shown = count(manager, type);
			total += shown;
			if (want == 0)
				problems.add(name + ": nothing loaded to show");
			if (shown != want)
				problems.add(name + ": JEI shows " + shown + " of " + want);
			long stations = manager.createRecipeCatalystLookup(type).get().count();
			boolean needsStation = type != MFRJeiTypes.TRANSFORMATION;
			if (needsStation && stations == 0)
				problems.add(name + ": no station (catalyst) shown");
			summary.append(summary.length() == 0 ? "" : ", ").append(name).append(' ').append(shown);
		}
		summary.insert(0, categories + " categories, " + total + " recipes: ");
		return problems;
	}
}
