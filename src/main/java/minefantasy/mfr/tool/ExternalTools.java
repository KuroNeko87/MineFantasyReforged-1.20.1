/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Other mods' items as crafting tools and other weapons' damage types (R3-01; schema D-R4-02, resolution D-R4-09):
 * <pre>
 * data/&lt;ns&gt;/minefantasyreforged/crafter_tools/*.json
 *   {"items": ["mod:item", "#mod:tag", ...], "tool": "knife", "tier": 1, "efficiency": 2.0}
 * data/&lt;ns&gt;/minefantasyreforged/damage_ratios/*.json
 *   {"items": [...], "entities": ["mod:entity", "#mod:tag", ...], "cutting": 1.0, "blunt": 0.0, "piercing": 0.0}
 * </pre>
 * MineFantasy's own tools and weapons keep their own properties; these maps apply to everything else. No files ship.
 *
 * Resolution for one item or entity type: an exact id beats a tag; among entries of equal specificity the file whose id
 * sorts last wins, with one warning naming the competing files. A file in a higher datapack with the same id replaces
 * the lower one (vanilla behaviour). Results are rebuilt on every reload and when tags change. Diagnostics: malformed
 * files are skipped with an error naming the file and field; ids from mods that aren't installed are skipped at debug
 * level; ids that an installed mod doesn't have are warned about. Clients receive the definitions on join and after
 * every reload, and resolve them against their (synced) tags the same way.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class ExternalTools {

	public record ToolEntry(Tool tool, int tier, float efficiency) {}

	/** One parsed file: its id, the ids and tags it lists, and its values (a ToolEntry or a float[3] ratio) */
	public record Definition(ResourceLocation file, List<ResourceLocation> items, List<ResourceLocation> itemTags,
			List<ResourceLocation> entities, List<ResourceLocation> entityTags, @Nullable ToolEntry tool, @Nullable float[] ratio) {}

	private static final Gson GSON = new GsonBuilder().create();
	private static volatile List<Definition> tools = List.of();
	private static volatile List<Definition> ratios = List.of();
	private static final Map<Item, Optional<ToolEntry>> TOOL_CACHE = new ConcurrentHashMap<>();
	private static final Map<Item, Optional<float[]>> ITEM_RATIO_CACHE = new ConcurrentHashMap<>();
	private static final Map<EntityType<?>, Optional<float[]>> ENTITY_RATIO_CACHE = new ConcurrentHashMap<>();
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();
	/** Bumped whenever the definitions change (JEI's tool lists check it) */
	private static volatile int version;

	private ExternalTools() {}

	// ---------------------------------------------------------------------------------------------------------------
	// lookups

	/** The mapped tool properties of an item that isn't a MineFantasy tool, or null */
	@Nullable
	public static ToolEntry tool(ItemStack stack)
	{
		if (stack.isEmpty() || tools.isEmpty())
			return null;
		return TOOL_CACHE.computeIfAbsent(stack.getItem(), item -> Optional.ofNullable(resolveItem(tools, stack, "crafter_tools")).map(Definition::tool))
				.orElse(null);
	}

	/** The mapped damage ratio (cutting, blunt, piercing) of a weapon that isn't a MineFantasy one, or null */
	@Nullable
	public static float[] ratio(ItemStack stack)
	{
		if (stack.isEmpty() || ratios.isEmpty())
			return null;
		return ITEM_RATIO_CACHE.computeIfAbsent(stack.getItem(), item -> Optional.ofNullable(resolveItem(ratios, stack, "damage_ratios")).map(Definition::ratio))
				.map(float[]::clone).orElse(null);
	}

	/** The mapped damage ratio of an attacking entity or projectile, or null */
	@Nullable
	public static float[] ratio(Entity entity)
	{
		if (entity == null || ratios.isEmpty())
			return null;
		return ENTITY_RATIO_CACHE.computeIfAbsent(entity.getType(), type -> Optional.ofNullable(resolveEntity(ratios, entity)).map(Definition::ratio))
				.map(float[]::clone).orElse(null);
	}

	public static int version()
	{
		return version;
	}

	/** Exact id first; then tags; among equals the file id that sorts last, with one warning naming the competitors */
	@Nullable
	private static Definition resolveItem(List<Definition> definitions, ItemStack stack, String kind)
	{
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
		List<Definition> exact = new ArrayList<>();
		List<Definition> tagged = new ArrayList<>();
		for (Definition definition : definitions)
		{
			if (definition.items().contains(id))
				exact.add(definition);
			else
				for (ResourceLocation tag : definition.itemTags())
					if (stack.is(TagKey.create(Registries.ITEM, tag)))
					{
						tagged.add(definition);
						break;
					}
		}
		return pick(exact.isEmpty() ? tagged : exact, kind, String.valueOf(id));
	}

	@Nullable
	private static Definition resolveEntity(List<Definition> definitions, Entity entity)
	{
		ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
		List<Definition> exact = new ArrayList<>();
		List<Definition> tagged = new ArrayList<>();
		for (Definition definition : definitions)
		{
			if (definition.entities().contains(id))
				exact.add(definition);
			else
				for (ResourceLocation tag : definition.entityTags())
					if (entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, tag)))
					{
						tagged.add(definition);
						break;
					}
		}
		return pick(exact.isEmpty() ? tagged : exact, "damage_ratios", String.valueOf(id));
	}

	@Nullable
	private static Definition pick(List<Definition> candidates, String kind, String target)
	{
		if (candidates.isEmpty())
			return null;
		Definition winner = candidates.get(0);
		for (Definition candidate : candidates)
			if (candidate.file().compareTo(winner.file()) > 0)
				winner = candidate;
		if (candidates.size() > 1 && WARNED.add(kind + "|" + target))
		{
			List<String> files = new ArrayList<>();
			for (Definition candidate : candidates)
				files.add(candidate.file().toString());
			MineFantasyReforged.LOG.warn("{}: {} is listed by several files of equal precedence {}; using {} (the id that sorts last)",
					kind, target, files, winner.file());
		}
		return winner;
	}

	private static void install(List<Definition> newTools, List<Definition> newRatios)
	{
		tools = List.copyOf(newTools);
		ratios = List.copyOf(newRatios);
		clearCaches();
	}

	private static void clearCaches()
	{
		TOOL_CACHE.clear();
		ITEM_RATIO_CACHE.clear();
		ENTITY_RATIO_CACHE.clear();
		WARNED.clear();
		version++;
	}

	/** Tags decide what a "#tag" entry covers: recompute after every tag change, on either side */
	@SubscribeEvent
	public static void onTagsUpdated(TagsUpdatedEvent event)
	{
		clearCaches();
	}

	// ---------------------------------------------------------------------------------------------------------------
	// loading

	@SubscribeEvent
	public static void addReloadListeners(AddReloadListenerEvent event)
	{
		event.addListener(new Loader("crafter_tools", true));
		event.addListener(new Loader("damage_ratios", false));
	}

	private static final class Loader extends SimpleJsonResourceReloadListener {

		private final String kind;
		private final boolean isTools;

		Loader(String kind, boolean isTools)
		{
			super(GSON, MineFantasyReforged.MOD_ID + "/" + kind);
			this.kind = kind;
			this.isTools = isTools;
		}

		@Override
		protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler)
		{
			List<Definition> loaded = new ArrayList<>();
			files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(file -> {
				try
				{
					Definition definition = parse(file.getKey(), GsonHelper.convertToJsonObject(file.getValue(), "file"), isTools);
					if (definition != null)
						loaded.add(definition);
				}
				catch (JsonParseException | IllegalArgumentException e)
				{
					MineFantasyReforged.LOG.error("Skipping {} file {}: {}", kind, file.getKey(), e.getMessage());
				}
			});
			if (isTools)
				install(loaded, ratios);
			else
				install(tools, loaded);
			MineFantasyReforged.LOG.info("Loaded {} {} file(s)", loaded.size(), kind);
		}
	}

	/** @return the definition, or null when nothing in it refers to installed content */
	@Nullable
	static Definition parse(ResourceLocation file, JsonObject json, boolean isTools)
	{
		List<ResourceLocation> items = new ArrayList<>();
		List<ResourceLocation> itemTags = new ArrayList<>();
		readIds(file, json, "items", items, itemTags, true, !isTools);
		List<ResourceLocation> entities = new ArrayList<>();
		List<ResourceLocation> entityTags = new ArrayList<>();
		if (!isTools)
			readIds(file, json, "entities", entities, entityTags, false, true);
		if (isTools)
		{
			String toolName = GsonHelper.getAsString(json, "tool");
			Tool tool = Tool.byName(toolName);
			if (tool == null || tool == Tool.HANDS || tool == Tool.OTHER)
				throw new JsonParseException("field \"tool\": unknown tool \"" + toolName + "\"");
			int tier = GsonHelper.getAsInt(json, "tier");
			if (tier < 0)
				throw new JsonParseException("field \"tier\": must be 0 or more, was " + tier);
			float efficiency = GsonHelper.getAsFloat(json, "efficiency");
			if (!(efficiency > 0F) || Float.isInfinite(efficiency))
				throw new JsonParseException("field \"efficiency\": must be above 0, was " + efficiency);
			if (items.isEmpty() && itemTags.isEmpty())
				return null;
			return new Definition(file, items, itemTags, entities, entityTags, new ToolEntry(tool, tier, efficiency), null);
		}
		float[] ratio = new float[3];
		String[] names = {"cutting", "blunt", "piercing"};
		for (int i = 0; i < 3; i++)
		{
			ratio[i] = GsonHelper.getAsFloat(json, names[i], 0F);
			if (!(ratio[i] >= 0F) || Float.isInfinite(ratio[i]))
				throw new JsonParseException("field \"" + names[i] + "\": must be 0 or more, was " + ratio[i]);
		}
		if (ratio[0] + ratio[1] + ratio[2] <= 0F)
			throw new JsonParseException("fields \"cutting\", \"blunt\", \"piercing\": at least one must be above 0");
		if (items.isEmpty() && itemTags.isEmpty() && entities.isEmpty() && entityTags.isEmpty())
			return null;
		return new Definition(file, items, itemTags, entities, entityTags, null, ratio);
	}

	/**
	 * Reads an id list. Ids and tags of mods that aren't installed are skipped quietly (debug); an id an installed mod
	 * doesn't have is warned about; anything that isn't a valid id fails the file.
	 */
	private static void readIds(ResourceLocation file, JsonObject json, String field, List<ResourceLocation> ids, List<ResourceLocation> tags,
			boolean isItem, boolean optional)
	{
		if (!json.has(field))
		{
			if (!optional)
				throw new JsonParseException("missing field \"" + field + "\"");
			return;
		}
		for (JsonElement element : GsonHelper.getAsJsonArray(json, field))
		{
			String text = GsonHelper.convertToString(element, field + " entry");
			boolean tag = text.startsWith("#");
			ResourceLocation id = ResourceLocation.tryParse(tag ? text.substring(1) : text);
			if (id == null)
				throw new JsonParseException("field \"" + field + "\": \"" + text + "\" is not a valid id");
			if (!installed(id.getNamespace()))
			{
				MineFantasyReforged.LOG.debug("{}: skipping {} ({} is not installed)", file, text, id.getNamespace());
				continue;
			}
			if (tag)
				tags.add(id);
			else if (isItem ? ForgeRegistries.ITEMS.containsKey(id) : ForgeRegistries.ENTITY_TYPES.containsKey(id))
				ids.add(id);
			else
				MineFantasyReforged.LOG.warn("{}: field \"{}\": {} {} does not exist", file, field, isItem ? "item" : "entity type", id);
		}
	}

	private static boolean installed(String namespace)
	{
		return namespace.equals("minecraft") || namespace.equals("forge") || ModList.get().isLoaded(namespace);
	}

	// ---------------------------------------------------------------------------------------------------------------
	// sync

	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event)
	{
		SyncPacket packet = new SyncPacket(tools, ratios);
		if (event.getPlayer() != null)
			MFRNetwork.sendTo(event.getPlayer(), packet);
		else
			for (ServerPlayer player : event.getPlayerList().getPlayers())
				MFRNetwork.sendTo(player, packet);
	}

	/** The server's definitions, replacing the client's (registered with consumerMainThread) */
	public record SyncPacket(List<Definition> tools, List<Definition> ratios) {

		public void encode(FriendlyByteBuf buf)
		{
			write(buf, tools);
			write(buf, ratios);
		}

		public static SyncPacket decode(FriendlyByteBuf buf)
		{
			return new SyncPacket(read(buf), read(buf));
		}

		public void handle(Supplier<NetworkEvent.Context> context)
		{
			install(tools, ratios);
			context.get().setPacketHandled(true);
		}

		private static void write(FriendlyByteBuf buf, List<Definition> definitions)
		{
			buf.writeVarInt(definitions.size());
			for (Definition definition : definitions)
			{
				buf.writeResourceLocation(definition.file());
				for (List<ResourceLocation> list : List.of(definition.items(), definition.itemTags(), definition.entities(), definition.entityTags()))
					buf.writeCollection(list, FriendlyByteBuf::writeResourceLocation);
				buf.writeBoolean(definition.tool() != null);
				if (definition.tool() != null)
				{
					buf.writeEnum(definition.tool().tool());
					buf.writeVarInt(definition.tool().tier());
					buf.writeFloat(definition.tool().efficiency());
				}
				else
					for (float value : definition.ratio())
						buf.writeFloat(value);
			}
		}

		private static List<Definition> read(FriendlyByteBuf buf)
		{
			int size = buf.readVarInt();
			List<Definition> definitions = new ArrayList<>();
			for (int i = 0; i < size; i++)
			{
				ResourceLocation file = buf.readResourceLocation();
				List<ResourceLocation> items = buf.readList(FriendlyByteBuf::readResourceLocation);
				List<ResourceLocation> itemTags = buf.readList(FriendlyByteBuf::readResourceLocation);
				List<ResourceLocation> entities = buf.readList(FriendlyByteBuf::readResourceLocation);
				List<ResourceLocation> entityTags = buf.readList(FriendlyByteBuf::readResourceLocation);
				if (buf.readBoolean())
					definitions.add(new Definition(file, items, itemTags, entities, entityTags,
							new ToolEntry(buf.readEnum(Tool.class), buf.readVarInt(), buf.readFloat()), null));
				else
					definitions.add(new Definition(file, items, itemTags, entities, entityTags, null,
							new float[] {buf.readFloat(), buf.readFloat(), buf.readFloat()}));
			}
			return definitions;
		}
	}
}
