/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.recipe.SalvageRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Salvage bench: what an item breaks back down into. Pieces marked so take the salvaged item's material. */
class SalvageCategory extends MFRCategory<SalvageRecipe> {

	SalvageCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.SALVAGE, "salvage", icon, 40 + 3 * JeiText.LINE);
	}

	@Override
	protected int arrowX()
	{
		return 24;
	}

	@Override
	protected int arrowY()
	{
		return 10;
	}

	@Override
	protected int textTop()
	{
		return 40;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, SalvageRecipe recipe, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 10).setStandardSlotBackground().addIngredients(recipe.getIngredients().get(0));
		int i = 0;
		for (SalvageRecipe.Output output : recipe.getOutputs())
		{
			if (i >= 12)
				break;
			var slot = builder.addSlot(RecipeIngredientRole.OUTPUT, 56 + (i % 6) * 18, 1 + (i / 6) * 18).setStandardSlotBackground()
					.addItemStack(output.stack());
			if (output.materialType() != CustomMaterialType.NONE)
				slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(JeiText.key("salvage_material")));
			i++;
		}
	}

	@Override
	protected void lines(SalvageRecipe recipe, List<Component> lines)
	{
		lines.add(JeiText.key("salvage_how"));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
