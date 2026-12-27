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
import minefantasy.mfr.tool.Tool;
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
 * Tanning rack recipe (1.12.2 TannerRecipe): work the hung item with a tool until the craft time is reached; the
 * result is multiplied by the hung stack's size.
 * <pre>
 * {"type": "minefantasyreforged:tanner", "ingredient": {...}, "result": {...}, "tool": "knife", "tool_tier": -1,
 *  "time": 24, "research": "tanning", "skill": "artisanry", "skill_xp": 1, "vanilla_xp": 0.3}
 * </pre>
 */
public class TannerRecipe implements Recipe<Container> {

	private final ResourceLocation id;
	private final Ingredient ingredient;
	private final ItemStack result;
	private final Tool tool;
	private final int toolTier;
	private final int time;
	private final String research;
	@Nullable
	private final Skill skill;
	private final int skillXp;
	private final float vanillaXp;

	public TannerRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, Tool tool, int toolTier, int time, String research,
			@Nullable Skill skill, int skillXp, float vanillaXp)
	{
		this.id = id;
		this.ingredient = ingredient;
		this.result = result;
		this.tool = tool;
		this.toolTier = toolTier;
		this.time = time;
		this.research = research;
		this.skill = skill;
		this.skillXp = skillXp;
		this.vanillaXp = vanillaXp;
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

	public ItemStack getResult()
	{
		return result;
	}

	public Tool getTool()
	{
		return tool;
	}

	public int getToolTier()
	{
		return toolTier;
	}

	public int getTime()
	{
		return time;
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
		return MFRRecipes.TANNER_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.TANNER.get();
	}

	public static class Serializer implements RecipeSerializer<TannerRecipe> {

		@Override
		public TannerRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			return new TannerRecipe(id, Ingredient.fromJson(json.get("ingredient")),
					CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true),
					Tool.byName(GsonHelper.getAsString(json, "tool", "knife")), GsonHelper.getAsInt(json, "tool_tier", -1),
					GsonHelper.getAsInt(json, "time", 10), GsonHelper.getAsString(json, "research", ""),
					Skill.byName(GsonHelper.getAsString(json, "skill", "none")), GsonHelper.getAsInt(json, "skill_xp", 0),
					GsonHelper.getAsFloat(json, "vanilla_xp", 0F));
		}

		@Override
		public TannerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			return new TannerRecipe(id, Ingredient.fromNetwork(buffer), buffer.readItem(), Tool.byName(buffer.readUtf()), buffer.readVarInt(),
					buffer.readVarInt(), buffer.readUtf(), Skill.byName(buffer.readUtf()), buffer.readVarInt(), buffer.readFloat());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, TannerRecipe recipe)
		{
			recipe.ingredient.toNetwork(buffer);
			buffer.writeItem(recipe.result);
			buffer.writeUtf(recipe.tool.getName());
			buffer.writeVarInt(recipe.toolTier);
			buffer.writeVarInt(recipe.time);
			buffer.writeUtf(recipe.research);
			buffer.writeUtf(recipe.skill != null ? recipe.skill.getName() : "none");
			buffer.writeVarInt(recipe.skillXp);
			buffer.writeFloat(recipe.vanillaXp);
		}
	}
}
