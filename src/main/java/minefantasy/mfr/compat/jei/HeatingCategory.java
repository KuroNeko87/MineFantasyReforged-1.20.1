/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.SmithingData;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/** What heats in a forge and how hot it must be to work on the anvil (the smithing data the server loaded) */
class HeatingCategory extends MFRCategory<SmithingData.HeatableEntry> {

	HeatingCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.HEATING, "heating", icon, 24 + 3 * JeiText.LINE);
	}

	@Override
	protected int textTop()
	{
		return 24;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, SmithingData.HeatableEntry entry, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addIngredients(entry.ingredient());
	}

	@Override
	protected void lines(SmithingData.HeatableEntry entry, List<Component> lines)
	{
		if (!entry.fromMaterial())
		{
			lines.add(JeiText.key("workable", entry.workable()));
			lines.add(JeiText.key("unstable", entry.unstable()));
		}
	}

	/** Material-based entries depend on the metal shown, so their numbers follow the cycling slot */
	@Override
	public void draw(SmithingData.HeatableEntry entry, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY)
	{
		List<Component> lines = new ArrayList<>();
		if (entry.fromMaterial())
		{
			ItemStack shown = slots.getSlotViews().isEmpty() ? ItemStack.EMPTY : slots.getSlotViews().get(0).getDisplayedItemStack().orElse(ItemStack.EMPTY);
			Heatable.Stats stats = shown.isEmpty() ? null : Heatable.getStats(shown);
			if (stats != null)
			{
				lines.add(JeiText.key("workable", stats.workable()));
				lines.add(JeiText.key("unstable", stats.unstable()));
			}
			lines.add(JeiText.key("by_metal"));
		}
		else
			lines(entry, lines);
		lines.add(JeiText.key("heating_how"));
		JeiText.draw(graphics, lines, 0, textTop(), WIDTH);
	}
}
