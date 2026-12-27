/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.jei;

import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/**
 * A category with slots on top and the recipe's requirements written underneath. Subclasses add the slots and say
 * where the text starts and what it says.
 */
abstract class MFRCategory<T> extends AbstractRecipeCategory<T> {

	protected static final int WIDTH = 180;
	protected final IGuiHelper gui;
	protected final IDrawableStatic arrow;

	protected MFRCategory(IGuiHelper gui, RecipeType<T> type, String name, ItemLike icon, int height)
	{
		super(type, Component.translatable("jei.minefantasyreforged.category." + name), gui.createDrawableItemLike(icon), WIDTH, height);
		this.gui = gui;
		this.arrow = gui.getRecipeArrow();
	}

	/** Where the text starts */
	protected abstract int textTop();

	/** What it says; null entries are skipped */
	protected abstract void lines(T recipe, List<Component> lines);

	/** Pixels the arrow sits at, or x < 0 for none */
	protected int arrowX()
	{
		return -1;
	}

	protected int arrowY()
	{
		return 0;
	}

	@Override
	public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY)
	{
		if (arrowX() >= 0)
			arrow.draw(graphics, arrowX(), arrowY());
		List<Component> lines = new ArrayList<>();
		lines(recipe, lines);
		lines.removeIf(java.util.Objects::isNull);
		JeiText.draw(graphics, lines, 0, textTop(), WIDTH);
	}
}
