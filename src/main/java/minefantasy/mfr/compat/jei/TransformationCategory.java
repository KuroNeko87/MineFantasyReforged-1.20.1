/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.jei;

import minefantasy.mfr.recipe.TransformationRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.Arrays;
import java.util.List;

/** Using a crafting tool on a block in the world: block, tool, what it takes from the inventory, result */
class TransformationCategory extends MFRCategory<TransformationRecipe> {

	TransformationCategory(IGuiHelper gui, ItemLike icon)
	{
		super(gui, MFRJeiTypes.TRANSFORMATION, "transformation", icon, 24 + 4 * JeiText.LINE);
	}

	@Override
	protected int arrowX()
	{
		return 98;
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
	public void setRecipe(IRecipeLayoutBuilder builder, TransformationRecipe recipe, IFocusGroup focuses)
	{
		ItemStack[] inputs = recipe.getInput().getItems();
		if (inputs.length == 0 && recipe.getInputState() != null)
			inputs = new ItemStack[] {new ItemStack(recipe.getInputState().block())};
		builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground().addItemStacks(Arrays.stream(inputs).filter(s -> !s.isEmpty()).toList());
		builder.addSlot(RecipeIngredientRole.CATALYST, 23, 1).setStandardSlotBackground().addItemStacks(JeiText.toolStacks(recipe.getTool()));
		int x = 45;
		for (TransformationRecipe.Consumable consumable : recipe.getConsumables())
		{
			if (x > 63)
				break;
			builder.addSlot(RecipeIngredientRole.INPUT, x, 1).setStandardSlotBackground().addItemStacks(
					Arrays.stream(consumable.ingredient().getItems()).map(s -> s.copyWithCount(consumable.count())).toList());
			x += 18;
		}
		if (!recipe.getOffhand().isEmpty() && x <= 81)
			builder.addSlot(RecipeIngredientRole.INPUT, x, 1).setStandardSlotBackground().addIngredients(recipe.getOffhand())
					.addRichTooltipCallback((view, tooltip) -> tooltip.add(JeiText.key("offhand")));
		TransformationRecipe.StateMatch result = recipe.getResultMatch();
		ItemStack out = result != null ? new ItemStack(result.block()) : recipe.getDrop();
		if (!out.isEmpty() && !out.is(Items.AIR))
			builder.addSlot(RecipeIngredientRole.OUTPUT, 130, 1).setOutputSlotBackground().addItemStack(out);
		if (result != null && !recipe.getDrop().isEmpty())
			builder.addSlot(RecipeIngredientRole.OUTPUT, 156, 1).setStandardSlotBackground().addItemStack(recipe.getDrop());
	}

	@Override
	protected void lines(TransformationRecipe recipe, List<Component> lines)
	{
		lines.add(JeiText.key("transformation_how", recipe.getTool().getDisplayName()));
		if (recipe.getMaxProgress() > 1)
			lines.add(JeiText.key("uses", recipe.getMaxProgress()));
		lines.add(JeiText.research(recipe.getResearch()));
		lines.add(JeiText.skill(recipe.getSkill(), recipe.getSkillXp()));
	}
}
