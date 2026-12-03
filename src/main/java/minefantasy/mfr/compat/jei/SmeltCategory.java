/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.recipe.BlastFurnaceRecipe;
import minefantasy.mfr.recipe.SmeltRecipe;
import java.util.ArrayList;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Bloomery, big furnace and blast furnace: one input, one output (and carbon for the blast furnace) */
class SmeltCategory<R extends SmeltRecipe> extends MFRCategory<R> {

	private final String tierKey;

	SmeltCategory(IGuiHelper gui, RecipeType<R> type, String name, ItemLike icon, String tierKey)
	{
		super(gui, type, name, icon, 24 + 4 * JeiText.LINE);
		this.tierKey = tierKey;
	}

	@Override
	protected int arrowX()
	{
		return 60;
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
	public void setRecipe(IRecipeLayoutBuilder builder, R recipe, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addIngredients(recipe.getIngredient());
		if (recipe instanceof BlastFurnaceRecipe)
		{
			List<ItemStack> carbon = new ArrayList<>();
			for (SmithingData.Carbon entry : SmithingData.getCarbon())
				carbon.addAll(List.of(entry.ingredient().getItems()));
			if (!carbon.isEmpty())
				builder.addSlot(RecipeIngredientRole.INPUT, 25, 1).setStandardSlotBackground().addItemStacks(carbon)
						.addRichTooltipCallback((view, tooltip) -> view.getDisplayedItemStack().ifPresent(stack ->
								tooltip.add(JeiText.key("carbon", SmithingData.getCarbonUses(stack)))));
		}
		builder.addSlot(RecipeIngredientRole.OUTPUT, 95, 1).setOutputSlotBackground().addItemStack(recipe.getResult());
	}

	@Override
	protected void lines(R recipe, List<Component> lines)
	{
		if (recipe.getTier() > 0)
			lines.add(JeiText.key(tierKey, recipe.getTier()));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
