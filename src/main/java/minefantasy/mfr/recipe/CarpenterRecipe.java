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
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import javax.annotation.Nullable;

/**
 * Carpenter bench recipe (1.12.2 CarpenterShapedRecipe, CarpenterShapedCustomMaterialRecipe, CarpenterDynamicRecipe):
 * <pre>
 * {"type": "minefantasyreforged:carpenter", "pattern": [...], "key": {...}, "result": {...},
 *  "tool": "hammer", "tool_tier": 0, "carpenter_tier": -1, "time": 7, "sound": "minefantasyreforged:block.hammercarpenter",
 *  "research": "...", "skill": "construction", "skill_xp": 2, "vanilla_xp": 0.5, "custom_material": true,
 *  "mirror": true, "dynamic": "timber"}
 * </pre>
 * Custom material outputs take the metal as main material and the wood as haft, or the wood as main material when
 * there's no metal (troughs). {@code "dynamic": "timber"} gives timber of the plank's wood.
 */
public class CarpenterRecipe extends GridRecipe {

	private final ResourceLocation sound;
	private final boolean timber;

	public CarpenterRecipe(ResourceLocation id, Common common, ResourceLocation sound, boolean timber)
	{
		super(id, common);
		this.sound = sound;
		this.timber = timber;
	}

	public ResourceLocation getSoundId()
	{
		return sound;
	}

	public SoundEvent getSound()
	{
		SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(sound);
		return event != null ? event : SoundEvents.WOOD_HIT;
	}

	@Nullable
	@Override
	public Craft match(CraftingGrid grid)
	{
		Found found = findMatch(grid);
		if (found == null)
			return null;
		Craft craft = makeCraft(found);
		if (!timber)
			return craft;
		ItemStack plank = ItemStack.EMPTY;
		for (int i = 0; i < grid.getContainerSize(); i++)
			if (!grid.getItem(i).isEmpty())
				plank = grid.getItem(i);
		ItemStack output = MFRItems.TIMBER.get().create(TimberRecipe.materialFor(plank).getName(), result.getCount());
		return new Craft(this, output, craft.toolTier(), craft.benchTier(), craft.time(), craft.research());
	}

	@Override
	protected void applyOutputMaterials(ItemStack output, Found found)
	{
		if (found.metal != null)
			MaterialHelper.setMaterial(output, MaterialHelper.SLOT_MAIN, found.metal);
		if (found.wood != null)
			MaterialHelper.setMaterial(output, found.metal == null ? MaterialHelper.SLOT_MAIN : MaterialHelper.SLOT_HAFT, found.wood);
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return MFRRecipes.CARPENTER_SERIALIZER.get();
	}

	@Override
	public RecipeType<?> getType()
	{
		return MFRRecipes.CARPENTER.get();
	}

	public static class Serializer implements RecipeSerializer<CarpenterRecipe> {

		@Override
		public CarpenterRecipe fromJson(ResourceLocation id, JsonObject json)
		{
			return new CarpenterRecipe(id, Common.fromJson(id, json, "carpenter_tier"),
					new ResourceLocation(GsonHelper.getAsString(json, "sound", "minecraft:block.wood.hit")),
					"timber".equals(GsonHelper.getAsString(json, "dynamic", "")));
		}

		@Override
		public CarpenterRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer)
		{
			Common common = Common.fromNetwork(buffer);
			return new CarpenterRecipe(id, common, buffer.readResourceLocation(), buffer.readBoolean());
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, CarpenterRecipe recipe)
		{
			recipe.writeCommon(buffer);
			buffer.writeResourceLocation(recipe.sound);
			buffer.writeBoolean(recipe.timber);
		}
	}
}
