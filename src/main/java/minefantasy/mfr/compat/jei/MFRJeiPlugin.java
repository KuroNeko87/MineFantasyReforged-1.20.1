/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.jei;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.client.bench.AnvilScreen;
import minefantasy.mfr.client.bench.CarpenterScreen;
import minefantasy.mfr.client.food.KitchenBenchScreen;
import minefantasy.mfr.compat.common.Compat;
import minefantasy.mfr.compat.common.CompatConfig;
import minefantasy.mfr.compat.common.CompatHooks;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRMenus;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.menu.CarpenterMenu;
import minefantasy.mfr.menu.KitchenBenchMenu;
import minefantasy.mfr.recipe.GridRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * MineFantasy in JEI (I2; 1.12.2 integration/jei). JEI is optional: this class is only loaded by JEI itself, and
 * nothing else in MineFantasy refers to it. Turned off by the client [compat] jei switch.
 * <p>
 * JEI only shows: it never unlocks research, and its transfer button only moves items into the carpenter and
 * kitchen bench grids, where tools, tiers and research are still checked as usual.
 */
@JeiPlugin
public class MFRJeiPlugin implements IModPlugin {

	private static final ResourceLocation ID = MineFantasyReforged.id("jei");

	@Nullable
	private static IJeiRuntime runtime;
	private static final List<SmithingData.HeatableEntry> SHOWN_HEATABLES = new ArrayList<>();
	private static final List<SmithingData.ForgeFuel> SHOWN_FUELS = new ArrayList<>();

	@Override
	public ResourceLocation getPluginUid()
	{
		return ID;
	}

	private static boolean active()
	{
		return Compat.Mod.JEI.isActive();
	}

	// ------------------------------------------------------------------ subtypes

	/**
	 * Bars, hunks, timber and other material parts differ by material, so each metal gets its own entry and lookups
	 * find the right recipes. Equipment (weapons, tools, armour) and wooden blocks (racks, boxes, crates) stay one
	 * entry per item, so recipes that take or make "any" of them still match (roadmap D5).
	 */
	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration)
	{
		if (!active())
			return;
		IIngredientSubtypeInterpreter<ItemStack> byMaterial = (stack, context) -> {
			String main = MaterialHelper.getMain(stack).getName();
			String haft = MaterialHelper.getHaft(stack).getName();
			return main + "/" + haft;
		};
		for (Item item : ForgeRegistries.ITEMS)
			if (item instanceof IMaterialItem && new ItemStack(item).isStackable() && !(item instanceof net.minecraft.world.item.BlockItem))
				registration.registerSubtypeInterpreter(item, byMaterial);
	}

	// ------------------------------------------------------------------ categories

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration)
	{
		if (!active())
			return;
		IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
		registration.addRecipeCategories(
				new GridCategory<>(gui, MFRJeiTypes.ANVIL, "anvil", MFRBlocks.ANVIL_IRON.get(), 6, 4, "anvil_tier"),
				new SpecialCategory(gui, MFRItems.DRAGON_HEART.get()),
				new GridCategory<>(gui, MFRJeiTypes.CARPENTER, "carpenter", MFRBlocks.CARPENTER_BENCH.get(), 4, 4, "bench_tier"),
				new GridCategory<>(gui, MFRJeiTypes.KITCHEN_BENCH, "kitchen_bench", MFRBlocks.KITCHEN_BENCH_GRANITE.get(), 4, 4, "bench_tier"),
				new HeatingCategory(gui, MFRBlocks.FORGE_STONE.get()),
				new ForgeFuelCategory(gui, Items.COAL),
				new SmeltCategory<>(gui, MFRJeiTypes.BLOOMERY, "bloomery", MFRBlocks.BLOOMERY.get(), "bloomery_tier"),
				new AlloyCategory(gui, MFRBlocks.CRUCIBLE_STONE.get()),
				new SmeltCategory<>(gui, MFRJeiTypes.BIG_FURNACE, "big_furnace", MFRBlocks.FURNACE_STONE.get(), "furnace_tier"),
				new SmeltCategory<>(gui, MFRJeiTypes.BLAST_FURNACE, "blast_furnace", MFRBlocks.BLAST_CHAMBER.get(), "furnace_tier"),
				new RoastCategory(gui, MFRBlocks.STOVE.get()),
				new QuernCategory(gui, MFRBlocks.QUERN.get()),
				new TannerCategory(gui, MFRBlocks.TANNER.get()),
				new SalvageCategory(gui, MFRBlocks.SALVAGE_BASIC.get()),
				new TransformationCategory(gui, MFRItems.STANDARD_SAW.get()));
	}

	// ------------------------------------------------------------------ recipes

	@Override
	public void registerRecipes(IRecipeRegistration registration)
	{
		if (!active() || Minecraft.getInstance().level == null)
			return;
		RecipeManager recipes = Minecraft.getInstance().level.getRecipeManager();
		registration.addRecipes(MFRJeiTypes.ANVIL, recipes.getAllRecipesFor(MFRRecipes.ANVIL.get()));
		registration.addRecipes(MFRJeiTypes.SPECIAL, recipes.getAllRecipesFor(MFRRecipes.SPECIAL.get()));
		registration.addRecipes(MFRJeiTypes.CARPENTER, recipes.getAllRecipesFor(MFRRecipes.CARPENTER.get()));
		registration.addRecipes(MFRJeiTypes.KITCHEN_BENCH, recipes.getAllRecipesFor(MFRRecipes.KITCHEN_BENCH.get()));
		registration.addRecipes(MFRJeiTypes.BLOOMERY, recipes.getAllRecipesFor(MFRRecipes.BLOOMERY.get()));
		registration.addRecipes(MFRJeiTypes.ALLOY, recipes.getAllRecipesFor(MFRRecipes.ALLOY.get()));
		registration.addRecipes(MFRJeiTypes.BIG_FURNACE, recipes.getAllRecipesFor(MFRRecipes.BIG_FURNACE.get()));
		registration.addRecipes(MFRJeiTypes.BLAST_FURNACE, recipes.getAllRecipesFor(MFRRecipes.BLAST_FURNACE.get()));
		registration.addRecipes(MFRJeiTypes.ROAST, recipes.getAllRecipesFor(MFRRecipes.ROAST.get()));
		registration.addRecipes(MFRJeiTypes.QUERN, recipes.getAllRecipesFor(MFRRecipes.QUERN.get()));
		registration.addRecipes(MFRJeiTypes.TANNER, recipes.getAllRecipesFor(MFRRecipes.TANNER.get()));
		registration.addRecipes(MFRJeiTypes.SALVAGE, recipes.getAllRecipesFor(MFRRecipes.SALVAGE.get()));
		registration.addRecipes(MFRJeiTypes.TRANSFORMATION, recipes.getAllRecipesFor(MFRRecipes.TRANSFORMATION.get()));
		// smithing data may arrive after JEI starts; whatever is here now goes in, the rest in onSmithingData
		SHOWN_HEATABLES.clear();
		SHOWN_HEATABLES.addAll(SmithingData.getHeatables());
		SHOWN_FUELS.clear();
		SHOWN_FUELS.addAll(SmithingData.getFuels());
		registration.addRecipes(MFRJeiTypes.HEATING, List.copyOf(SHOWN_HEATABLES));
		registration.addRecipes(MFRJeiTypes.FORGE_FUEL, List.copyOf(SHOWN_FUELS));
		Info.register(registration);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration)
	{
		if (!active())
			return;
		catalysts(registration, MFRJeiTypes.ANVIL, MFRBlocks.ANVIL_STONE, MFRBlocks.ANVIL_BRONZE, MFRBlocks.ANVIL_IRON, MFRBlocks.ANVIL_STEEL,
				MFRBlocks.ANVIL_BLACK_STEEL, MFRBlocks.ANVIL_BLUE_STEEL, MFRBlocks.ANVIL_RED_STEEL);
		catalysts(registration, MFRJeiTypes.SPECIAL, MFRBlocks.ANVIL_STONE, MFRBlocks.ANVIL_BRONZE, MFRBlocks.ANVIL_IRON, MFRBlocks.ANVIL_STEEL,
				MFRBlocks.ANVIL_BLACK_STEEL, MFRBlocks.ANVIL_BLUE_STEEL, MFRBlocks.ANVIL_RED_STEEL);
		catalysts(registration, MFRJeiTypes.CARPENTER, MFRBlocks.CARPENTER_BENCH);
		catalysts(registration, MFRJeiTypes.KITCHEN_BENCH, MFRBlocks.KITCHEN_BENCH_GRANITE, MFRBlocks.KITCHEN_BENCH_ANDESITE,
				MFRBlocks.KITCHEN_BENCH_DIORITE);
		catalysts(registration, MFRJeiTypes.HEATING, MFRBlocks.FORGE_STONE, MFRBlocks.FORGE_METAL, MFRBlocks.BELLOWS);
		catalysts(registration, MFRJeiTypes.FORGE_FUEL, MFRBlocks.FORGE_STONE, MFRBlocks.FORGE_METAL);
		catalysts(registration, MFRJeiTypes.BLOOMERY, MFRBlocks.BLOOMERY);
		catalysts(registration, MFRJeiTypes.ALLOY, MFRBlocks.CRUCIBLE_STONE, MFRBlocks.CRUCIBLE_FIRECLAY, MFRBlocks.CRUCIBLE_AUTO,
				MFRBlocks.CRUCIBLE_MYTHIC, MFRBlocks.CRUCIBLE_MASTER);
		catalysts(registration, MFRJeiTypes.BIG_FURNACE, MFRBlocks.FURNACE_STONE, MFRBlocks.FURNACE_HEATER);
		catalysts(registration, MFRJeiTypes.BLAST_FURNACE, MFRBlocks.BLAST_CHAMBER, MFRBlocks.BLAST_HEATER);
		catalysts(registration, MFRJeiTypes.ROAST, MFRBlocks.STOVE, MFRBlocks.OVEN);
		catalysts(registration, MFRJeiTypes.QUERN, MFRBlocks.QUERN);
		catalysts(registration, MFRJeiTypes.TANNER, MFRBlocks.TANNER, MFRBlocks.TANNER_REFINED, MFRBlocks.TANNER_METAL);
		catalysts(registration, MFRJeiTypes.SALVAGE, MFRBlocks.SALVAGE_BASIC);
	}

	@SafeVarargs
	private static void catalysts(IRecipeCatalystRegistration registration, RecipeType<?> type, Supplier<? extends ItemLike>... blocks)
	{
		for (Supplier<? extends ItemLike> block : blocks)
		{
			Item item = block.get().asItem();
			if (item != Items.AIR)
				registration.addRecipeCatalyst(new ItemStack(item), type);
		}
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration)
	{
		if (!active())
			return;
		// the gap between the grid and the output slot
		registration.addRecipeClickArea(AnvilScreen.class, 154, 64, 56, 20, MFRJeiTypes.ANVIL, MFRJeiTypes.SPECIAL);
		registration.addRecipeClickArea(KitchenBenchScreen.class, 118, 78, 52, 20, MFRJeiTypes.KITCHEN_BENCH);
		registration.addRecipeClickArea(CarpenterScreen.class, 118, 78, 52, 20, MFRJeiTypes.CARPENTER);
	}

	/**
	 * Carpenter and kitchen bench: grid slots 0-15, then output and 4 surplus slots, then the player's 36. Not the
	 * anvil: its metal inputs have to be hot, and moving cold bars in would only look like help.
	 */
	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration)
	{
		if (!active() || !CompatConfig.JEI_TRANSFER.get())
			return;
		registration.addRecipeTransferHandler(CarpenterMenu.class, MFRMenus.CARPENTER.get(), MFRJeiTypes.CARPENTER, 0, 16, 21, 36);
		registration.addRecipeTransferHandler(KitchenBenchMenu.class, MFRMenus.KITCHEN_BENCH.get(), MFRJeiTypes.KITCHEN_BENCH, 0, 16, 21, 36);
	}

	// ------------------------------------------------------------------ runtime: research visibility and late data

	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime)
	{
		if (!active())
			return;
		runtime = jeiRuntime;
		CompatHooks.researchChanged = MFRJeiPlugin::refreshHidden;
		CompatHooks.smithingDataChanged = MFRJeiPlugin::onSmithingData;
		refreshHidden();
		onSmithingData();
	}

	@Override
	public void onRuntimeUnavailable()
	{
		runtime = null;
		CompatHooks.researchChanged = () -> {};
		CompatHooks.smithingDataChanged = () -> {};
	}

	/** Heating and fuel lists that reached the client after JEI loaded its recipes */
	private static void onSmithingData()
	{
		if (runtime == null)
			return;
		IRecipeManager manager = runtime.getRecipeManager();
		if (!SHOWN_HEATABLES.equals(SmithingData.getHeatables()))
		{
			manager.hideRecipes(MFRJeiTypes.HEATING, List.copyOf(SHOWN_HEATABLES));
			SHOWN_HEATABLES.clear();
			SHOWN_HEATABLES.addAll(SmithingData.getHeatables());
			manager.addRecipes(MFRJeiTypes.HEATING, List.copyOf(SHOWN_HEATABLES));
		}
		if (!SHOWN_FUELS.equals(SmithingData.getFuels()))
		{
			manager.hideRecipes(MFRJeiTypes.FORGE_FUEL, List.copyOf(SHOWN_FUELS));
			SHOWN_FUELS.clear();
			SHOWN_FUELS.addAll(SmithingData.getFuels());
			manager.addRecipes(MFRJeiTypes.FORGE_FUEL, List.copyOf(SHOWN_FUELS));
		}
	}

	/** With jeiHideLockedRecipes, recipes needing research the player hasn't got are hidden; unlocking shows them */
	private static void refreshHidden()
	{
		if (runtime == null || Minecraft.getInstance().level == null)
			return;
		boolean hide = CompatConfig.JEI_HIDE_LOCKED.get();
		RecipeManager recipes = Minecraft.getInstance().level.getRecipeManager();
		IRecipeManager manager = runtime.getRecipeManager();
		update(manager, hide, MFRJeiTypes.ANVIL, recipes.getAllRecipesFor(MFRRecipes.ANVIL.get()), GridRecipe::getResearch);
		update(manager, hide, MFRJeiTypes.CARPENTER, recipes.getAllRecipesFor(MFRRecipes.CARPENTER.get()), GridRecipe::getResearch);
		update(manager, hide, MFRJeiTypes.KITCHEN_BENCH, recipes.getAllRecipesFor(MFRRecipes.KITCHEN_BENCH.get()), GridRecipe::getResearch);
		update(manager, hide, MFRJeiTypes.SPECIAL, recipes.getAllRecipesFor(MFRRecipes.SPECIAL.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.BLOOMERY, recipes.getAllRecipesFor(MFRRecipes.BLOOMERY.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.ALLOY, recipes.getAllRecipesFor(MFRRecipes.ALLOY.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.BIG_FURNACE, recipes.getAllRecipesFor(MFRRecipes.BIG_FURNACE.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.BLAST_FURNACE, recipes.getAllRecipesFor(MFRRecipes.BLAST_FURNACE.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.ROAST, recipes.getAllRecipesFor(MFRRecipes.ROAST.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.QUERN, recipes.getAllRecipesFor(MFRRecipes.QUERN.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.TANNER, recipes.getAllRecipesFor(MFRRecipes.TANNER.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.SALVAGE, recipes.getAllRecipesFor(MFRRecipes.SALVAGE.get()), r -> r.getResearch());
		update(manager, hide, MFRJeiTypes.TRANSFORMATION, recipes.getAllRecipesFor(MFRRecipes.TRANSFORMATION.get()), r -> r.getResearch());
	}

	private static <R extends Recipe<?>> void update(IRecipeManager manager, boolean hide, RecipeType<R> type, List<R> all,
			Function<R, String> research)
	{
		List<R> locked = new ArrayList<>();
		List<R> known = new ArrayList<>();
		for (R recipe : all)
			(hide && !JeiText.knows(research.apply(recipe)) ? locked : known).add(recipe);
		if (!locked.isEmpty())
			manager.hideRecipes(type, locked);
		if (!known.isEmpty())
			manager.unhideRecipes(type, known);
	}

	// ------------------------------------------------------------------ information pages

	/** Localised notes on stations, tools and items whose use isn't a recipe (jei.minefantasyreforged.info.*) */
	private static final class Info {

		static void register(IRecipeRegistration registration)
		{
			info(registration, "forge", MFRBlocks.FORGE_STONE, MFRBlocks.FORGE_METAL);
			info(registration, "bellows", MFRBlocks.BELLOWS);
			info(registration, "trough", MFRBlocks.TROUGH_WOOD);
			info(registration, "tongs", MFRItems.STONE_TONGS, MFRItems.STANDARD_TONGS, MFRItems.ORNATE_TONGS, MFRItems.DRAGONFORGED_TONGS);
			info(registration, "anvil", MFRBlocks.ANVIL_STONE, MFRBlocks.ANVIL_BRONZE, MFRBlocks.ANVIL_IRON, MFRBlocks.ANVIL_STEEL,
					MFRBlocks.ANVIL_BLACK_STEEL, MFRBlocks.ANVIL_BLUE_STEEL, MFRBlocks.ANVIL_RED_STEEL);
			info(registration, "carpenter", MFRBlocks.CARPENTER_BENCH);
			info(registration, "kitchen_bench", MFRBlocks.KITCHEN_BENCH_GRANITE, MFRBlocks.KITCHEN_BENCH_ANDESITE, MFRBlocks.KITCHEN_BENCH_DIORITE);
			info(registration, "research_bench", MFRBlocks.RESEARCH_BENCH);
			info(registration, "research_book", MFRItems.RESEARCH_BOOK);
			info(registration, "crossbow_bench", MFRBlocks.CROSSBOW_BENCH);
			info(registration, "bomb_bench", MFRBlocks.BOMB_BENCH, MFRBlocks.BOMB_PRESS);
			info(registration, "crucible", MFRBlocks.CRUCIBLE_STONE, MFRBlocks.CRUCIBLE_FIRECLAY, MFRBlocks.CRUCIBLE_AUTO,
					MFRBlocks.CRUCIBLE_MYTHIC, MFRBlocks.CRUCIBLE_MASTER);
			info(registration, "big_furnace", MFRBlocks.FURNACE_STONE, MFRBlocks.FURNACE_HEATER);
			info(registration, "blast_furnace", MFRBlocks.BLAST_CHAMBER, MFRBlocks.BLAST_HEATER);
			info(registration, "chimney", MFRBlocks.CHIMNEY_STONE_THIN, MFRBlocks.CHIMNEY_STONE_WIDE, MFRBlocks.CHIMNEY_STONE_EXTRACTOR_WIDE,
					MFRBlocks.CHIMNEY_PIPE_THIN);
			info(registration, "bloomery", MFRBlocks.BLOOMERY);
			info(registration, "tanner", MFRBlocks.TANNER, MFRBlocks.TANNER_REFINED, MFRBlocks.TANNER_METAL);
			info(registration, "quern", MFRBlocks.QUERN);
			info(registration, "roast", MFRBlocks.STOVE, MFRBlocks.OVEN);
			info(registration, "firepit", MFRBlocks.FIREPIT);
			info(registration, "salvage", MFRBlocks.SALVAGE_BASIC);
			info(registration, "dry_rocks", MFRItems.DRY_ROCKS, MFRItems.TINDERBOX);
			info(registration, "paint_brush", MFRItems.PAINT_BRUSH);
			info(registration, "dragon_heart", MFRItems.DRAGON_HEART);
		}

		@SafeVarargs
		private static void info(IRecipeRegistration registration, String key, Supplier<? extends ItemLike>... things)
		{
			List<ItemStack> stacks = new ArrayList<>();
			for (Supplier<? extends ItemLike> thing : things)
			{
				Item item = thing.get().asItem();
				if (item != Items.AIR)
					stacks.add(new ItemStack(item));
			}
			if (!stacks.isEmpty())
				registration.addIngredientInfo(stacks, mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
						Component.translatable("jei.minefantasyreforged.info." + key));
		}
	}

}
