/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Salvage recipe (1.12.2 SalvageRecipeStandard/Shared): what an item breaks back down into on the salvage bench.
 * <pre>
 * {"type": "minefantasyreforged:salvage", "ingredient": {...},
 *  "outputs": [{"item": "minefantasyreforged:bar", "count": 3, "material_type": "metal_material"}, {"item": "minecraft:stick"}]}
 * </pre>
 * An output with a "material_type" takes the salvaged item's material of that type (its main one first, else its haft).
 */
public class SalvageRecipe implements Recipe<Container> {

	public record Output(ItemStack stack, CustomMaterialType materialType) {}

	private final ResourceLocation id;
	private final Ingredient ingredient;
	private final List<Output> outputs;
	private final String research;
	@Nullable
	private final Skill skill;
	private final int skillXp;
	private final float vanillaXp;

	public SalvageRecipe(ResourceLocation id, Ingredient ingredient, List<Output> outputs, String research, @Nullable Skill skill, int skillXp,
			float vanillaXp)
	{
		this.id = id;
		this.ingredient = ingredient;
		this.outputs = outputs;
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

	public List<Output> getOutputs()
	{
		return outputs;
	}

	/** One piece of an output, with the salvaged item's material where it takes one (1.12.2 tryDeconstruct) */
	public static ItemStack makePiece(Output output, ItemStack salvaged)
	{
		ItemStack piece = output.stack().copyWithCount(1);
		if (output.materialType() != CustomMaterialType.NONE)
		{
			for (CustomMaterial material : new CustomMaterial[] {MaterialHelper.getMain(salvaged), MaterialHelper.getHaft(salvaged)})
				if (material != CustomMaterialRegistry.NONE && material.getType() == output.materialType())
				{
					MaterialHelper.setMaterial(piece, MaterialHelper.SLOT_MAIN, material);
					break;
				}
		}
		return piece;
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
		return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack().copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height)
	{
		return true;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess access)
	{
		return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack();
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
		return MFRRecipes.SALVAGE_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.SALVAGE.get();
	}

	public static class Serializer implements RecipeSerializer<SalvageRecipe> {

		@Override
		public SalvageRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			List<Output> outputs = new ArrayList<>();
			for (JsonElement element : GsonHelper.getAsJsonArray(json, "outputs"))
			{
				JsonObject output = element.getAsJsonObject();
				outputs.add(new Output(CraftingHelper.getItemStack(output, true),
						CustomMaterialType.byName(GsonHelper.getAsString(output, "material_type", ""))));
			}
			return new SalvageRecipe(id, Ingredient.fromJson(json.get("ingredient")), outputs, GsonHelper.getAsString(json, "research", ""),
					Skill.byName(GsonHelper.getAsString(json, "skill", "none")), GsonHelper.getAsInt(json, "skill_xp", 0),
					GsonHelper.getAsFloat(json, "vanilla_xp", 0F));
		}

		@Override
		public SalvageRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			Ingredient ingredient = Ingredient.fromNetwork(buffer);
			int count = buffer.readVarInt();
			List<Output> outputs = new ArrayList<>();
			for (int i = 0; i < count; i++)
				outputs.add(new Output(buffer.readItem(), CustomMaterialType.byName(buffer.readUtf())));
			return new SalvageRecipe(id, ingredient, outputs, buffer.readUtf(), Skill.byName(buffer.readUtf()), buffer.readVarInt(),
					buffer.readFloat());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, SalvageRecipe recipe)
		{
			recipe.ingredient.toNetwork(buffer);
			buffer.writeVarInt(recipe.outputs.size());
			for (Output output : recipe.outputs)
			{
				buffer.writeItem(output.stack());
				buffer.writeUtf(output.materialType().getName());
			}
			buffer.writeUtf(recipe.research);
			buffer.writeUtf(recipe.skill != null ? recipe.skill.getName() : "none");
			buffer.writeVarInt(recipe.skillXp);
			buffer.writeFloat(recipe.vanillaXp);
		}
	}
}
