/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.material;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModFileInfo;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads custom materials (1.12.2 CustomMaterialRegistry).
 * <p>
 * Sources, in order (the first definition of a name wins, as in 1.12.2):
 * <ol>
 *     <li>{@code config/minefantasyreforged/custom/materials/<modid>/<type>.json}</li>
 *     <li>{@code assets/minefantasyreforged/materials/<modid>/<type>.json} inside every mod jar</li>
 * </ol>
 * A {@code <modid>} folder is only read when that mod is loaded, so materials for other mods can ship here safely.
 * Materials are loaded once during mod construction: they are not datapack driven, because items, tooltips and colours
 * need them on both sides from the start. Client and server must have the same files.
 */
public final class CustomMaterialRegistry {

	public static final CustomMaterial NONE = new CustomMaterial("none", CustomMaterialType.NONE, null, 0xEDEDED,
			0F, 0F, 0F, 0F, 0F, 0F, 0, MFRRarity.COMMON, 0, 0, -1, 0F, -1, new float[] {1F, 1F, 1F}, false);

	private static final Gson GSON = new GsonBuilder().create();
	private static final String ASSET_DIR = "materials";
	private static final Path CONFIG_DIR = FMLPaths.CONFIGDIR.get().resolve(MineFantasyReforged.MOD_ID).resolve("custom").resolve("materials");

	private static final Map<String, CustomMaterial> MATERIALS = new LinkedHashMap<>();
	private static final Map<CustomMaterialType, List<CustomMaterial>> BY_TYPE = new EnumMap<>(CustomMaterialType.class);

	private static boolean loaded;

	private CustomMaterialRegistry() {}

	public static void load()
	{
		if (loaded)
			return;
		loaded = true;
		for (CustomMaterialType type : CustomMaterialType.values())
			BY_TYPE.put(type, new ArrayList<>());

		createConfigDir();
		loadFrom(CONFIG_DIR, "config");
		for (IModFileInfo modFile : ModList.get().getModFiles())
		{
			Path root = modFile.getFile().findResource("assets", MineFantasyReforged.MOD_ID, ASSET_DIR);
			loadFrom(root, modFile.getFile().getFileName());
		}
		MineFantasyReforged.LOG.info("Loaded {} custom materials ({} metals, {} woods, {} leathers)", MATERIALS.size(),
				getList(CustomMaterialType.METAL_MATERIAL).size(), getList(CustomMaterialType.WOOD_MATERIAL).size(),
				getList(CustomMaterialType.LEATHER_MATERIAL).size());

		// Tag based ingredients cache their items: refresh them whenever tags change
		MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> MATERIALS.values().forEach(CustomMaterial::invalidateIngredient));
	}

	private static void createConfigDir()
	{
		try
		{
			Files.createDirectories(CONFIG_DIR);
		}
		catch (IOException e)
		{
			MineFantasyReforged.LOG.warn("Could not create {}", CONFIG_DIR, e);
		}
	}

	private static void loadFrom(Path root, String source)
	{
		if (root == null || !Files.isDirectory(root))
			return;
		try (Stream<Path> modDirs = Files.list(root))
		{
			for (Path modDir : modDirs.sorted().toList())
			{
				if (!Files.isDirectory(modDir))
					continue;
				String modId = stripSlash(modDir.getFileName().toString());
				if (!ModList.get().isLoaded(modId))
				{
					MineFantasyReforged.LOG.debug("Skipping {} materials from {}: mod not loaded", modId, source);
					continue;
				}
				for (CustomMaterialType type : CustomMaterialType.values())
				{
					if (type == CustomMaterialType.NONE)
						continue;
					Path file = modDir.resolve(type.getFileName() + ".json");
					if (Files.exists(file))
						loadFile(file, type);
				}
			}
		}
		catch (IOException e)
		{
			MineFantasyReforged.LOG.error("Could not list custom materials in {}", root, e);
		}
	}

	private static String stripSlash(String name)
	{
		return name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
	}

	private static void loadFile(Path file, CustomMaterialType type)
	{
		try (Reader reader = Files.newBufferedReader(file))
		{
			JsonObject json = GSON.fromJson(reader, JsonObject.class);
			JsonArray array = GsonHelper.getAsJsonArray(json, type.getName());
			for (JsonElement element : array)
			{
				JsonObject entry = element.getAsJsonObject();
				if (!CraftingHelper.processConditions(entry, "conditions", ICondition.IContext.EMPTY))
					continue;
				add(parse(entry, type));
			}
		}
		catch (Exception e)
		{
			MineFantasyReforged.LOG.error("Could not load custom materials from {}", file, e);
		}
	}

	private static CustomMaterial parse(JsonObject json, CustomMaterialType type)
	{
		String name = GsonHelper.getAsString(json, "name");
		JsonElement ingredient = json.get("materialIngredient");
		JsonObject props = GsonHelper.getAsJsonObject(json, "properties");
		JsonObject color = GsonHelper.getAsJsonObject(json, "color");
		int colour = (GsonHelper.getAsInt(color, "red") << 16) | (GsonHelper.getAsInt(color, "green") << 8) | GsonHelper.getAsInt(color, "blue");

		float hardness = GsonHelper.getAsFloat(props, "hardness", 0F);
		float durability = GsonHelper.getAsFloat(props, "durability", 0F);
		float flexibility = GsonHelper.getAsFloat(props, "flexibility", 1F);
		float sharpness = GsonHelper.getAsFloat(props, "sharpness", 0F);
		float resistance = GsonHelper.getAsFloat(props, "resistance", 0F);
		float density = GsonHelper.getAsFloat(props, "density", 0F);
		int tier = GsonHelper.getAsInt(props, "tier", 0);
		MFRRarity rarity = MFRRarity.byName(GsonHelper.getAsString(props, "rarity", "COMMON"));
		int enchantability = GsonHelper.getAsInt(props, "enchantability", 0);
		int craftTier = GsonHelper.getAsInt(props, "craft_tier", tier);
		float craftTime = GsonHelper.getAsFloat(props, "craft_time_modifier", 2F);
		boolean unbreakable = GsonHelper.getAsBoolean(props, "unbreakable", false);

		return switch (type)
		{
			case METAL_MATERIAL -> {
				// MetalMaterial: armour stats default to (1, flexibility, 1/flexibility) unless the JSON sets any of them
				float[] armour = {1F, flexibility, 1F / flexibility};
				if (json.has("armour_stats"))
				{
					JsonObject stats = GsonHelper.getAsJsonObject(json, "armour_stats");
					float[] given = {GsonHelper.getAsFloat(stats, "cutting", 1F), GsonHelper.getAsFloat(stats, "blunt", 1F),
							GsonHelper.getAsFloat(stats, "piercing", 1F)};
					for (float value : given)
						if (value != 1F)
						{
							armour = given;
							break;
						}
				}
				yield new CustomMaterial(name, type, ingredient, colour, hardness, durability, flexibility, sharpness,
						resistance, density, tier, rarity, enchantability, craftTier, Math.min(craftTier, 4), craftTime,
						GsonHelper.getAsInt(props, "melting_point"), armour, unbreakable);
			}
			// WoodMaterial: no sharpness/enchantability, 4x craft time
			case WOOD_MATERIAL -> new CustomMaterial(name, type, ingredient, colour, hardness, durability, flexibility,
					0F, resistance, density, tier, rarity, 0, craftTier, -1, craftTime * 4F, -1,
					new float[] {1F, 1F, 1F}, false);
			default -> new CustomMaterial(name, type, ingredient, colour, hardness, durability, flexibility, sharpness,
					resistance, density, tier, rarity, enchantability, craftTier, -1, craftTime, -1,
					new float[] {1F, 1F, 1F}, unbreakable);
		};
	}

	public static void add(CustomMaterial material)
	{
		if (MFRConfig.isMaterialDisabled(material.getName()))
		{
			MineFantasyReforged.LOG.info("Material {} is disabled in the config", material.getName());
			return;
		}
		if (MATERIALS.containsKey(material.getName()))
		{
			MineFantasyReforged.LOG.info("Material {} already registered, skipping second instance", material.getName());
			return;
		}
		MATERIALS.put(material.getName(), material);
		BY_TYPE.get(material.getType()).add(material);
	}

	public static Collection<CustomMaterial> getValues()
	{
		return Collections.unmodifiableCollection(MATERIALS.values());
	}

	/** @return the material, or {@link #NONE} when it doesn't exist */
	public static CustomMaterial getMaterial(String name)
	{
		if (name == null || name.isEmpty())
			return NONE;
		return MATERIALS.getOrDefault(name.toLowerCase(), NONE);
	}

	public static List<CustomMaterial> getList(CustomMaterialType type)
	{
		return Collections.unmodifiableList(BY_TYPE.getOrDefault(type, List.of()));
	}
}
