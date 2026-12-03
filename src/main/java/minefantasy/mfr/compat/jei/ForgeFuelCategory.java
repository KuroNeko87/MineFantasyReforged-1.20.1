/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.heating.SmithingData;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Forge fuels: how hot and how long they burn, whether they light a forge, refined fuel */
class ForgeFuelCategory extends MFRCategory<SmithingData.ForgeFuel> {

	ForgeFuelCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.FORGE_FUEL, "forge_fuel", icon, 24 + 4 * JeiText.LINE);
	}

	@Override
	protected int textTop()
	{
		return 24;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, SmithingData.ForgeFuel fuel, IFocusGroup focuses)
	{
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addIngredients(fuel.ingredient());
	}

	@Override
	protected void lines(SmithingData.ForgeFuel fuel, List<Component> lines)
	{
		lines.add(JeiText.key("fuel_temperature", fuel.temperature()));
		lines.add(JeiText.key("fuel_duration", String.format("%.0f", fuel.duration())));
		if (fuel.lights())
			lines.add(JeiText.key("fuel_lights"));
		if (fuel.refined())
			lines.add(JeiText.key("fuel_refined"));
	}
}
