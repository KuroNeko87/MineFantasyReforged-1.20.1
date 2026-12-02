/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Block transformation (1.12.2 TransformationRecipeStandard/BlockState/Progressive): right-click a block with a
 * crafting tool to turn it into another, taking items from the inventory.
 * <pre>
 * {"type": "minefantasyreforged:transformation", "tool": "saw",
 *  "input": {"item": "minecraft:oak_planks"}                                  (the block's item), or
 *  "input_state": {"block": "minecraft:oak_slab", "properties": {"type": "double"}},
 *  "result": "minecraft:oak_slab"                                             (same-named properties carry over), or
 *  "result_state": {"block": "minecraft:oak_slab", "properties": {"type": "bottom"}},
 *  "progressive": {"property": "bites", "increment": true}                    (each use steps the property; the
 *                                                                              result comes at max_progress),
 *  "consumables": [{"item": "minefantasyreforged:nail", "count": 1}], "offhand": {...}, "drop": {"item": ...},
 *  "drop_on_progress": false, "max_progress": 4, "sound": "minefantasyreforged:block.sawcarpenter",
 *  "research": "", "skill": "construction", "skill_xp": 1, "vanilla_xp": 0.2}
 * </pre>
 */
public class TransformationRecipe implements Recipe<Container> {

	public record Consumable(Ingredient ingredient, int count) {}

	/** A block with some fixed property values */
	public record StateMatch(Block block, Map<String, String> properties) {

		public boolean test(BlockState state)
		{
			if (!state.is(block))
				return false;
			for (Map.Entry<String, String> entry : properties.entrySet())
			{
				Property<?> property = block.getStateDefinition().getProperty(entry.getKey());
				if (property == null || !getName(state, property).equals(entry.getValue()))
					return false;
			}
			return true;
		}

		public BlockState toState()
		{
			BlockState state = block.defaultBlockState();
			for (Map.Entry<String, String> entry : properties.entrySet())
			{
				Property<?> property = block.getStateDefinition().getProperty(entry.getKey());
				if (property != null)
					state = setValue(state, property, entry.getValue());
			}
			return state;
		}

		private static <T extends Comparable<T>> String getName(BlockState state, Property<T> property)
		{
			return property.getName(state.getValue(property));
		}

		private static <T extends Comparable<T>> BlockState setValue(BlockState state, Property<T> property, String value)
		{
			Optional<T> parsed = property.getValue(value);
			return parsed.isPresent() ? state.setValue(property, parsed.get()) : state;
		}

		static StateMatch fromJson(JsonObject json)
		{
			ResourceLocation id = new ResourceLocation(GsonHelper.getAsString(json, "block"));
			Block block = ForgeRegistries.BLOCKS.getValue(id);
			if (block == null || (block == Blocks.AIR && !id.getPath().equals("air")))
				throw new JsonParseException("Unknown block " + id);
			Map<String, String> properties = new LinkedHashMap<>();
			if (json.has("properties"))
				for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(json, "properties").entrySet())
					properties.put(entry.getKey(), entry.getValue().getAsString());
			return new StateMatch(block, properties);
		}

		void toNetwork(FriendlyByteBuf buffer)
		{
			buffer.writeResourceLocation(ForgeRegistries.BLOCKS.getKey(block));
			buffer.writeMap(properties, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeUtf);
		}

		static StateMatch fromNetwork(FriendlyByteBuf buffer)
		{
			Block block = ForgeRegistries.BLOCKS.getValue(buffer.readResourceLocation());
			return new StateMatch(block, buffer.readMap(LinkedHashMap::new, FriendlyByteBuf::readUtf, FriendlyByteBuf::readUtf));
		}
	}

	private final ResourceLocation id;
	private final Tool tool;
	private final Ingredient input;
	@Nullable
	private final StateMatch inputState;
	@Nullable
	private final StateMatch result;
	@Nullable
	private final String progressiveProperty;
	private final boolean increment;
	private final List<Consumable> consumables;
	private final Ingredient offhand;
	private final ItemStack drop;
	private final boolean dropOnProgress;
	private final int maxProgress;
	@Nullable
	private final ResourceLocation sound;
	private final String research;
	@Nullable
	private final Skill skill;
	private final int skillXp;
	private final float vanillaXp;

	public TransformationRecipe(ResourceLocation id, Tool tool, Ingredient input, @Nullable StateMatch inputState, @Nullable StateMatch result,
			@Nullable String progressiveProperty, boolean increment, List<Consumable> consumables, Ingredient offhand, ItemStack drop,
			boolean dropOnProgress, int maxProgress, @Nullable ResourceLocation sound, String research, @Nullable Skill skill, int skillXp,
			float vanillaXp)
	{
		this.id = id;
		this.tool = tool;
		this.input = input;
		this.inputState = inputState;
		this.result = result;
		this.progressiveProperty = progressiveProperty;
		this.increment = increment;
		this.consumables = consumables;
		this.offhand = offhand;
		this.drop = drop;
		this.dropOnProgress = dropOnProgress;
		this.maxProgress = maxProgress;
		this.sound = sound;
		this.research = research;
		this.skill = skill;
		this.skillXp = skillXp;
		this.vanillaXp = vanillaXp;
	}

	/** The tool fits and the block is the input (and isn't already the result) */
	public boolean matches(Tool heldTool, BlockState state)
	{
		if (heldTool != tool)
			return false;
		if (progressiveProperty != null)
			return inputState != null && state.is(inputState.block());
		boolean matches = inputState != null ? inputState.test(state) : !input.isEmpty() && input.test(new ItemStack(state.getBlock()));
		return matches && (result == null || !result.test(state) || inputState != null);
	}

	/** The state the block becomes, carrying over properties both blocks have (stairs' facing, slab type...) */
	public BlockState getResultState(BlockState old)
	{
		if (result == null)
			return Blocks.AIR.defaultBlockState();
		BlockState state = result.toState();
		if (inputState == null)
			for (Property<?> property : old.getProperties())
				if (!result.properties().containsKey(property.getName()) && state.hasProperty(property))
					state = copy(old, state, property);
		return state;
	}

	private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property)
	{
		return to.setValue(property, from.getValue(property));
	}

	/** Progressive recipes: the next step's state, or the result after the last */
	public BlockState getNextState(BlockState old)
	{
		Property<?> property = old.getBlock().getStateDefinition().getProperty(progressiveProperty);
		if (!(property instanceof IntegerProperty integer))
			return getResultState(old);
		int value = old.getValue(integer) + (increment ? 1 : -1);
		if (value >= maxProgress || !integer.getPossibleValues().contains(value))
			return getResultState(old);
		return old.setValue(integer, value);
	}

	public boolean isProgressive()
	{
		return progressiveProperty != null;
	}

	public Tool getTool()
	{
		return tool;
	}

	public Ingredient getInput()
	{
		return input;
	}

	/** The block state it works on when it isn't given as an item */
	@Nullable
	public StateMatch getInputState()
	{
		return inputState;
	}

	/** The block it turns into, or null when it only drops something */
	@Nullable
	public StateMatch getResultMatch()
	{
		return result;
	}

	public List<Consumable> getConsumables()
	{
		return consumables;
	}

	public Ingredient getOffhand()
	{
		return offhand;
	}

	public ItemStack getDrop()
	{
		return drop;
	}

	public boolean dropsOnProgress()
	{
		return dropOnProgress;
	}

	public int getMaxProgress()
	{
		return maxProgress;
	}

	@Nullable
	public ResourceLocation getSound()
	{
		return sound;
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
	public boolean matches(Container container, Level level)
	{
		return false;
	}

	@Override
	public ItemStack assemble(Container container, RegistryAccess access)
	{
		return getResultItem(access).copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height)
	{
		return true;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess access)
	{
		return result != null ? new ItemStack(result.block()) : drop;
	}

	@Override
	public NonNullList<Ingredient> getIngredients()
	{
		return NonNullList.of(Ingredient.EMPTY, input);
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
		return MFRRecipes.TRANSFORMATION_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.TRANSFORMATION.get();
	}

	public static class Serializer implements RecipeSerializer<TransformationRecipe> {

		@Override
		public TransformationRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			Tool tool = Tool.byName(GsonHelper.getAsString(json, "tool"));
			if (tool == null)
				throw new JsonParseException("Unknown tool " + GsonHelper.getAsString(json, "tool"));
			Ingredient input = json.has("input") ? Ingredient.fromJson(json.get("input")) : Ingredient.EMPTY;
			StateMatch inputState = json.has("input_state") ? StateMatch.fromJson(GsonHelper.getAsJsonObject(json, "input_state")) : null;
			StateMatch result = json.has("result_state") ? StateMatch.fromJson(GsonHelper.getAsJsonObject(json, "result_state"))
					: json.has("result") ? StateMatch.fromJson(blockObject(GsonHelper.getAsString(json, "result"))) : null;
			String property = null;
			boolean increment = true;
			if (json.has("progressive"))
			{
				JsonObject progressive = GsonHelper.getAsJsonObject(json, "progressive");
				property = GsonHelper.getAsString(progressive, "property");
				increment = GsonHelper.getAsBoolean(progressive, "increment", true);
			}
			List<Consumable> consumables = new ArrayList<>();
			if (json.has("consumables"))
				for (JsonElement element : GsonHelper.getAsJsonArray(json, "consumables"))
					consumables.add(new Consumable(Ingredient.fromJson(element), GsonHelper.getAsInt(element.getAsJsonObject(), "count", 1)));
			return new TransformationRecipe(id, tool, input, inputState, result, property, increment, consumables,
					json.has("offhand") ? Ingredient.fromJson(json.get("offhand")) : Ingredient.EMPTY,
					json.has("drop") ? CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "drop"), true) : ItemStack.EMPTY,
					GsonHelper.getAsBoolean(json, "drop_on_progress", false), GsonHelper.getAsInt(json, "max_progress", 1),
					json.has("sound") ? new ResourceLocation(GsonHelper.getAsString(json, "sound")) : null,
					GsonHelper.getAsString(json, "research", ""), Skill.byName(GsonHelper.getAsString(json, "skill", "none")),
					GsonHelper.getAsInt(json, "skill_xp", 0), GsonHelper.getAsFloat(json, "vanilla_xp", 0F));
		}

		private static JsonObject blockObject(String block)
		{
			JsonObject object = new JsonObject();
			object.addProperty("block", block);
			return object;
		}

		@Override
		public TransformationRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			Tool tool = Tool.byName(buffer.readUtf());
			Ingredient input = Ingredient.fromNetwork(buffer);
			StateMatch inputState = buffer.readBoolean() ? StateMatch.fromNetwork(buffer) : null;
			StateMatch result = buffer.readBoolean() ? StateMatch.fromNetwork(buffer) : null;
			String property = buffer.readBoolean() ? buffer.readUtf() : null;
			boolean increment = buffer.readBoolean();
			int count = buffer.readVarInt();
			List<Consumable> consumables = new ArrayList<>();
			for (int i = 0; i < count; i++)
				consumables.add(new Consumable(Ingredient.fromNetwork(buffer), buffer.readVarInt()));
			Ingredient offhand = Ingredient.fromNetwork(buffer);
			ItemStack drop = buffer.readItem();
			boolean dropOnProgress = buffer.readBoolean();
			int maxProgress = buffer.readVarInt();
			ResourceLocation sound = buffer.readBoolean() ? buffer.readResourceLocation() : null;
			return new TransformationRecipe(id, tool, input, inputState, result, property, increment, consumables, offhand, drop,
					dropOnProgress, maxProgress, sound, buffer.readUtf(), Skill.byName(buffer.readUtf()), buffer.readVarInt(), buffer.readFloat());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, TransformationRecipe recipe)
		{
			buffer.writeUtf(recipe.tool.getName());
			recipe.input.toNetwork(buffer);
			buffer.writeBoolean(recipe.inputState != null);
			if (recipe.inputState != null)
				recipe.inputState.toNetwork(buffer);
			buffer.writeBoolean(recipe.result != null);
			if (recipe.result != null)
				recipe.result.toNetwork(buffer);
			buffer.writeBoolean(recipe.progressiveProperty != null);
			if (recipe.progressiveProperty != null)
				buffer.writeUtf(recipe.progressiveProperty);
			buffer.writeBoolean(recipe.increment);
			buffer.writeVarInt(recipe.consumables.size());
			for (Consumable consumable : recipe.consumables)
			{
				consumable.ingredient().toNetwork(buffer);
				buffer.writeVarInt(consumable.count());
			}
			recipe.offhand.toNetwork(buffer);
			buffer.writeItem(recipe.drop);
			buffer.writeBoolean(recipe.dropOnProgress);
			buffer.writeVarInt(recipe.maxProgress);
			buffer.writeBoolean(recipe.sound != null);
			if (recipe.sound != null)
				buffer.writeResourceLocation(recipe.sound);
			buffer.writeUtf(recipe.research);
			buffer.writeUtf(recipe.skill != null ? recipe.skill.getName() : "none");
			buffer.writeVarInt(recipe.skillXp);
			buffer.writeFloat(recipe.vanillaXp);
		}
	}
}
