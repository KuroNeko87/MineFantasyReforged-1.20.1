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
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourDesign;
import minefantasy.mfr.armour.ArmourWeights;
import minefantasy.mfr.data.DataPrecedence;
import minefantasy.mfr.data.DataPrecedence.Source;
import minefantasy.mfr.data.DataPrecedence.SourcedJson;
import minefantasy.mfr.food.FoodEvents;
import minefantasy.mfr.food.FoodStats;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.tool.ExternalTools;
import minefantasy.mfr.tool.RandomDrops;
import minefantasy.mfr.tool.Tool;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * R5-01: the shared datapack override policy ({@link DataPrecedence}, D-R5-06) and its use by every data map:
 * same-id replacement is Minecraft's (checked with a real datapack in V10), different ids → higher datapack, equal
 * priority → later full resource id; crafter_tools and damage_ratios keep "exact id beats tag" first; random drops add
 * up. Synthetic files give each map a higher-pack and an equal-priority conflict; the fixtures in
 * data/mfr_gametest/minefantasyreforged (a_/z_gt_conflict armour weights, a_/z_gt_kelp forge fuels, a_/z_gt_sponge
 * random drops) go through the real loading path, where all mods' data share one pack.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DataPrecedenceTests {

	private DataPrecedenceTests() {}

	private static final String LOW = "mod_resources", HIGH = "file/override";

	private static Source src(String id, String pack, int rank)
	{
		return new Source(new ResourceLocation(id), pack, rank);
	}

	private static SourcedJson file(Source source, String json)
	{
		return new SourcedJson(source, JsonParser.parseString(json));
	}

	/** Files as {@link DataPrecedence#read} hands them over: lowest precedence first */
	private static List<SourcedJson> sorted(SourcedJson... files)
	{
		List<SourcedJson> list = new ArrayList<>(List.of(files));
		list.sort(Comparator.comparing(SourcedJson::source, Source.ORDER));
		return list;
	}

	// ---------------------------------------------------------------------------------------------------------------

	/** The shared rule itself */
	@GameTest(template = "empty")
	public static void sharedRule(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		Source builtIn = src("minefantasyreforged:vanilla", LOW, 1);
		Source otherMod = src("zmod:weights", LOW, 1);
		Source pack = src("aaa:override", HIGH, 2);
		if (!pack.beats(otherMod) || !pack.beats(builtIn))
			problems.add("a higher datapack must win whatever its resource id");
		if (!otherMod.beats(builtIn))
			problems.add("equal priority: zmod:weights sorts after minefantasyreforged:vanilla and must win");
		// full id, not ResourceLocation's path-first order: "b:a" sorts after "a:z"
		if (!src("b:a", LOW, 1).beats(src("a:z", LOW, 1)))
			problems.add("equal priority must compare the full resource id (namespace first)");
		if (DataPrecedence.best(List.of(builtIn, pack, otherMod), s -> s) != pack)
			problems.add("best() did not pick the higher datapack");
		if (!DataPrecedence.reason(pack, otherMod).startsWith("higher-priority datapack " + HIGH))
			problems.add("reason for a higher pack: " + DataPrecedence.reason(pack, otherMod));
		if (!DataPrecedence.reason(otherMod, builtIn).startsWith("same datapack priority"))
			problems.add("reason for equal priority: " + DataPrecedence.reason(otherMod, builtIn));
		DataPrecedence.Keyed<String, Integer> keyed = new DataPrecedence.Keyed<>("test", k -> k);
		keyed.put("x", 1, builtIn);
		keyed.put("x", 2, builtIn);   // same file: a later entry replaces an earlier one, as a map did
		keyed.put("y", 3, builtIn);
		keyed.put("x", 4, otherMod);
		Map<String, Integer> built = keyed.build(false);
		if (built.get("x") != 4 || built.get("y") != 3 || !List.copyOf(built.keySet()).equals(List.of("x", "y")))
			problems.add("keyed map " + built + ", expected {x=4, y=3} in first-appearance order");
		Gt.check(helper, "sharedRule", problems, "higher pack, then later full resource id; keyed maps");
	}

	/** The real resource manager: ranks from the pack list, files lowest first, built-ins in one pack */
	@GameTest(template = "empty")
	public static void readsPackPriority(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ResourceManager manager = helper.getLevel().getServer().getResourceManager();
		List<SourcedJson> files = DataPrecedence.read(manager, MineFantasyReforged.MOD_ID + "/armour_weights");
		if (files.stream().noneMatch(f -> f.source().id().toString().equals("minefantasyreforged:vanilla")))
			problems.add("built-in armour_weights/vanilla.json not read: " + files.stream().map(SourcedJson::source).toList());
		for (int i = 1; i < files.size(); i++)
			if (Source.ORDER.compare(files.get(i - 1).source(), files.get(i).source()) > 0)
				problems.add("files not in ascending precedence at " + files.get(i).source());
		for (SourcedJson f : files)
			if (f.source().rank() < 0)
				problems.add(f.source() + ": pack not found in the resource manager's pack list");
		long packs = files.stream().filter(f -> f.source().id().getNamespace().equals("minefantasyreforged")
				|| f.source().id().getNamespace().equals("mfr_gametest")).map(f -> f.source().pack()).distinct().count();
		if (packs != 1)
			problems.add("built-in and test data should share one pack, found " + packs);
		Gt.check(helper, "readsPackPriority", problems, files.size() + " files, pack " + (files.isEmpty() ? "-" : files.get(0).source().pack()));
	}

	/** Every map: a higher-pack override wins, and between equal packs the later resource id wins */
	@GameTest(template = "empty")
	public static void allMapsFollowPolicy(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		Source builtIn = src("minefantasyreforged:base", LOW, 1), later = src("zmod:extra", LOW, 1), pack = src("aaa:override", HIGH, 2);

		// armour_weights
		String horse = "{\"entries\": [{\"item\": \"minecraft:golden_horse_armor\", \"weight\": %s, \"class\": \"%s\"}]}";
		var w = ArmourWeights.parse(sorted(file(pack, horse.formatted(3, "light")), file(builtIn, horse.formatted(1, "medium")),
				file(later, horse.formatted(2, "heavy"))), false).get(Items.GOLDEN_HORSE_ARMOR);
		if (w == null || w.weight() != 3F || w.weightClass() != ArmourDesign.WeightClass.LIGHT)
			problems.add("armour_weights higher pack: " + w);
		w = ArmourWeights.parse(sorted(file(builtIn, horse.formatted(1, "medium")), file(later, horse.formatted(2, "heavy"))), false).get(Items.GOLDEN_HORSE_ARMOR);
		if (w == null || w.weight() != 2F)
			problems.add("armour_weights equal priority: " + w);

		// food_stats
		String food = "{\"entries\": [{\"item\": \"minecraft:beetroot\", \"tier\": %d}]}";
		FoodStats f = FoodEvents.parse(sorted(file(builtIn, food.formatted(1)), file(pack, food.formatted(3)), file(later, food.formatted(2))), false)
				.get(Items.BEETROOT);
		if (f == null || !f.equals(FoodStats.of(3, 0F, 0F, 0F, 1F)))
			problems.add("food_stats higher pack: " + f);
		f = FoodEvents.parse(sorted(file(builtIn, food.formatted(1)), file(later, food.formatted(2))), false).get(Items.BEETROOT);
		if (f == null || !f.equals(FoodStats.of(2, 0F, 0F, 0F, 1F)))
			problems.add("food_stats equal priority: " + f);

		// forge_fuels, blast_fuels, carbon, heatables: first match in the parsed (descending) list
		Map<String, String> values = Map.of("forge_fuels", "\"duration\": %d, \"temperature\": 100", "blast_fuels", "\"burn_time\": %d",
				"carbon", "\"uses\": %d", "heatables", "\"workable\": %d, \"unstable\": 5000");
		values.forEach((kind, value) -> {
			String json = "{\"ingredient\": {\"item\": \"minecraft:flint\"}, " + value + "}";
			int got = firstNumber(kind, SmithingData.parse(kind, sorted(file(builtIn, json.formatted(1)), file(pack, json.formatted(3)),
					file(later, json.formatted(2)))).entries());
			if (got != 3)
				problems.add(kind + " higher pack: " + got);
			got = firstNumber(kind, SmithingData.parse(kind, sorted(file(builtIn, json.formatted(1)), file(later, json.formatted(2)))).entries());
			if (got != 2)
				problems.add(kind + " equal priority: " + got);
			// a tag entry in the higher pack beats an item entry below it (no exact/tag rule for these maps)
			String tag = "{\"ingredient\": {\"tag\": \"minecraft:coals\"}, " + value + "}";
			got = firstNumber(kind, SmithingData.parse(kind, sorted(file(builtIn, ("{\"ingredient\": {\"item\": \"minecraft:coal\"}, " + value + "}").formatted(1)),
					file(pack, tag.formatted(4)))).entries(), Items.COAL);
			if (got != 4)
				problems.add(kind + " higher pack's tag entry: " + got);
		});

		// random_drops: additive, in precedence order
		String drop = "{\"tool\": \"trow\", \"block\": \"minecraft:sponge\", \"drop\": {\"item\": \"%s\"}, \"chance\": 1.0}";
		List<RandomDrops.Entry> drops = RandomDrops.parse(sorted(file(pack, drop.formatted("minecraft:carrot")), file(builtIn, drop.formatted("minecraft:apple")),
				file(later, drop.formatted("minecraft:potato"))));
		List<Item> order = drops.stream().map(e -> e.drop().getItem()).toList();
		if (!order.equals(List.of(Items.APPLE, Items.POTATO, Items.CARROT)))
			problems.add("random_drops must keep every entry, lowest precedence first: " + order);

		// materials (datapack layer)
		String metal = "{\"metal_material\": [{\"name\": \"gt_policy\", \"properties\": {\"hardness\": %d, \"melting_point\": 900}, "
				+ "\"color\": {\"red\": 1, \"green\": 2, \"blue\": 3}}]}";
		CustomMaterial m = CustomMaterialRegistry.datapackMaterials(sorted(file(builtIn, metal.formatted(1)), file(pack, metal.formatted(3)),
				file(later, metal.formatted(2))), ICondition.IContext.EMPTY, false).get("gt_policy");
		if (m == null || m.getHardness() != 3F)
			problems.add("materials higher pack: " + (m == null ? null : m.getHardness()));

		// crafter_tools: exact beats tag first, then the policy
		String exact = "{\"items\": [\"minecraft:coal\"], \"tool\": \"%s\", \"tier\": 1, \"efficiency\": 1.0}";
		String tagged = "{\"items\": [\"#minecraft:coals\"], \"tool\": \"%s\", \"tier\": 1, \"efficiency\": 1.0}";
		List<ExternalTools.Definition> defs = new ArrayList<>();
		for (SourcedJson s : sorted(file(builtIn, exact.formatted("knife")), file(later, exact.formatted("saw")), file(pack, tagged.formatted("hammer"))))
			defs.add(ExternalTools.parse(s.source(), s.json().getAsJsonObject(), true));
		var t = ExternalTools.resolveTool(defs, Items.COAL);
		if (t == null || t.tool() != Tool.SAW)
			problems.add("crafter_tools: exact ids beat the higher pack's tag, then the later id: " + t);
		t = ExternalTools.resolveTool(defs, Items.CHARCOAL);
		if (t == null || t.tool() != Tool.HAMMER)
			problems.add("crafter_tools: tag-only item takes the tag entry: " + t);
		defs.add(ExternalTools.parse(src("aaa:exact_override", HIGH, 2), JsonParser.parseString(exact.formatted("spoon")).getAsJsonObject(), true));
		t = ExternalTools.resolveTool(defs, Items.COAL);
		if (t == null || t.tool() != Tool.SPOON)
			problems.add("crafter_tools: a higher pack's exact id beats lower exact ids: " + t);
		Gt.check(helper, "allMapsFollowPolicy", problems, "armour_weights, food_stats, 4 smithing maps, random_drops, materials, crafter_tools");
	}

	/** Through the real loading path: equal-priority test fixtures resolve by resource id; built-ins untouched */
	@GameTest(template = "empty")
	public static void loadedFixturesResolve(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ArmourWeights.Entry w = ArmourWeights.get(new ItemStack(Items.IRON_HORSE_ARMOR));
		if (w == null || w.weight() != 6F || w.weightClass() != ArmourDesign.WeightClass.HEAVY)
			problems.add("iron horse armour: " + w + ", z_gt_conflict (6, heavy) sorts last and must win");
		SmithingData.ForgeFuel kelp = SmithingData.getFuel(new ItemStack(Items.DRIED_KELP));
		if (kelp == null || kelp.duration() != 30F || kelp.temperature() != 40)
			problems.add("dried kelp fuel: " + kelp + ", z_gt_kelp (30/40) must win");
		long sponge = RandomDrops.getEntries().stream().filter(e -> e.block() == net.minecraft.world.level.block.Blocks.SPONGE).count();
		if (sponge != 2)
			problems.add("sponge random drops: " + sponge + ", both fixture files must apply (additive)");
		Gt.check(helper, "loadedFixturesResolve", problems, "armour weight, forge fuel, random drops");
	}

	/**
	 * Without external datapacks every built-in definition is in effect exactly as its file says (no shipped file
	 * competes with another, and the test fixtures touch none of them).
	 */
	@GameTest(template = "empty")
	public static void builtInDefinitionsUnchanged(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ResourceManager manager = helper.getLevel().getServer().getResourceManager();
		int checked = 0;
		for (SourcedJson file : builtIn(manager, "armour_weights"))
			for (JsonElement e : GsonHelper.getAsJsonArray(file.json().getAsJsonObject(), "entries"))
			{
				JsonObject entry = e.getAsJsonObject();
				Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GsonHelper.getAsString(entry, "item")));
				ArmourWeights.Entry w = ArmourWeights.get(new ItemStack(item));
				checked++;
				if (w == null || w.weight() != GsonHelper.getAsFloat(entry, "weight")
						|| w.weightClass() != ArmourDesign.WeightClass.byName(GsonHelper.getAsString(entry, "class", "medium")))
					problems.add("armour weight of " + item + " is " + w + ", built-in file says " + entry);
			}
		for (String kind : List.of("forge_fuels", "blast_fuels", "carbon", "heatables"))
			for (SourcedJson file : builtIn(manager, kind))
			{
				JsonObject json = file.json().getAsJsonObject();
				for (ItemStack stack : Ingredient.fromJson(json.get("ingredient")).getItems())
				{
					checked++;
					String actual = describeLookup(kind, stack);
					String expected = describeFile(kind, json);
					if (!expected.equals(actual))
						problems.add(kind + " " + file.source().id() + " for " + stack.getItem() + ": in effect " + actual + ", file says " + expected);
				}
			}
		for (SourcedJson file : builtIn(manager, "random_drops"))
		{
			JsonObject json = file.json().getAsJsonObject();
			Item drop = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GsonHelper.getAsString(GsonHelper.getAsJsonObject(json, "drop"), "item")));
			float chance = GsonHelper.getAsFloat(json, "chance");
			checked++;
			if (RandomDrops.getEntries().stream().noneMatch(e -> e.drop().is(drop) && e.chance() == chance))
				problems.add("random drop " + file.source().id() + " missing");
		}
		if (!builtIn(manager, "food_stats").isEmpty())
			problems.add("built-in food_stats files exist; 1.12.2 shipped none");
		if (checked < 50)
			problems.add("only " + checked + " built-in definitions checked");
		Gt.check(helper, "builtInDefinitionsUnchanged", problems, checked + " built-in definitions in effect as shipped");
	}

	private static List<SourcedJson> builtIn(ResourceManager manager, String kind)
	{
		return DataPrecedence.read(manager, MineFantasyReforged.MOD_ID + "/" + kind).stream()
				.filter(f -> f.source().id().getNamespace().equals(MineFantasyReforged.MOD_ID)).toList();
	}

	private static String describeLookup(String kind, ItemStack stack)
	{
		return switch (kind)
		{
			case "forge_fuels" -> {
				SmithingData.ForgeFuel f = SmithingData.getFuel(stack);
				yield f == null ? "none" : f.duration() + "/" + f.temperature() + "/" + f.lights() + "/" + f.refined();
			}
			case "blast_fuels" -> String.valueOf(SmithingData.getBlastBurnTime(stack));
			case "carbon" -> String.valueOf(SmithingData.getCarbonUses(stack));
			default -> {
				SmithingData.HeatableEntry h = SmithingData.getHeatable(stack);
				yield h == null ? "none" : h.fromMaterial() + "/" + h.workable() + "/" + h.unstable();
			}
		};
	}

	private static String describeFile(String kind, JsonObject json)
	{
		return switch (kind)
		{
			case "forge_fuels" -> GsonHelper.getAsFloat(json, "duration") + "/" + GsonHelper.getAsInt(json, "temperature") + "/"
					+ GsonHelper.getAsBoolean(json, "lights", false) + "/" + GsonHelper.getAsBoolean(json, "refined", false);
			case "blast_fuels" -> String.valueOf(GsonHelper.getAsInt(json, "burn_time"));
			case "carbon" -> String.valueOf(GsonHelper.getAsInt(json, "uses", 1));
			default -> GsonHelper.getAsBoolean(json, "from_material", false) + "/" + GsonHelper.getAsInt(json, "workable", 0) + "/"
					+ GsonHelper.getAsInt(json, "unstable", 0);
		};
	}

	private static int firstNumber(String kind, List<?> entries)
	{
		return firstNumber(kind, entries, Items.FLINT);
	}

	/** The value of the first entry that matches {@code item}, as the lookups do */
	private static int firstNumber(String kind, List<?> entries, Item item)
	{
		ItemStack stack = new ItemStack(item);
		for (Object entry : entries)
		{
			if (entry instanceof SmithingData.ForgeFuel f && f.ingredient().test(stack))
				return (int) f.duration();
			if (entry instanceof SmithingData.BlastFuel f && f.ingredient().test(stack))
				return f.burnTime();
			if (entry instanceof SmithingData.Carbon c && c.ingredient().test(stack))
				return c.uses();
			if (entry instanceof SmithingData.HeatableEntry h && h.ingredient().test(stack))
				return h.workable();
		}
		return -1;
	}
}
