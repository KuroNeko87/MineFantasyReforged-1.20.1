/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.recipe.ConfigCondition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Turns an entry's JSON pages into renderers (1.12.2 KnowledgePageRegistry). Page types register here as their recipe
 * types get ported; pages of other types are left out, as are pages whose config conditions don't hold.
 */
public final class EntryPages {

	private static final Map<String, Function<JsonObject, EntryPage>> FACTORIES = new HashMap<>();

	static
	{
		register("text", json -> new TextPage(GsonHelper.getAsString(json, "text")));
		register("image", json -> new ImagePage(new ResourceLocation(GsonHelper.getAsString(json, "texture")),
				GsonHelper.getAsInt(json, "width", 96), GsonHelper.getAsInt(json, "height", 96),
				GsonHelper.getAsInt(json, "texture_width", 128), GsonHelper.getAsInt(json, "texture_height", 128),
				GsonHelper.getAsString(json, "text", "")));
		register("crafting", json -> CraftingPage.create(recipeIds(json)));
		register("anvil", json -> BenchRecipePage.create(recipeIds(json), true));
		register("carpenter", json -> BenchRecipePage.create(recipeIds(json), false));
		register("smelting", json -> new SmeltingPage(CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "input"), true),
				CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "output"), true)));
	}

	private EntryPages() {}

	/** Adds a page type; a factory may return null when the page can't be shown (missing recipe) */
	public static void register(String type, Function<JsonObject, EntryPage> factory)
	{
		FACTORIES.put(type, factory);
	}

	public static List<ResourceLocation> recipeIds(JsonObject json)
	{
		List<ResourceLocation> ids = new ArrayList<>();
		for (JsonElement element : GsonHelper.getAsJsonArray(json, "recipes"))
			ids.add(new ResourceLocation(element.getAsString()));
		return ids;
	}

	public static List<EntryPage> build(KnowledgeEntry entry)
	{
		List<EntryPage> pages = new ArrayList<>();
		for (JsonObject json : entry.getPages())
		{
			if (!conditionsHold(json))
				continue;
			Function<JsonObject, EntryPage> factory = FACTORIES.get(GsonHelper.getAsString(json, "type", ""));
			if (factory == null)
				continue;
			try
			{
				EntryPage page = factory.apply(json);
				if (page != null)
					pages.add(page);
			}
			catch (Exception e)
			{
				MineFantasyReforged.LOG.debug("Skipping research page of {}: {}", entry.getName(), e.getMessage());
			}
		}
		return pages;
	}

	private static boolean conditionsHold(JsonObject json)
	{
		if (!json.has("conditions"))
			return true;
		for (JsonElement element : GsonHelper.getAsJsonArray(json, "conditions"))
		{
			JsonObject condition = element.getAsJsonObject();
			if (ConfigCondition.isEnabled(GsonHelper.getAsString(condition, "option")) != GsonHelper.getAsBoolean(condition, "value", true))
				return false;
		}
		return true;
	}
}
