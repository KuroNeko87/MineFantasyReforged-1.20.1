/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import minefantasy.mfr.armour.ArmourDesign;
import minefantasy.mfr.armour.ArmourWeights;
import minefantasy.mfr.heating.SmithingData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.List;

/** Checks that run the same on the client and the server (no client classes here, so a dedicated server can load it) */
public final class HarnessProbes {

	private HarnessProbes() {}

	/**
	 * The harness datapack's overrides as this side sees them (R3-03, R5-01): "present" = leather horse armour heavy
	 * 9 kg (no competing file), turtle helmet heavy 9 kg (beats the built-in medium 12 from a different file id: higher
	 * datapack), coal forge fuel 777/888 (same-id replacement of the built-in 900/1500); "absent" = no horse entry,
	 * turtle medium 12, coal 900/1500; anything else is "mixed".
	 */
	public static String overrideState()
	{
		ArmourWeights.Entry horse = ArmourWeights.get(new ItemStack(Items.LEATHER_HORSE_ARMOR));
		ArmourWeights.Entry turtle = ArmourWeights.get(new ItemStack(Items.TURTLE_HELMET));
		SmithingData.ForgeFuel coal = SmithingData.getFuel(new ItemStack(Items.COAL));
		boolean horseOn = horse != null && horse.weightClass() == ArmourDesign.WeightClass.HEAVY && horse.weight() == 9F;
		boolean turtleOn = turtle != null && turtle.weightClass() == ArmourDesign.WeightClass.HEAVY && turtle.weight() == 9F;
		boolean turtleBuiltIn = turtle != null && turtle.weightClass() == ArmourDesign.WeightClass.MEDIUM && turtle.weight() == 12F;
		boolean coalOn = coal != null && coal.duration() == 777F && coal.temperature() == 888;
		boolean coalBuiltIn = coal != null && coal.duration() == 900F && coal.temperature() == 1500;
		if (horseOn && turtleOn && coalOn)
			return "present";
		if (horse == null && turtleBuiltIn && coalBuiltIn)
			return "absent";
		return "mixed (horse " + horse + ", turtle " + turtle + ", coal " + (coal == null ? null : coal.duration() + "/" + coal.temperature()) + ")";
	}

	// ---- R6: the example datapack (examples/datapack/minefantasy_example) on server B --------------------------------

	/** One new recipe per configurable recipe type, as the example pack defines them */
	static final List<String> EXAMPLE_RECIPES = List.of("mfr_example:anvil/chain_from_nuggets", "mfr_example:anvil/arrowheads_from_two_hunks",
			"mfr_example:carpenter/barrel", "mfr_example:kitchen_bench/pumpkin_seeds", "mfr_example:alloy/orichalcum_bar",
			"mfr_example:bloomery/copper_bars_from_raw_block", "mfr_example:big_furnace/brick", "mfr_example:blast_furnace/pig_iron_from_raw_iron",
			"mfr_example:quern/bone_meal", "mfr_example:roast/dried_kelp", "mfr_example:salvage/lantern", "mfr_example:tanner/rabbit_leather",
			"mfr_example:transformation/melon_slices");

	/**
	 * What the example datapack changes, as this side sees it. Recipes (synced to clients, which is what JEI shows),
	 * the same-id recipe override and removal, and the synced data maps are checked on both sides; random drops and
	 * food stats exist on the server only.
	 */
	public static List<String> examplePack(RecipeManager recipes, boolean server)
	{
		List<String> problems = new ArrayList<>();
		for (String id : EXAMPLE_RECIPES)
			if (recipes.byKey(new ResourceLocation(id)).isEmpty())
				problems.add("recipe " + id + " missing");
		if (server && recipes.byKey(new ResourceLocation("mfr_example:carpenter/farmersdelight_cutting_board")).isPresent()
				!= net.minecraftforge.fml.ModList.get().isLoaded("farmersdelight"))
			problems.add("the Farmer's Delight recipe must load exactly when Farmer's Delight is installed");
		var bench = recipes.byKey(new ResourceLocation("minefantasyreforged:carpenter/research_bench"));
		if (bench.isEmpty() || !(bench.get() instanceof minefantasy.mfr.recipe.CarpenterRecipe carpenter) || carpenter.getTime() != 5)
			problems.add("same-id override of carpenter/research_bench (time 5) not in effect");
		var ornate = recipes.byKey(new ResourceLocation("minefantasyreforged:special/ornate_knife"));
		if (ornate.isEmpty() || !(ornate.get() instanceof minefantasy.mfr.recipe.SpecialRecipe special)
				|| !special.getCatalyst().test(new ItemStack(Items.AMETHYST_SHARD)))
			problems.add("same-id override of special/ornate_knife (catalyst tag with amethyst) not in effect");
		if (recipes.byKey(new ResourceLocation("minefantasyreforged:salvage/acacia_fence")).isPresent())
			problems.add("removed recipe salvage/acacia_fence still present");
		// data maps
		ArmourWeights.Entry turtle = ArmourWeights.get(new ItemStack(Items.TURTLE_HELMET));
		if (turtle == null || turtle.weight() != 9F || turtle.weightClass() != ArmourDesign.WeightClass.HEAVY)
			problems.add("armour weight turtle helmet " + turtle + ", example: heavy 9");
		ArmourWeights.Entry horse = ArmourWeights.get(new ItemStack(Items.LEATHER_HORSE_ARMOR));
		if (horse == null || horse.weight() != 4F || horse.slows())
			problems.add("armour weight leather horse armour " + horse + ", example: light 4, not slowing");
		expectFuel(problems, Items.CHARCOAL, 1500F, 1800, "same-id override of forge_fuels/charcoal");
		expectFuel(problems, Items.DRIED_KELP_BLOCK, 1600F, 600, "new forge fuel");
		expectFuel(problems, Items.OAK_PLANKS, 150F, 400, "tag-based forge fuel (#minecraft:planks)");
		if (SmithingData.getBlastBurnTime(new ItemStack(Items.CHARCOAL)) != 1600)
			problems.add("blast fuel charcoal " + SmithingData.getBlastBurnTime(new ItemStack(Items.CHARCOAL)) + ", example (beats the built-in #coals entry): 1600");
		if (SmithingData.getCarbonUses(new ItemStack(Items.BLAZE_POWDER)) != 4)
			problems.add("carbon blaze powder " + SmithingData.getCarbonUses(new ItemStack(Items.BLAZE_POWDER)) + ", example: 4");
		SmithingData.HeatableEntry chain = SmithingData.getHeatable(new ItemStack(Items.CHAIN));
		if (chain == null || chain.workable() != 900 || chain.unstable() != 1600)
			problems.add("heatable chain " + chain + ", example: 900/1600");
		ItemStack shears = new ItemStack(Items.SHEARS);
		if (minefantasy.mfr.tool.ToolHelper.getToolType(shears) != minefantasy.mfr.tool.Tool.SHEARS || minefantasy.mfr.tool.ToolHelper.getCrafterTier(shears) != 1)
			problems.add("crafter tool vanilla shears: " + minefantasy.mfr.tool.ToolHelper.getToolType(shears) + "/" + minefantasy.mfr.tool.ToolHelper.getCrafterTier(shears));
		float[] trident = minefantasy.mfr.armour.ArmourCalculator.getRatioForWeapon(null, new ItemStack(Items.TRIDENT));
		if (trident == null || trident[0] != 0F || trident[1] != 1F || trident[2] != 3F)
			problems.add("damage ratio trident " + java.util.Arrays.toString(trident) + ", example: 0/1/3");
		minefantasy.mfr.material.CustomMaterial orichalcum = minefantasy.mfr.material.CustomMaterialRegistry.getMaterial("orichalcum");
		if (orichalcum == minefantasy.mfr.material.CustomMaterialRegistry.NONE || orichalcum.getHardness() != 2.6F)
			problems.add("material orichalcum " + (orichalcum == minefantasy.mfr.material.CustomMaterialRegistry.NONE ? "missing" : "hardness " + orichalcum.getHardness()));
		if (server)
		{
			if (minefantasy.mfr.food.FoodEvents.getCustomStats(new ItemStack(Items.COOKED_BEEF)) == minefantasy.mfr.food.FoodStats.NONE)
				problems.add("food stats for cooked beef missing");
			var drops = minefantasy.mfr.tool.RandomDrops.getEntries();
			if (drops.stream().noneMatch(e -> e.drop().is(Items.GOLD_NUGGET) && e.tool() == minefantasy.mfr.tool.RandomDrops.Tool.TROW))
				problems.add("new random drop (gold nugget from sand) missing");
			if (drops.stream().anyMatch(e -> String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.drop().getItem())).equals("minefantasyreforged:diamond_shards")
					&& e.tool() == minefantasy.mfr.tool.RandomDrops.Tool.HANDPICK && e.matches(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState())))
				problems.add("disabled random drop (diamond shards from stone) still active");
		}
		return problems;
	}

	/** The example recipes this side has, as a hash (the client sends it, the server compares with its own) */
	public static String exampleRecipeHash(RecipeManager recipes)
	{
		List<String> ids = new ArrayList<>();
		for (Recipe<?> recipe : recipes.getRecipes())
			if (recipe.getId().getNamespace().equals("mfr_example") || recipe.getId().getNamespace().equals("minefantasyreforged")
					&& (recipe.getId().getPath().equals("carpenter/research_bench") || recipe.getId().getPath().equals("special/ornate_knife")))
				ids.add(recipe.getId() + "=" + net.minecraftforge.registries.ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType()));
		ids.sort(null);
		return Integer.toHexString(String.join(",", ids).hashCode()) + "-" + ids.size();
	}

	private static void expectFuel(List<String> problems, net.minecraft.world.item.Item item, float duration, int temperature, String what)
	{
		SmithingData.ForgeFuel fuel = SmithingData.getFuel(new ItemStack(item));
		if (fuel == null || fuel.duration() != duration || fuel.temperature() != temperature)
			problems.add(what + ": " + item + " " + (fuel == null ? "none" : fuel.duration() + "/" + fuel.temperature()) + ", example " + duration + "/" + temperature);
	}
}
