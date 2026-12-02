/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** An empty syringe and a drinkable (or lingering) potion make a filled syringe (1.12.2 RecipeSyringe) */
public class SyringeRecipe extends CustomRecipe {

	public SyringeRecipe(ResourceLocation id, CraftingBookCategory category)
	{
		super(id, category);
	}

	/** The potion, or empty when the grid isn't exactly one empty syringe and one potion */
	private static ItemStack find(CraftingContainer grid)
	{
		ItemStack syringe = ItemStack.EMPTY;
		ItemStack potion = ItemStack.EMPTY;
		for (int i = 0; i < grid.getContainerSize(); i++)
		{
			ItemStack stack = grid.getItem(i);
			if (stack.isEmpty())
				continue;
			if (stack.is(MFRItems.SYRINGE_EMPTY.get()) && syringe.isEmpty())
				syringe = stack;
			else if ((stack.is(Items.POTION) || stack.is(Items.LINGERING_POTION)) && potion.isEmpty())
				potion = stack;
			else
				return ItemStack.EMPTY;
		}
		return syringe.isEmpty() ? ItemStack.EMPTY : potion;
	}

	@Override
	public boolean matches(CraftingContainer grid, Level level)
	{
		return !find(grid).isEmpty();
	}

	@Override
	public ItemStack assemble(CraftingContainer grid, RegistryAccess access)
	{
		ItemStack potion = find(grid);
		return potion.isEmpty() ? ItemStack.EMPTY : PotionUtils.setPotion(new ItemStack(MFRItems.SYRINGE.get()), PotionUtils.getPotion(potion));
	}

	@Override
	public boolean canCraftInDimensions(int width, int height)
	{
		return width * height >= 2;
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.SYRINGE.get();
	}
}
