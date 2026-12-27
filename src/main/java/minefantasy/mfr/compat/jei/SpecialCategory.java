/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.recipe.SpecialRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Ornate and dragonforged designs: craft the item on the anvil with the catalyst alone in the output slot */
class SpecialCategory extends MFRCategory<SpecialRecipe> {

	SpecialCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.SPECIAL, "special", icon, 24 + 4 * JeiText.LINE);
	}

	@Override
	protected int arrowX()
	{
		return 70;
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
	public void setRecipe(IRecipeLayoutBuilder builder, SpecialRecipe recipe, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addIngredients(recipe.getIngredient());
		builder.addSlot(RecipeIngredientRole.INPUT, 37, 1).setStandardSlotBackground().addIngredients(recipe.getCatalyst())
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(JeiText.key("catalyst_slot")));
		builder.addSlot(RecipeIngredientRole.OUTPUT, 105, 1).setOutputSlotBackground().addItemStack(recipe.getResult());
	}

	@Override
	protected void lines(SpecialRecipe recipe, List<Component> lines)
	{
		lines.add(JeiText.key("special_how"));
		lines.add(JeiText.key("special_keeps"));
		if (recipe.isDragonforged())
			lines.add(JeiText.key("dragonforge", minefantasy.mfr.config.MFRConfig.DRAGONFORGE_TEMPERATURE.get()));
		lines.add(JeiText.research(recipe.getResearch()));
	}
}
