/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/** The crafting grid of a bench, row by row (1.12.2 AnvilCraftMatrix / CarpenterCraftMatrix) */
public class CraftingGrid extends SimpleContainer {

	private final int width;
	private final int height;

	public CraftingGrid(int width, int height)
	{
		super(width * height);
		this.width = width;
		this.height = height;
	}

	/** Copies the first width x height slots of a bench inventory */
	public static CraftingGrid of(IItemHandler inventory, int width, int height)
	{
		CraftingGrid grid = new CraftingGrid(width, height);
		for (int i = 0; i < width * height; i++)
			grid.setItem(i, inventory.getStackInSlot(i));
		return grid;
	}

	public int getWidth()
	{
		return width;
	}

	public int getHeight()
	{
		return height;
	}

	public ItemStack get(int x, int y)
	{
		return x >= 0 && y >= 0 && x < width && y < height ? getItem(x + y * width) : ItemStack.EMPTY;
	}
}
