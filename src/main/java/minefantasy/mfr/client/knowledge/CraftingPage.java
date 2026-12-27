/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.crafting.IShapedRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A crafting table recipe in a 3x3 grid, cycling between recipes and ingredient options (1.12.2 EntryPageRecipeBase) */
public class CraftingPage implements EntryPage {

	private static final ResourceLocation GRID = MineFantasyReforged.id("textures/gui/knowledge/craft_grid.png");

	private final List<Recipe<?>> recipes;

	private CraftingPage(List<Recipe<?>> recipes)
	{
		this.recipes = recipes;
	}

	@Nullable
	public static CraftingPage create(List<ResourceLocation> ids)
	{
		List<Recipe<?>> recipes = new ArrayList<>();
		if (Minecraft.getInstance().level == null)
			return null;
		for (ResourceLocation id : ids)
			Minecraft.getInstance().level.getRecipeManager().byKey(id).ifPresent(recipes::add);
		return recipes.isEmpty() ? null : new CraftingPage(recipes);
	}

	@Override
	public void render(GuiGraphics graphics, KnowledgeEntryScreen screen, int x, int y, int mouseX, int mouseY)
	{
		graphics.blit(GRID, x, y, 0, 0, WIDTH, HEIGHT);
		Component method = Component.literal("<").append(Component.translatable("method.workbench")).append(">");
		graphics.drawString(screen.font(), method, x + WIDTH / 2 - screen.font().width(method) / 2, y + 175, 0, false);
		Recipe<?> recipe = screen.cycle(recipes);
		NonNullList<Ingredient> ingredients = recipe.getIngredients();
		int gridWidth = recipe instanceof IShapedRecipe<?> shaped ? shaped.getRecipeWidth() : 3;
		for (int i = 0; i < ingredients.size() && i < 9; i++)
		{
			ItemStack[] options = ingredients.get(i).getItems();
			if (options.length == 0)
				continue;
			ItemStack stack = screen.cycle(Arrays.asList(options));
			screen.renderItem(graphics, stack, x + (i % gridWidth) * 29 + 51, y + (i / gridWidth) * 29 + 86, mouseX, mouseY);
		}
		ItemStack result = recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
		screen.renderItem(graphics, result, x + 80, y + 42, mouseX, mouseY);
	}
}
