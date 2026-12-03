/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.recipe.TannerRecipe;
import minefantasy.mfr.tool.Tool;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Tanning rack: hide, the tool to work it, result */
class TannerCategory extends MFRCategory<TannerRecipe> {

	TannerCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.TANNER, "tanner", icon, 24 + 4 * JeiText.LINE);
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
	public void setRecipe(IRecipeLayoutBuilder builder, TannerRecipe recipe, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addIngredients(recipe.getIngredients().get(0));
		if (recipe.getTool() != Tool.HANDS)
			builder.addSlot(RecipeIngredientRole.CATALYST, 23, 1).setStandardSlotBackground().addItemStacks(JeiText.toolStacks(recipe.getTool()));
		builder.addSlot(RecipeIngredientRole.OUTPUT, 83, 1).setOutputSlotBackground().addItemStack(recipe.getResult());
	}

	@Override
	protected void lines(TannerRecipe recipe, List<Component> lines)
	{
		lines.add(JeiText.tool(recipe.getTool(), recipe.getToolTier(), false));
		lines.add(JeiText.key("work", recipe.getTime()));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
