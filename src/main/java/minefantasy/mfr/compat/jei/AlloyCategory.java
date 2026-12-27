/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.recipe.AlloyRecipe;
import net.minecraft.world.item.crafting.Ingredient;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Crucible alloys: a ratio of ingredients (any arrangement), or a fixed pattern */
class AlloyCategory extends MFRCategory<AlloyRecipe> {

	AlloyCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.ALLOY, "alloy", icon, 56 + 4 * JeiText.LINE);
	}

	@Override
	protected int arrowX()
	{
		return 112;
	}

	@Override
	protected int arrowY()
	{
		return 19;
	}

	@Override
	protected int textTop()
	{
		return 58;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, AlloyRecipe recipe, IFocusGroup focuses)
	{
		if (recipe.isShaped())
		{
			List<Ingredient> pattern = recipe.getIngredients();
			for (int y = 0; y < recipe.getHeight(); y++)
				for (int x = 0; x < recipe.getWidth(); x++)
				{
					Ingredient ingredient = pattern.get(x + y * recipe.getWidth());
					if (!ingredient.isEmpty())
						builder.addSlot(RecipeIngredientRole.INPUT, x * 18 + 1, y * 18 + 1).setStandardSlotBackground().addIngredients(ingredient);
				}
		}
		else
		{
			// each part counts by slots, one item per slot whatever the stack size
			int i = 0;
			for (Ingredient ingredient : recipe.getIngredients())
			{
				builder.addSlot(RecipeIngredientRole.INPUT, (i % 6) * 18 + 1, (i / 6) * 18 + 1).setStandardSlotBackground().addIngredients(ingredient);
				i++;
			}
			builder.setShapeless(150, 40);
		}
		builder.addSlot(RecipeIngredientRole.OUTPUT, 145, 19).setOutputSlotBackground().addItemStack(recipe.getResultItem(null));
	}

	@Override
	protected void lines(AlloyRecipe recipe, List<Component> lines)
	{
		if (recipe.getCrucibleTier() > 0)
			lines.add(JeiText.key("crucible_tier", recipe.getCrucibleTier()));
		if (!recipe.isShaped() && recipe.getRepeat() > 1)
			lines.add(JeiText.key("alloy_repeat", recipe.getRepeat()));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
