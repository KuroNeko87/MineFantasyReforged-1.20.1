/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonObject;
import minefantasy.mfr.init.MFRRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Kitchen bench recipe (1.12.2 KitchenBenchShapedRecipe): a carpenter recipe that also makes the bench dirty.
 * <pre>
 * {"type": "minefantasyreforged:kitchen_bench", "pattern": [...], "key": {...}, "result": {...}, "tool": "knife",
 *  "tool_tier": -1, "kitchen_tier": -1, "time": 60, "sound": "minecraft:block.wood.step", "dirt": 4,
 *  "research": "cake", "skill": "provisioning", "skill_xp": 1, "vanilla_xp": 0.3}
 * </pre>
 */
public class KitchenBenchRecipe extends CarpenterRecipe {

	private final float dirt;

	public KitchenBenchRecipe(ResourceLocation id, Common common, ResourceLocation sound, float dirt)
	{
		super(id, common, sound, false);
		this.dirt = dirt;
	}

	/** How much dirtier the bench gets with each craft, before the cook's skill */
	public float getDirt()
	{
		return dirt;
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.KITCHEN_BENCH_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.KITCHEN_BENCH.get();
	}

	public static class Serializer implements RecipeSerializer<KitchenBenchRecipe> {

		@Override
		public KitchenBenchRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			return new KitchenBenchRecipe(id, Common.fromJson(id, json, "kitchen_tier"),
					new ResourceLocation(GsonHelper.getAsString(json, "sound", "minecraft:block.wood.step")),
					GsonHelper.getAsFloat(json, "dirt", 0F));
		}

		@Override
		public KitchenBenchRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			Common common = Common.fromNetwork(buffer);
			return new KitchenBenchRecipe(id, common, buffer.readResourceLocation(), buffer.readFloat());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, KitchenBenchRecipe recipe)
		{
			recipe.writeCommon(buffer);
			buffer.writeResourceLocation(recipe.getSoundId());
			buffer.writeFloat(recipe.dirt);
		}
	}
}
