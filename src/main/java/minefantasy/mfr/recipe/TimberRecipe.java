/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Two planks of the same kind stacked vertically -> 4 timber of the matching wood material (1.12.2 RecipeTimberDynamic).
 * Planks without a wood material give scrap wood timber.
 */
public class TimberRecipe extends CustomRecipe {

	public static final String SCRAP_WOOD = "scrap_wood";

	public TimberRecipe(ResourceLocation id, CraftingBookCategory category)
	{
		super(id, category);
	}

	@Override
	public boolean matches(CraftingContainer grid, Level level)
	{
		return findPlank(grid) != null;
	}

	/** @return the plank stack when the grid holds exactly two identical planks, one above the other */
	private static ItemStack findPlank(CraftingContainer grid)
	{
		int first = -1;
		int second = -1;
		for (int i = 0; i < grid.getContainerSize(); i++)
		{
			ItemStack stack = grid.getItem(i);
			if (stack.isEmpty())
				continue;
			if (!stack.is(ItemTags.PLANKS))
				return null;
			if (first < 0)
				first = i;
			else if (second < 0)
				second = i;
			else
				return null;
		}
		if (second < 0 || second - first != grid.getWidth())
			return null;
		ItemStack top = grid.getItem(first);
		return ItemStack.isSameItemSameTags(top, grid.getItem(second)) ? top : null;
	}

	@Override
	public ItemStack assemble(CraftingContainer grid, RegistryAccess access)
	{
		ItemStack plank = findPlank(grid);
		if (plank == null)
			return ItemStack.EMPTY;
		return MFRItems.TIMBER.get().create(materialFor(plank).getName(), 4);
	}

	public static CustomMaterial materialFor(ItemStack plank)
	{
		for (CustomMaterial material : CustomMaterialRegistry.getList(CustomMaterialType.WOOD_MATERIAL))
			if (!SCRAP_WOOD.equals(material.getName()) && material.isMadeFrom(plank))
				return material;
		return CustomMaterialRegistry.getMaterial(SCRAP_WOOD);
	}

	@Override
	public boolean canCraftInDimensions(int width, int height)
	{
		return height >= 2;
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.TIMBER.get();
	}
}
