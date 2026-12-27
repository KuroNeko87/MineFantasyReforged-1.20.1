/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.recipe.QuernRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Quern: the input and the pot it grinds into */
class QuernCategory extends MFRCategory<QuernRecipe> {

	QuernCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.QUERN, "quern", icon, 24 + 3 * JeiText.LINE);
	}

	@Override
	protected int arrowX()
	{
		return 48;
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
	public void setRecipe(IRecipeLayoutBuilder builder, QuernRecipe recipe, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addIngredients(recipe.getIngredient());
		if (!recipe.getPot().isEmpty())
			builder.addSlot(RecipeIngredientRole.INPUT, 23, 1).setStandardSlotBackground().addIngredients(recipe.getPot());
		builder.addSlot(RecipeIngredientRole.OUTPUT, 83, 1).setOutputSlotBackground().addItemStack(recipe.getResult());
	}

	@Override
	protected void lines(QuernRecipe recipe, List<Component> lines)
	{
		if (!recipe.getPot().isEmpty())
			lines.add(JeiText.key(recipe.consumesPot() ? "pot_used" : "pot_kept"));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
