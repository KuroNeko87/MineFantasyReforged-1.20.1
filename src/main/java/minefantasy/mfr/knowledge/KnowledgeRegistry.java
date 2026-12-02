/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;

import javax.annotation.Nullable;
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
 * Research entries (1.12.2 InformationList + MineFantasyKnowledgeList + KnowledgePageRegistry), read from
 * {@code assets/minefantasyreforged/knowledge/<modid>/*.json} in every mod jar, the same way as custom materials.
 * Loaded once at startup on both sides; an entry with an existing name replaces it (the last mod file wins), so addons
 * can extend or override the tree.
 */
public final class KnowledgeRegistry {

	private static final Gson GSON = new Gson();
	private static final Map<String, KnowledgeEntry> ENTRIES = new LinkedHashMap<>();
	private static final Map<KnowledgeCategory, List<KnowledgeEntry>> BY_CATEGORY = new EnumMap<>(KnowledgeCategory.class);
	private static boolean loaded;

	private KnowledgeRegistry() {}

	public static void load()
	{
		if (loaded)
			return;
		loaded = true;
		for (IModFileInfo modFile : ModList.get().getModFiles())
			loadFrom(modFile.getFile().findResource("assets", MineFantasyReforged.MOD_ID, "knowledge"));
		ENTRIES.values().forEach(entry -> entry.resolveParent(ENTRIES));
		for (KnowledgeCategory category : KnowledgeCategory.values())
			BY_CATEGORY.put(category, new ArrayList<>());
		ENTRIES.values().forEach(entry -> BY_CATEGORY.get(entry.getCategory()).add(entry));
		MineFantasyReforged.LOG.info("Loaded {} research entries", ENTRIES.size());
	}

	private static void loadFrom(Path root)
	{
		if (root == null || !Files.isDirectory(root))
			return;
		try (Stream<Path> modDirs = Files.list(root))
		{
			for (Path modDir : modDirs.sorted().toList())
			{
				String modId = modDir.getFileName().toString().replace("/", "");
				if (!Files.isDirectory(modDir) || !ModList.get().isLoaded(modId))
					continue;
				try (Stream<Path> files = Files.list(modDir))
				{
					for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList())
						loadFile(file);
				}
			}
		}
		catch (IOException e)
		{
			MineFantasyReforged.LOG.error("Could not list research entries in {}", root, e);
		}
	}

	private static void loadFile(Path file)
	{
		try (Reader reader = Files.newBufferedReader(file))
		{
			JsonObject json = GSON.fromJson(reader, JsonObject.class);
			for (JsonElement element : GsonHelper.getAsJsonArray(json, "entries"))
			{
				KnowledgeEntry entry = parse(element.getAsJsonObject());
				ENTRIES.put(entry.getName(), entry);
			}
		}
		catch (Exception e)
		{
			MineFantasyReforged.LOG.error("Could not load research entries from {}", file, e);
		}
	}

	private static KnowledgeEntry parse(JsonObject json)
	{
		Map<Skill, Integer> skills = new EnumMap<>(Skill.class);
		if (json.has("skills"))
			for (Map.Entry<String, JsonElement> skill : GsonHelper.getAsJsonObject(json, "skills").entrySet())
			{
				Skill value = Skill.byName(skill.getKey());
				if (value != null)
					skills.put(value, skill.getValue().getAsInt());
			}
		List<JsonObject> pages = new ArrayList<>();
		if (json.has("pages"))
			for (JsonElement page : GsonHelper.getAsJsonArray(json, "pages"))
				pages.add(page.getAsJsonObject());
		return new KnowledgeEntry(
				GsonHelper.getAsString(json, "name"),
				KnowledgeCategory.byId(GsonHelper.getAsString(json, "category", "basics")),
				GsonHelper.getAsInt(json, "x"),
				GsonHelper.getAsInt(json, "y"),
				GsonHelper.getAsInt(json, "artefacts", 0),
				GsonHelper.getAsJsonObject(json, "icon"),
				json.has("parent") ? GsonHelper.getAsString(json, "parent") : null,
				GsonHelper.getAsBoolean(json, "unlocked", false),
				GsonHelper.getAsBoolean(json, "special", false),
				GsonHelper.getAsBoolean(json, "perk", false),
				skills,
				json.has("metal_tier") ? GsonHelper.getAsString(json, "metal_tier") : null,
				pages);
	}

	@Nullable
	public static KnowledgeEntry get(String name)
	{
		return name == null ? null : ENTRIES.get(name);
	}

	public static Collection<KnowledgeEntry> getAll()
	{
		return Collections.unmodifiableCollection(ENTRIES.values());
	}

	public static List<KnowledgeEntry> getCategory(KnowledgeCategory category)
	{
		return Collections.unmodifiableList(BY_CATEGORY.getOrDefault(category, List.of()));
	}
}
