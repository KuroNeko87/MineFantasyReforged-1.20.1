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

/** Blast furnace recipe (1.12.2 BlastFurnaceRecipe): one item and a carbon use per result */
public class BlastFurnaceRecipe extends SmeltRecipe {

	public BlastFurnaceRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, String research, @Nullable Skill skill, int skillXp,
			float vanillaXp, int tier)
	{
		super(id, ingredient, result, research, skill, skillXp, vanillaXp, tier);
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.BLAST_FURNACE_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.BLAST_FURNACE.get();
	}
}
