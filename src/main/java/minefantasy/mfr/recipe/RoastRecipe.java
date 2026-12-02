/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonObject;
import minefantasy.mfr.init.MFRItems;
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
 * Stove and oven recipe (1.12.2 RoastRecipe):
 * <pre>
 * {"type": "minefantasyreforged:roast", "ingredient": {...}, "result": {...}, "burnt": {...}, "oven": true,
 *  "min_temperature": 150, "max_temperature": 300, "cook_time": 25, "burn_time": 75, "can_burn": true,
 *  "research": "berry_pie", "skill": "provisioning", "skill_xp": 1, "vanilla_xp": 0.2}
 * </pre>
 * Every second the item cooks by heat / 100; it's done at {@code cook_time}, once hotter than the minimum. With
 * {@code can_burn} it burns when the heat goes over the maximum, or when left in past {@code burn_time}.
 */
public class RoastRecipe implements Recipe<Container> {

	private final ResourceLocation id;
	private final Ingredient ingredient;
	private final ItemStack result;
	private final ItemStack burnt;
	private final boolean oven;
	private final int minTemperature;
	private final int maxTemperature;
	private final int cookTime;
	private final int burnTime;
	private final boolean canBurn;
	private final String research;
	@Nullable
	private final Skill skill;
	private final int skillXp;
	private final float vanillaXp;

	public RoastRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, ItemStack burnt, boolean oven, int minTemperature,
			int maxTemperature, int cookTime, int burnTime, boolean canBurn, String research, @Nullable Skill skill, int skillXp, float vanillaXp)
	{
		this.id = id;
		this.ingredient = ingredient;
		this.result = result;
		this.burnt = burnt;
		this.oven = oven;
		this.minTemperature = minTemperature;
		this.maxTemperature = maxTemperature;
		this.cookTime = cookTime;
		this.burnTime = burnTime;
		this.canBurn = canBurn;
		this.research = research;
		this.skill = skill;
		this.skillXp = skillXp;
		this.vanillaXp = vanillaXp;
	}

	/** What a stove makes of food a furnace cooks (1.12.2 canCookBasics): 100-300 degrees, 20 to cook, 80 to burn */
	public static RoastRecipe basic(ItemStack input, ItemStack output)
	{
		ResourceLocation name = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(output.getItem());
		return new RoastRecipe(new ResourceLocation(minefantasy.mfr.MineFantasyReforged.MOD_ID, "basic/" + (name != null ? name.getPath() : "food")),
				Ingredient.of(input.getItem()), output.copy(), new ItemStack(MFRItems.BURNT_FOOD.get()), false, 100, 300, 20, 80, true, "",
				Skill.PROVISIONING, 1, 0.3F);
	}

	public boolean matches(ItemStack input, boolean inOven)
	{
		return oven == inOven && ingredient.test(input);
	}

	@Override
	public boolean matches(Container container, Level level)
	{
		return ingredient.test(container.getItem(0));
	}

	public ItemStack getResult()
	{
		return result;
	}

	public ItemStack getBurnt()
	{
		return burnt;
	}

	public boolean isOven()
	{
		return oven;
	}

	public int getMinTemperature()
	{
		return minTemperature;
	}

	public int getMaxTemperature()
	{
		return maxTemperature;
	}

	public int getCookTime()
	{
		return cookTime;
	}

	public int getBurnTime()
	{
		return burnTime;
	}

	public boolean canBurn()
	{
		return canBurn && !burnt.isEmpty();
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

	public Ingredient getIngredient()
	{
		return ingredient;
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

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.ROAST_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.ROAST.get();
	}

	public static class Serializer implements RecipeSerializer<RoastRecipe> {

		@Override
		public RoastRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			return new RoastRecipe(id, Ingredient.fromJson(json.get("ingredient")),
					CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true),
					json.has("burnt") ? CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "burnt"), true) : ItemStack.EMPTY,
					GsonHelper.getAsBoolean(json, "oven", false), GsonHelper.getAsInt(json, "min_temperature", 0),
					GsonHelper.getAsInt(json, "max_temperature", 10000), GsonHelper.getAsInt(json, "cook_time", 20),
					GsonHelper.getAsInt(json, "burn_time", 0), GsonHelper.getAsBoolean(json, "can_burn", false),
					GsonHelper.getAsString(json, "research", ""), Skill.byName(GsonHelper.getAsString(json, "skill", "none")),
					GsonHelper.getAsInt(json, "skill_xp", 0), GsonHelper.getAsFloat(json, "vanilla_xp", 0F));
		}

		@Override
		public RoastRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			return new RoastRecipe(id, Ingredient.fromNetwork(buffer), buffer.readItem(), buffer.readItem(), buffer.readBoolean(), buffer.readVarInt(),
					buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean(), buffer.readUtf(),
					Skill.byName(buffer.readUtf()), buffer.readVarInt(), buffer.readFloat());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, RoastRecipe recipe)
		{
			recipe.ingredient.toNetwork(buffer);
			buffer.writeItem(recipe.result);
			buffer.writeItem(recipe.burnt);
			buffer.writeBoolean(recipe.oven);
			buffer.writeVarInt(recipe.minTemperature);
			buffer.writeVarInt(recipe.maxTemperature);
			buffer.writeVarInt(recipe.cookTime);
			buffer.writeVarInt(recipe.burnTime);
			buffer.writeBoolean(recipe.canBurn);
			buffer.writeUtf(recipe.research);
			buffer.writeUtf(recipe.skill != null ? recipe.skill.getName() : "none");
			buffer.writeVarInt(recipe.skillXp);
			buffer.writeFloat(recipe.vanillaXp);
		}
	}
}
