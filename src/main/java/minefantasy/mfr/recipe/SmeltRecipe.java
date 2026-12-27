/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonObject;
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
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;

import javax.annotation.Nullable;

/**
 * One item in, one result out, with research and XP: the bloomery, big furnace and blast furnace recipes.
 * <pre>
 * {"type": "minefantasyreforged:bloomery", "ingredient": {...}, "result": {...}, "research": "smelt_iron",
 *  "skill": "artisanry", "skill_xp": 1, "vanilla_xp": 0.3, "tier": 0}
 * </pre>
 * "tier" is only used by the big furnace (the furnace's tier must be at least that).
 */
public abstract class SmeltRecipe implements Recipe<Container> {

	private final ResourceLocation id;
	private final Ingredient ingredient;
	private final ItemStack result;
	private final String research;
	@Nullable
	private final Skill skill;
	private final int skillXp;
	private final float vanillaXp;
	private final int tier;

	protected SmeltRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, String research, @Nullable Skill skill, int skillXp,
			float vanillaXp, int tier)
	{
		this.id = id;
		this.ingredient = ingredient;
		this.result = result;
		this.research = research;
		this.skill = skill;
		this.skillXp = skillXp;
		this.vanillaXp = vanillaXp;
		this.tier = tier;
	}

	public boolean matches(ItemStack input)
	{
		return ingredient.test(input);
	}

	@Override
	public boolean matches(Container container, Level level)
	{
		return matches(container.getItem(0));
	}

	public Ingredient getIngredient()
	{
		return ingredient;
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

	public int getTier()
	{
		return tier;
	}

	public ItemStack getResult()
	{
		return result;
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
		return NonNullList.of(Ingredient.EMPTY, ingredient);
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

	public interface Factory<T extends SmeltRecipe> {
		T create(ResourceLocation id, Ingredient ingredient, ItemStack result, String research, @Nullable Skill skill, int skillXp,
				float vanillaXp, int tier);
	}

	public static class Serializer<T extends SmeltRecipe> implements RecipeSerializer<T> {

		private final Factory<T> factory;

		public Serializer(Factory<T> factory)
		{
			this.factory = factory;
		}

		@Override
		public T fromJson(ResourceLocation id, JsonObject json)
		{
			return factory.create(id, Ingredient.fromJson(json.get("ingredient")),
					CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true),
					GsonHelper.getAsString(json, "research", ""), Skill.byName(GsonHelper.getAsString(json, "skill", "none")),
					GsonHelper.getAsInt(json, "skill_xp", 0), GsonHelper.getAsFloat(json, "vanilla_xp", 0F),
					GsonHelper.getAsInt(json, "tier", 0));
		}

		@Override
		public T fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			return factory.create(id, Ingredient.fromNetwork(buffer), buffer.readItem(), buffer.readUtf(),
					Skill.byName(buffer.readUtf()), buffer.readVarInt(), buffer.readFloat(), buffer.readVarInt());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, T recipe)
		{
			recipe.getIngredient().toNetwork(buffer);
			buffer.writeItem(recipe.getResult());
			buffer.writeUtf(recipe.getResearch());
			buffer.writeUtf(recipe.getSkill() != null ? recipe.getSkill().getName() : "none");
			buffer.writeVarInt(recipe.getSkillXp());
			buffer.writeFloat(recipe.getVanillaXp());
			buffer.writeVarInt(recipe.getTier());
		}
	}
}
