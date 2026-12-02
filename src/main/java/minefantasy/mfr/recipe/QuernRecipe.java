/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonObject;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.knowledge.Skill;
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

import javax.annotation.Nullable;

/**
 * Quern recipe (1.12.2 QuernRecipe): grinds the input into a pot.
 * <pre>
 * {"type": "minefantasyreforged:quern", "ingredient": {...}, "pot": {...}, "consume_pot": true, "result": {...},
 *  "research": "", "skill": "provisioning", "skill_xp": 1, "vanilla_xp": 0.2}
 * </pre>
 */
public class QuernRecipe implements Recipe<Container> {

	private final ResourceLocation id;
	private final Ingredient ingredient;
	private final Ingredient pot;
	private final boolean consumePot;
	private final ItemStack result;
	private final String research;
	@Nullable
	private final Skill skill;
	private final int skillXp;
	private final float vanillaXp;

	public QuernRecipe(ResourceLocation id, Ingredient ingredient, Ingredient pot, boolean consumePot, ItemStack result, String research,
			@Nullable Skill skill, int skillXp, float vanillaXp)
	{
		this.id = id;
		this.ingredient = ingredient;
		this.pot = pot;
		this.consumePot = consumePot;
		this.result = result;
		this.research = research;
		this.skill = skill;
		this.skillXp = skillXp;
		this.vanillaXp = vanillaXp;
	}

	public boolean matches(ItemStack input, ItemStack potInput)
	{
		return ingredient.test(input) && (pot.isEmpty() || pot.test(potInput));
	}

	@Override
	public boolean matches(Container container, Level level)
	{
		return matches(container.getItem(0), container.getItem(1));
	}

	public Ingredient getIngredient()
	{
		return ingredient;
	}

	public Ingredient getPot()
	{
		return pot;
	}

	public boolean consumesPot()
	{
		return consumePot;
	}

	public ItemStack getResult()
	{
		return result;
	}

	public String getResearch()
	{
		return research;
	}

	@Nullable
	public Skill getSkill()
	{
		return skill;
	}

	public int getSkillXp()
	{
		return skillXp;
	}

	public float getVanillaXp()
	{
		return vanillaXp;
	}

	@Override
	public ItemStack assemble(Container container, RegistryAccess access)
	{
		return result.copy();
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
		return NonNullList.of(Ingredient.EMPTY, ingredient, pot);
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
		return MFRRecipes.QUERN_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.QUERN.get();
	}

	public static class Serializer implements RecipeSerializer<QuernRecipe> {

		@Override
		public QuernRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			return new QuernRecipe(id, Ingredient.fromJson(json.get("ingredient")),
					json.has("pot") ? Ingredient.fromJson(json.get("pot")) : Ingredient.EMPTY, GsonHelper.getAsBoolean(json, "consume_pot", true),
					CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true), GsonHelper.getAsString(json, "research", ""),
					Skill.byName(GsonHelper.getAsString(json, "skill", "none")), GsonHelper.getAsInt(json, "skill_xp", 0),
					GsonHelper.getAsFloat(json, "vanilla_xp", 0F));
		}

		@Override
		public QuernRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			return new QuernRecipe(id, Ingredient.fromNetwork(buffer), Ingredient.fromNetwork(buffer), buffer.readBoolean(), buffer.readItem(),
					buffer.readUtf(), Skill.byName(buffer.readUtf()), buffer.readVarInt(), buffer.readFloat());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, QuernRecipe recipe)
		{
			recipe.ingredient.toNetwork(buffer);
			recipe.pot.toNetwork(buffer);
			buffer.writeBoolean(recipe.consumePot);
			buffer.writeItem(recipe.result);
			buffer.writeUtf(recipe.research);
			buffer.writeUtf(recipe.skill != null ? recipe.skill.getName() : "none");
			buffer.writeVarInt(recipe.skillXp);
			buffer.writeFloat(recipe.vanillaXp);
		}
	}
}
