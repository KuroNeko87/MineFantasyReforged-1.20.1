/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.recipe.RoastRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Stove and oven cooking: temperature window, cook time and what it burns into */
class RoastCategory extends MFRCategory<RoastRecipe> {

	RoastCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.ROAST, "roast", icon, 24 + 5 * JeiText.LINE);
	}

	@Override
	protected int arrowX()
	{
		return 30;
	}

	@Override
	protected int arrowY()
	{
		return 1;
	}

	@Override
	protected int textTop()
	{
		return 24;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RoastRecipe recipe, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addIngredients(recipe.getIngredient());
		builder.addSlot(RecipeIngredientRole.OUTPUT, 65, 1).setOutputSlotBackground().addItemStack(recipe.getResult());
		if (recipe.canBurn() && !recipe.getBurnt().isEmpty())
			builder.addSlot(RecipeIngredientRole.OUTPUT, 105, 1).setStandardSlotBackground().addItemStack(recipe.getBurnt())
					.addRichTooltipCallback((view, tooltip) -> tooltip.add(JeiText.key("burnt", recipe.getBurnTime())));
	}

	@Override
	protected void lines(RoastRecipe recipe, List<Component> lines)
	{
		lines.add(JeiText.key(recipe.isOven() ? "oven" : "stove"));
		lines.add(JeiText.key("temperature_range", recipe.getMinTemperature(), recipe.getMaxTemperature()));
		lines.add(JeiText.key("cook_time", recipe.getCookTime()));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
