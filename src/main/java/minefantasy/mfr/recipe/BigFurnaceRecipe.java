/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.knowledge.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import javax.annotation.Nullable;

/** Big furnace recipe (1.12.2 BigFurnaceRecipe): smelts one item, needs a furnace of at least its tier */
public class BigFurnaceRecipe extends SmeltRecipe {

	public BigFurnaceRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, String research, @Nullable Skill skill, int skillXp,
			float vanillaXp, int tier)
	{
		super(id, ingredient, result, research, skill, skillXp, vanillaXp, tier);
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.BIG_FURNACE_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.BIG_FURNACE.get();
	}
}
