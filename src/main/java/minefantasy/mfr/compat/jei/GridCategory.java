/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.jei;

import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.recipe.AnvilRecipe;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.recipe.KitchenBenchRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/**
 * Anvil, carpenter and kitchen bench recipes: the bench grid (all of it, so recipe transfer lines up with the
 * menu's slots), the crafting tool, the result, then tool and bench tiers, work, heat, research and skill.
 */
class GridCategory<R extends GridRecipe> extends MFRCategory<R> {

	private final int gridWidth;
	private final int gridHeight;
	private final String benchTierKey;

	GridCategory(IGuiHelper gui, RecipeType<R> type, String name, ItemLike icon, int gridWidth, int gridHeight, String benchTierKey)
	{
		super(gui, type, name, icon, gridHeight * 18 + 6 + 7 * JeiText.LINE);
		this.gridWidth = gridWidth;
		this.gridHeight = gridHeight;
		this.benchTierKey = benchTierKey;
	}

	private int resultX()
	{
		return gridWidth * 18 + 50;
	}

	@Override
	protected int arrowX()
	{
		return gridWidth * 18 + 24;
	}

	@Override
	protected int arrowY()
	{
		return gridHeight * 9 - 8;
	}

	@Override
	protected int textTop()
	{
		return gridHeight * 18 + 6;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, R recipe, IFocusGroup focuses)
	{
		List<Ingredient> inputs = recipe.getIngredients();
		// custom material recipes: inputs and result cycle together, one material at a time, so a steel bar or an
		// oak rack finds this recipe and the result shows what those inputs really make
		List<GridRecipe.MaterialVariant> variants = recipe.materialVariants();
		List<IIngredientAcceptor<?>> linked = new ArrayList<>();
		for (int y = 0; y < gridHeight; y++)
			for (int x = 0; x < gridWidth; x++)
			{
				IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT, x * 18 + 1, y * 18 + 1).setStandardSlotBackground();
				if (x < recipe.getWidth() && y < recipe.getHeight())
				{
					int index = x + y * recipe.getWidth();
					Ingredient ingredient = inputs.get(index);
					if (!variants.isEmpty() && variants.get(0).inputs()[index] != null)
					{
						slot.addItemStacks(variants.stream().map(v -> v.inputs()[index]).toList());
						linked.add(slot);
					}
					else if (!ingredient.isEmpty())
						slot.addIngredients(ingredient);
				}
				if (recipe instanceof AnvilRecipe)
					slot.addRichTooltipCallback((view, tooltip) -> view.getDisplayedItemStack().ifPresent(stack -> {
						Heatable.Stats stats = Heatable.getStats(stack);
						if (stats != null)
							tooltip.add(JeiText.key("must_be_hot", stats.workable()).withStyle(net.minecraft.ChatFormatting.GOLD));
					}));
			}
		if (recipe.getTool() != minefantasy.mfr.tool.Tool.HANDS)
			builder.addSlot(RecipeIngredientRole.CATALYST, gridWidth * 18 + 5, gridHeight * 9 - 26).setStandardSlotBackground()
					.addItemStacks(JeiText.toolStacks(recipe.getTool()));
		IRecipeSlotBuilder output = builder.addSlot(RecipeIngredientRole.OUTPUT, resultX(), gridHeight * 9 - 8).setOutputSlotBackground();
		if (variants.isEmpty())
			output.addItemStack(recipe.getResult());
		else
		{
			output.addItemStacks(variants.stream().map(GridRecipe.MaterialVariant::output).toList());
			linked.add(output);
			builder.createFocusLink(linked.toArray(IIngredientAcceptor[]::new));
		}
	}

	@Override
	protected void lines(R recipe, List<Component> lines)
	{
		lines.add(JeiText.tool(recipe.getTool(), recipe.getToolTier(), recipe.isCustomMaterial()));
		if (recipe.getBenchTier() > 0)
			lines.add(JeiText.key(benchTierKey, recipe.getBenchTier()));
		else if (recipe.isCustomMaterial() && recipe instanceof AnvilRecipe)
			lines.add(JeiText.key("anvil_material_tier"));
		lines.add(JeiText.key(recipe instanceof AnvilRecipe ? "strikes" : "work", recipe.getTime()));
		if (recipe instanceof AnvilRecipe anvil && anvil.isHotOutput())
			lines.add(JeiText.key("hot_output"));
		if (recipe.isCustomMaterial())
			lines.add(JeiText.key("custom_material"));
		if (recipe instanceof KitchenBenchRecipe kitchen && kitchen.getDirt() > 0)
			lines.add(JeiText.key("dirt", String.format("%.0f", kitchen.getDirt())));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
