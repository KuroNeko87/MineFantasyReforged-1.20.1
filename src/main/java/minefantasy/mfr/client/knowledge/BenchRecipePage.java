/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.client.bench.BenchGui;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.recipe.AnvilRecipe;
import minefantasy.mfr.recipe.CarpenterRecipe;
import minefantasy.mfr.recipe.GridRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An anvil (6x4) or carpenter bench (4x4) recipe in the research book (1.12.2 EntryPageRecipeAnvil /
 * EntryPageRecipeCarpenter): the grid, the result, and the tool and bench tiers. Inputs that must be heated get the
 * small flame mark. Custom material recipes cycle through the materials, with the result made of the shown one.
 */
public class BenchRecipePage implements EntryPage {

	private static final ResourceLocation ANVIL_GRID = MineFantasyReforged.id("textures/gui/knowledge/anvil_grid.png");
	private static final ResourceLocation CARPENTER_GRID = MineFantasyReforged.id("textures/gui/knowledge/carpenter_grid.png");

	private final List<GridRecipe> recipes;
	private final boolean anvil;

	private BenchRecipePage(List<GridRecipe> recipes, boolean anvil)
	{
		this.recipes = recipes;
		this.anvil = anvil;
	}

	/**
	 * The book names recipes by their 1.12.2 id ("minefantasyreforged:bar"); they live in recipes/anvil and
	 * recipes/carpenter now ("minefantasyreforged:anvil/bar").
	 */
	@Nullable
	public static BenchRecipePage create(List<ResourceLocation> ids, boolean anvil)
	{
		if (Minecraft.getInstance().level == null)
			return null;
		List<GridRecipe> recipes = new ArrayList<>();
		String folder = anvil ? "anvil/" : "carpenter/";
		for (ResourceLocation id : ids)
		{
			ResourceLocation moved = new ResourceLocation(id.getNamespace(), folder + id.getPath());
			for (ResourceLocation key : List.of(moved, id))
			{
				var recipe = Minecraft.getInstance().level.getRecipeManager().byKey(key);
				if (recipe.isPresent() && (anvil ? recipe.get() instanceof AnvilRecipe : recipe.get() instanceof CarpenterRecipe))
				{
					recipes.add((GridRecipe) recipe.get());
					break;
				}
			}
		}
		return recipes.isEmpty() ? null : new BenchRecipePage(recipes, anvil);
	}

	@Override
	public void render(GuiGraphics graphics, KnowledgeEntryScreen screen, int x, int y, int mouseX, int mouseY)
	{
		graphics.blit(anvil ? ANVIL_GRID : CARPENTER_GRID, x, y, 0, 0, WIDTH, HEIGHT);
		GridRecipe recipe = screen.cycle(recipes);
		BenchGui.drawToolIcon(graphics, recipe.getTool().getName(), recipe.getToolTier(), x + 34, y + 51, true);
		BenchGui.drawToolIcon(graphics, anvil ? "anvil" : "carpenter", recipe.getBenchTier(), x + 124, y + 51, true);
		Component method = Component.literal("<").append(Component.translatable(anvil ? "tooltype.anvil" : "method.carpenter")).append(">");
		graphics.drawString(screen.font(), method, x + WIDTH / 2 - screen.font().width(method) / 2, y + 175, 0, false);

		int gridWidth = anvil ? 6 : 4;
		int gridHeight = 4;
		// slot positions in the grid textures (1.12.2 EntryPageRecipeAnvil/Carpenter): the carpenter's slots are 23 apart
		int left = anvil ? 36 : 46;
		int top = anvil ? 76 : 80;
		int pitch = anvil ? 18 : 23;
		String metal = null;
		String wood = null;
		for (int row = 0; row < recipe.getHeight() && row < gridHeight; row++)
			for (int col = 0; col < recipe.getWidth() && col < gridWidth; col++)
			{
				Ingredient ingredient = recipe.getIngredients().get(col + row * recipe.getWidth());
				ItemStack[] options = ingredient.getItems();
				if (options.length == 0)
					continue;
				ItemStack stack = screen.cycle(Arrays.asList(options));
				CustomMaterial material = materialOf(stack);
				if (material.getType() == CustomMaterialType.METAL_MATERIAL && metal == null)
					metal = material.getName();
				else if (material.getType() == CustomMaterialType.WOOD_MATERIAL && wood == null)
					wood = material.getName();
				int itemX = x + left + col * pitch;
				int itemY = y + top + row * pitch;
				screen.renderItem(graphics, stack, itemX, itemY, mouseX, mouseY);
				if (anvil && needsHeat(stack))
				{
					graphics.pose().pushPose();
					graphics.pose().translate(0, 0, 300);
					graphics.blit(ANVIL_GRID, itemX, itemY, 248, 0, 8, 8);
					graphics.pose().popPose();
				}
			}
		screen.renderItem(graphics, resultFor(recipe, metal, wood), x + 80, y + 42, mouseX, mouseY);
	}

	private static CustomMaterial materialOf(ItemStack stack)
	{
		CustomMaterial material = MaterialHelper.getMain(stack);
		if (material != CustomMaterialRegistry.NONE)
			return material;
		for (CustomMaterial metal : CustomMaterialRegistry.getList(CustomMaterialType.METAL_MATERIAL))
			if (metal.isMadeFrom(stack))
				return metal;
		return CustomMaterialRegistry.NONE;
	}

	/** Metal that has to come off the forge: ingots, bars, hunks, rivets */
	private static boolean needsHeat(ItemStack stack)
	{
		if (stack.is(MFRItems.BAR.get()) || stack.is(MFRItems.METAL_HUNK.get()) || stack.is(MFRItems.RIVET.get()))
			return true;
		return Heatable.canHeat(stack);
	}

	/** The output in the material the inputs currently show */
	private ItemStack resultFor(GridRecipe recipe, @Nullable String metal, @Nullable String wood)
	{
		ItemStack result = recipe.getResultItem(Minecraft.getInstance().level.registryAccess()).copy();
		if (!recipe.isCustomMaterial())
			return result;
		if (metal != null)
			MaterialHelper.setMaterial(result, MaterialHelper.SLOT_MAIN, metal);
		if (wood != null)
			MaterialHelper.setMaterial(result, metal == null && !anvil ? MaterialHelper.SLOT_MAIN : MaterialHelper.SLOT_HAFT, wood);
		return result;
	}
}
