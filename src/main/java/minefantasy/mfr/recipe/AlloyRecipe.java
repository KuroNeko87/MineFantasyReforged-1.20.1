/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.knowledge.Skill;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Crucible recipe (1.12.2 AlloyRatioRecipe / AlloyShapedRecipe). Two forms:
 * <pre>
 * {"type": "minefantasyreforged:alloy", "crucible_tier": 0, "research": "smelt_bronze", "skill": "artisanry",
 *  "skill_xp": 1, "vanilla_xp": 0.3, "result": {...},
 *  "ratio": [{"ingredient": {...}, "count": 2}, {"ingredient": {...}, "count": 1}], "repeat": 3}
 * </pre>
 * A ratio recipe takes any whole multiple of its ratio (each slot counts once, whatever the stack size), and makes
 * that multiple of its result. Or a 3x3 "pattern" with a "key", like a shaped crafting recipe.
 */
public class AlloyRecipe implements Recipe<CraftingGrid> {

	public record Part(Ingredient ingredient, int count) {}

	private final ResourceLocation id;
	private final ItemStack result;
	private final int crucibleTier;
	private final String research;
	@Nullable
	private final Skill skill;
	private final int skillXp;
	private final float vanillaXp;
	/** Ratio form */
	private final List<Part> ratio;
	private final int repeat;
	/** Shaped form */
	private final int width;
	private final int height;
	private final NonNullList<Ingredient> pattern;

	public AlloyRecipe(ResourceLocation id, ItemStack result, int crucibleTier, String research, @Nullable Skill skill,
			int skillXp, float vanillaXp, List<Part> ratio, int repeat, int width, int height, NonNullList<Ingredient> pattern)
	{
		this.id = id;
		this.result = result;
		this.crucibleTier = crucibleTier;
		this.research = research;
		this.skill = skill;
		this.skillXp = skillXp;
		this.vanillaXp = vanillaXp;
		this.ratio = ratio;
		this.repeat = repeat;
		this.width = width;
		this.height = height;
		this.pattern = pattern;
	}

	/** How many times the recipe fits the grid, 0 when it doesn't match */
	public int match(CraftingGrid grid)
	{
		return ratio.isEmpty() ? matchShaped(grid) : matchRatio(grid);
	}

	private int matchRatio(CraftingGrid grid)
	{
		int[] counts = new int[ratio.size()];
		for (int slot = 0; slot < grid.getContainerSize(); slot++)
		{
			ItemStack stack = grid.getItem(slot);
			if (stack.isEmpty())
				continue;
			int part = -1;
			for (int i = 0; i < ratio.size() && part < 0; i++)
				if (ratio.get(i).ingredient().test(stack))
					part = i;
			if (part < 0)
				return 0;
			counts[part]++;
		}
		int gcd = 0;
		for (int count : counts)
		{
			if (count == 0)
				return 0;
			gcd = gcd(gcd, count);
		}
		for (int i = 0; i < counts.length; i++)
			if (counts[i] / gcd != ratio.get(i).count() || counts[i] % gcd != 0)
				return 0;
		return gcd;
	}

	private static int gcd(int a, int b)
	{
		return b == 0 ? a : gcd(b, a % b);
	}

	private int matchShaped(CraftingGrid grid)
	{
		for (int x = 0; x <= grid.getWidth() - width; x++)
			for (int y = 0; y <= grid.getHeight() - height; y++)
				if (checkShaped(grid, x, y, true) || checkShaped(grid, x, y, false))
					return 1;
		return 0;
	}

	private boolean checkShaped(CraftingGrid grid, int startX, int startY, boolean mirrored)
	{
		for (int x = 0; x < grid.getWidth(); x++)
			for (int y = 0; y < grid.getHeight(); y++)
			{
				int rx = x - startX;
				int ry = y - startY;
				Ingredient ingredient = Ingredient.EMPTY;
				if (rx >= 0 && ry >= 0 && rx < width && ry < height)
					ingredient = pattern.get((mirrored ? width - rx - 1 : rx) + ry * width);
				ItemStack stack = grid.get(x, y);
				if (stack.isEmpty() != ingredient.isEmpty())
					return false;
				if (!stack.isEmpty() && !ingredient.test(stack))
					return false;
			}
		return true;
	}

	/** The output for the grid: the result times the ratio multiple */
	public ItemStack getResult(CraftingGrid grid)
	{
		int times = match(grid);
		if (times <= 0)
			return ItemStack.EMPTY;
		ItemStack out = result.copy();
		out.setCount(Math.min(out.getMaxStackSize(), out.getCount() * times));
		return out;
	}

	public int getCrucibleTier()
	{
		return crucibleTier;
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

	public List<Part> getRatio()
	{
		return ratio;
	}

	public int getRepeat()
	{
		return repeat;
	}

	@Override
	public boolean matches(CraftingGrid grid, Level level)
	{
		return match(grid) > 0;
	}

	@Override
	public ItemStack assemble(CraftingGrid grid, RegistryAccess access)
	{
		return getResult(grid);
	}

	@Override
	public boolean canCraftInDimensions(int gridWidth, int gridHeight)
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
		if (!ratio.isEmpty())
		{
			NonNullList<Ingredient> list = NonNullList.create();
			for (Part part : ratio)
				for (int i = 0; i < part.count(); i++)
					list.add(part.ingredient());
			return list;
		}
		return pattern;
	}

	public boolean isShaped()
	{
		return ratio.isEmpty();
	}

	public int getWidth()
	{
		return width;
	}

	public int getHeight()
	{
		return height;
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
		return MFRRecipes.ALLOY_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.ALLOY.get();
	}

	public static class Serializer implements RecipeSerializer<AlloyRecipe> {

		@Override
		public AlloyRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			ItemStack result = CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true);
			int tier = GsonHelper.getAsInt(json, "crucible_tier", 0);
			String research = GsonHelper.getAsString(json, "research", "");
			Skill skill = Skill.byName(GsonHelper.getAsString(json, "skill", "none"));
			int skillXp = GsonHelper.getAsInt(json, "skill_xp", 0);
			float vanillaXp = GsonHelper.getAsFloat(json, "vanilla_xp", 0F);
			List<Part> ratio = new ArrayList<>();
			if (json.has("ratio"))
			{
				for (JsonElement element : GsonHelper.getAsJsonArray(json, "ratio"))
				{
					JsonObject part = element.getAsJsonObject();
					ratio.add(new Part(Ingredient.fromJson(part.get("ingredient")), GsonHelper.getAsInt(part, "count", 1)));
				}
				if (ratio.isEmpty())
					throw new JsonSyntaxException("Empty ratio in alloy recipe " + id);
				return new AlloyRecipe(id, result, tier, research, skill, skillXp, vanillaXp, ratio,
						GsonHelper.getAsInt(json, "repeat", 1), 0, 0, NonNullList.create());
			}
			JsonArray rows = GsonHelper.getAsJsonArray(json, "pattern");
			JsonObject key = GsonHelper.getAsJsonObject(json, "key");
			int height = rows.size();
			int width = 0;
			for (JsonElement row : rows)
				width = Math.max(width, row.getAsString().length());
			NonNullList<Ingredient> pattern = NonNullList.withSize(width * height, Ingredient.EMPTY);
			for (int y = 0; y < height; y++)
			{
				String row = rows.get(y).getAsString();
				for (int x = 0; x < row.length(); x++)
				{
					String symbol = row.substring(x, x + 1);
					if (symbol.equals(" "))
						continue;
					if (!key.has(symbol))
						throw new JsonSyntaxException("Pattern symbol '" + symbol + "' isn't in the key of " + id);
					pattern.set(x + y * width, Ingredient.fromJson(key.get(symbol)));
				}
			}
			return new AlloyRecipe(id, result, tier, research, skill, skillXp, vanillaXp, List.of(), 1, width, height, pattern);
		}

		@Override
		public AlloyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			ItemStack result = buffer.readItem();
			int tier = buffer.readVarInt();
			String research = buffer.readUtf();
			Skill skill = Skill.byName(buffer.readUtf());
			int skillXp = buffer.readVarInt();
			float vanillaXp = buffer.readFloat();
			List<Part> ratio = buffer.readList(b -> new Part(Ingredient.fromNetwork(b), b.readVarInt()));
			int repeat = buffer.readVarInt();
			int width = buffer.readVarInt();
			int height = buffer.readVarInt();
			NonNullList<Ingredient> pattern = NonNullList.withSize(width * height, Ingredient.EMPTY);
			pattern.replaceAll(ignored -> Ingredient.fromNetwork(buffer));
			return new AlloyRecipe(id, result, tier, research, skill, skillXp, vanillaXp, ratio, repeat, width, height, pattern);
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, AlloyRecipe recipe)
		{
			buffer.writeItem(recipe.result);
			buffer.writeVarInt(recipe.crucibleTier);
			buffer.writeUtf(recipe.research);
			buffer.writeUtf(recipe.skill != null ? recipe.skill.getName() : "none");
			buffer.writeVarInt(recipe.skillXp);
			buffer.writeFloat(recipe.vanillaXp);
			buffer.writeCollection(recipe.ratio, (b, part) -> {
				part.ingredient().toNetwork(b);
				b.writeVarInt(part.count());
			});
			buffer.writeVarInt(recipe.repeat);
			buffer.writeVarInt(recipe.width);
			buffer.writeVarInt(recipe.height);
			for (Ingredient ingredient : recipe.pattern)
				ingredient.toNetwork(buffer);
		}
	}
}
