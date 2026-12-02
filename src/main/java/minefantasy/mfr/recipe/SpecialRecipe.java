/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.recipe;

import com.google.gson.JsonObject;
import minefantasy.mfr.init.MFRRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;

/**
 * An ornate or dragonforged anvil design (1.12.2 SpecialRecipe): when the anvil makes something matching the
 * ingredient while its output slot holds the catalyst (ornate items, a dragon heart), it makes the result instead,
 * keeping the crafted item's materials and quality.
 * <pre>
 * {"type": "minefantasyreforged:special", "design": "ornate", "ingredient": {...}, "catalyst": {...},
 *  "result": {...}, "research": "craft_ornate"}
 * </pre>
 */
public class SpecialRecipe implements Recipe<Container> {

	public static final String ORNATE = "ornate";
	public static final String DRAGONFORGED = "dragonforged";

	private final ResourceLocation id;
	private final String design;
	private final Ingredient ingredient;
	private final Ingredient catalyst;
	private final ItemStack result;
	private final String research;

	public SpecialRecipe(ResourceLocation id, String design, Ingredient ingredient, Ingredient catalyst, ItemStack result, String research)
	{
		this.id = id;
		this.design = design;
		this.ingredient = ingredient;
		this.catalyst = catalyst;
		this.result = result;
		this.research = research;
	}

	/** The catalyst has to be alone in the slot: the design replaces it (1.12.2 canFitResult) */
	public boolean matches(ItemStack crafted, ItemStack catalystSlot)
	{
		return !crafted.isEmpty() && catalystSlot.getCount() == 1 && ingredient.test(crafted) && catalyst.test(catalystSlot);
	}

	@Override
	public boolean matches(Container container, Level level)
	{
		return matches(container.getItem(0), container.getItem(1));
	}

	/** The design item, with the crafted item's count and NBT (materials, quality, maker) */
	public ItemStack apply(ItemStack crafted)
	{
		ItemStack out = new ItemStack(result.getItem(), crafted.getCount());
		if (crafted.getTag() != null)
			out.setTag(crafted.getTag().copy());
		return out;
	}

	public String getDesign()
	{
		return design;
	}

	public boolean isDragonforged()
	{
		return DRAGONFORGED.equals(design);
	}

	public Ingredient getIngredient()
	{
		return ingredient;
	}

	public Ingredient getCatalyst()
	{
		return catalyst;
	}

	public ItemStack getResult()
	{
		return result;
	}

	public String getResearch()
	{
		return research;
	}

	@Override
	public ItemStack assemble(Container container, RegistryAccess access)
	{
		return apply(container.getItem(0));
	}

	@Override
	public boolean canCraftInDimensions(int width, int height)
	{
		return true;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess access)
	{
		return result;
	}

	@Override
	public NonNullList<Ingredient> getIngredients()
	{
		return NonNullList.of(Ingredient.EMPTY, ingredient, catalyst);
	}

	@Override
	public ResourceLocation getId()
	{
		return id;
	}

	@Override
	public boolean isSpecial()
	{
		return true;
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.SPECIAL_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.SPECIAL.get();
	}

	public static class Serializer implements RecipeSerializer<SpecialRecipe> {

		@Override
		public SpecialRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			return new SpecialRecipe(id, GsonHelper.getAsString(json, "design", ORNATE), Ingredient.fromJson(json.get("ingredient")),
					Ingredient.fromJson(json.get("catalyst")), CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true),
					GsonHelper.getAsString(json, "research", ""));
		}

		@Override
		public SpecialRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			return new SpecialRecipe(id, buffer.readUtf(), Ingredient.fromNetwork(buffer), Ingredient.fromNetwork(buffer), buffer.readItem(),
					buffer.readUtf());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, SpecialRecipe recipe)
		{
			buffer.writeUtf(recipe.design);
			recipe.ingredient.toNetwork(buffer);
			recipe.catalyst.toNetwork(buffer);
			buffer.writeItem(recipe.result);
			buffer.writeUtf(recipe.research);
		}
	}
}
