/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourWeights;
import minefantasy.mfr.data.DataPrecedence.Source;
import minefantasy.mfr.data.DataPrecedence.SourcedJson;
import minefantasy.mfr.food.FoodEvents;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.tool.ExternalTools;
import minefantasy.mfr.tool.RandomDrops;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * R6: every file of the distributable example datapack (examples/datapack/minefantasy_example, packaged into the
 * GameTest resources as plain files under mfr_example_pack/, so it is not active here) goes through MineFantasy's real
 * loaders: recipes through their serializers and the network round trip, data maps through the map parsers, tags as
 * JSON. Files reusing a built-in id must name something that exists. Installation on a server, priority over the
 * built-ins, client sync and /reload are checked with the release zip on server B (V10).
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExamplePackTests {

	private ExamplePackTests() {}

	private record PackFile(String namespace, String path, JsonObject json) {

		ResourceLocation id(String folder)
		{
			return new ResourceLocation(namespace, path.substring(folder.length() + 1, path.length() - ".json".length()));
		}

		boolean conditionsOnly()
		{
			return json.keySet().equals(java.util.Set.of("conditions"));
		}
	}

	private static List<PackFile> files(List<String> problems)
	{
		List<PackFile> out = new ArrayList<>();
		Path root = ModList.get().getModFileById(MineFantasyReforged.MOD_ID).getFile().findResource("mfr_example_pack", "data");
		if (!Files.isDirectory(root))
		{
			problems.add("example pack not found in the GameTest resources (mfr_example_pack/data)");
			return out;
		}
		try (Stream<Path> walk = Files.walk(root))
		{
			for (Path p : walk.filter(f -> f.toString().endsWith(".json")).sorted().toList())
			{
				String rel = root.relativize(p).toString().replace('\\', '/');
				int slash = rel.indexOf('/');
				try
				{
					out.add(new PackFile(rel.substring(0, slash), rel.substring(slash + 1), JsonParser.parseString(Files.readString(p)).getAsJsonObject()));
				}
				catch (RuntimeException | IOException e)
				{
					problems.add(rel + ": unreadable: " + e.getMessage());
				}
			}
		}
		catch (IOException e)
		{
			problems.add("can't list the example pack: " + e.getMessage());
		}
		return out;
	}

	private static boolean conditionsMet(JsonObject json)
	{
		return !json.has("conditions") || CraftingHelper.processConditions(json, "conditions", ICondition.IContext.EMPTY);
	}

	@GameTest(template = "empty")
	public static void exampleRecipesLoad(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		var server = helper.getLevel().getServer();
		int loaded = 0, skipped = 0;
		for (PackFile file : files(problems))
		{
			if (!file.path().startsWith("recipes/"))
				continue;
			ResourceLocation id = file.id("recipes");
			if (file.namespace().equals(MineFantasyReforged.MOD_ID) && server.getRecipeManager().byKey(id).isEmpty())
				problems.add(id + ": overrides or removes a built-in recipe that doesn't exist");
			if (!conditionsMet(file.json()))
			{
				skipped++;
				if (!file.conditionsOnly() && !file.json().toString().contains("forge:mod_loaded"))
					problems.add(id + ": conditions not met although it doesn't depend on an absent mod");
				continue;
			}
			try
			{
				RecipeSerializer<?> serializer = ForgeRegistries.RECIPE_SERIALIZERS.getValue(new ResourceLocation(file.json().get("type").getAsString()));
				if (serializer == null)
				{
					problems.add(id + ": unknown recipe type " + file.json().get("type"));
					continue;
				}
				Recipe<?> recipe = serializer.fromJson(id, file.json(), ICondition.IContext.EMPTY);
				Recipe<?> copy = roundTrip(serializer, id, recipe);
				if (copy == null || !copy.getId().equals(id) || copy.getType() != recipe.getType()
						|| !net.minecraft.world.item.ItemStack.matches(copy.getResultItem(server.registryAccess()), recipe.getResultItem(server.registryAccess())))
					problems.add(id + ": changed in the network round trip");
				loaded++;
			}
			catch (RuntimeException e)
			{
				problems.add(id + ": " + e);
			}
		}
		if (loaded < 15)
			problems.add("only " + loaded + " example recipes loaded");
		Gt.check(helper, "exampleRecipesLoad", problems, loaded + " recipes parsed and round-tripped, " + skipped + " left out by their conditions");
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static Recipe<?> roundTrip(RecipeSerializer serializer, ResourceLocation id, Recipe<?> recipe)
	{
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		try
		{
			serializer.toNetwork(buf, recipe);
			return serializer.fromNetwork(id, buf);
		}
		finally
		{
			buf.release();
		}
	}

	@GameTest(template = "empty")
	public static void exampleDataMapsLoad(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		var resources = helper.getLevel().getServer().getResourceManager();
		Map<String, List<SourcedJson>> byKind = new LinkedHashMap<>();
		int files = 0;
		for (PackFile file : files(problems))
		{
			String prefix = MineFantasyReforged.MOD_ID + "/";
			if (file.path().startsWith("tags/"))
			{
				for (JsonElement v : file.json().getAsJsonArray("values"))
				{
					String value = v.getAsString();
					if (!value.startsWith("#") && !ForgeRegistries.ITEMS.containsKey(new ResourceLocation(value)))
						problems.add(file.namespace() + ":" + file.path() + ": tag value " + value + " is not an item");
				}
				continue;
			}
			if (!file.path().startsWith(prefix))
				continue;
			String kind = file.path().substring(prefix.length(), file.path().indexOf('/', prefix.length()));
			ResourceLocation id = file.id(prefix + kind);
			if (file.namespace().equals(MineFantasyReforged.MOD_ID)
					&& resources.getResource(new ResourceLocation(file.namespace(), file.path())).isEmpty())
				problems.add(file.namespace() + ":" + file.path() + ": overrides or disables a built-in file that doesn't exist");
			files++;
			if (!conditionsMet(file.json()))
				continue;
			byKind.computeIfAbsent(kind, k -> new ArrayList<>()).add(new SourcedJson(new Source(id, "example", 9), file.json()));
		}
		for (Map.Entry<String, List<SourcedJson>> e : byKind.entrySet())
		{
			String kind = e.getKey();
			List<SourcedJson> list = e.getValue();
			int count = list.size();
			switch (kind)
			{
				case "armour_weights" -> {
					int entries = list.stream().mapToInt(f -> f.json().getAsJsonObject().getAsJsonArray("entries").size()).sum();
					if (ArmourWeights.parse(list, false).size() != entries)
						problems.add("armour_weights: not every entry loaded");
				}
				case "food_stats" -> {
					int entries = list.stream().mapToInt(f -> f.json().getAsJsonObject().getAsJsonArray("entries").size()).sum();
					if (FoodEvents.parse(list, false).size() != entries)
						problems.add("food_stats: not every entry loaded");
				}
				case "forge_fuels", "blast_fuels", "carbon", "heatables" -> {
					if (SmithingData.parse(kind, list).entries().size() != count)
						problems.add(kind + ": not every file loaded");
				}
				case "random_drops" -> {
					if (RandomDrops.parse(list).size() != count)
						problems.add("random_drops: not every file loaded");
				}
				case "crafter_tools", "damage_ratios" -> {
					for (SourcedJson f : list)
						try
						{
							if (ExternalTools.parse(f.source(), f.json().getAsJsonObject(), kind.equals("crafter_tools")) == null
									&& !f.json().toString().contains("farmersdelight:"))
								problems.add(kind + " " + f.source().id() + ": refers to nothing installed");
						}
						catch (RuntimeException ex)
						{
							problems.add(kind + " " + f.source().id() + ": " + ex.getMessage());
						}
				}
				case "materials" -> {
					if (!CustomMaterialRegistry.datapackMaterials(list, ICondition.IContext.EMPTY, false).containsKey("orichalcum"))
						problems.add("materials: orichalcum not defined");
				}
				default -> problems.add("unknown data map folder " + kind);
			}
		}
		for (String kind : List.of("armour_weights", "food_stats", "forge_fuels", "blast_fuels", "carbon", "heatables", "random_drops",
				"crafter_tools", "damage_ratios", "materials"))
			if (!byKind.containsKey(kind))
				problems.add("the example pack has no " + kind + " example");
		Gt.check(helper, "exampleDataMapsLoad", problems, files + " data-map files through the loaders, every map covered");
	}
}
