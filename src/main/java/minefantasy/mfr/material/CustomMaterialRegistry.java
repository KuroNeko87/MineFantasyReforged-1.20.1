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

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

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
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Loads custom materials (1.12.2 CustomMaterialRegistry).
 * <p>
 * Sources, in order (the first definition of a name wins, as in 1.12.2):
 * <ol>
 *     <li>{@code config/minefantasyreforged/custom/materials/<modid>/<type>.json}</li>
 *     <li>on a server, datapacks: {@code data/<namespace>/minefantasyreforged/materials/*.json}, with the same content
 *     as a type file ({@code {"metal_material": [...], "wood_material": [...]}}, any of the type keys); between
 *     datapack files the shared override policy applies (higher datapack, then later resource id;
 *     {@link minefantasy.mfr.data.DataPrecedence})</li>
 *     <li>{@code assets/minefantasyreforged/materials/<modid>/<type>.json} inside every mod jar (the built-in set)</li>
 * </ol>
 * A {@code <modid>} folder is only read when that mod is loaded, so materials for other mods can ship here safely.
 * Materials named in the config's disabled list are left out.
 * <p>
 * The client's own table (config and jars) is read during mod construction, because items, tooltips and colours need
 * materials from the start. A server rebuilds its table on every (re)load and sends it to clients on login and after
 * {@code /reload} (MFR-025): a client always shows the server's definitions and returns to its own table when it
 * leaves. Items keep only the material's name, so existing items show the current definition; an unknown name falls
 * back to {@link #NONE}. Each table is immutable and replaced in one step, so the integrated server and the client can
 * read it from different threads.
 */
public final class CustomMaterialRegistry {

	public static final CustomMaterial NONE = new CustomMaterial("none", CustomMaterialType.NONE, null, 0xEDEDED,
			0F, 0F, 0F, 0F, 0F, 0F, 0, MFRRarity.COMMON, 0, 0, -1, 0F, -1, new float[] {1F, 1F, 1F}, false);

	private static final Gson GSON = new GsonBuilder().create();
	private static final String ASSET_DIR = "materials";
	private static final Path CONFIG_DIR = FMLPaths.CONFIGDIR.get().resolve(MineFantasyReforged.MOD_ID).resolve("custom").resolve("materials");

	/** One complete material set; never changed once built */
	private record Table(Map<String, CustomMaterial> byName, Map<CustomMaterialType, List<CustomMaterial>> byType) {}

	/** Collects materials in source order: disabled and already defined names are skipped */
	private static final class Builder {

		private final Map<String, CustomMaterial> byName = new LinkedHashMap<>();
		private final Map<CustomMaterialType, List<CustomMaterial>> byType = new EnumMap<>(CustomMaterialType.class);
		private final boolean quiet;

		Builder(boolean quiet)
		{
			this.quiet = quiet;
			for (CustomMaterialType type : CustomMaterialType.values())
				byType.put(type, new ArrayList<>());
		}

		void add(CustomMaterial material)
		{
			if (MFRConfig.isMaterialDisabled(material.getName()))
			{
				if (!quiet)
					MineFantasyReforged.LOG.info("Material {} is disabled in the config", material.getName());
				return;
			}
			if (byName.containsKey(material.getName()))
			{
				if (!quiet)
					MineFantasyReforged.LOG.info("Material {} already registered, skipping second instance", material.getName());
				return;
			}
			byName.put(material.getName(), material);
			byType.get(material.getType()).add(material);
		}

		Table build()
		{
			Map<CustomMaterialType, List<CustomMaterial>> lists = new EnumMap<>(CustomMaterialType.class);
			byType.forEach((type, list) -> lists.put(type, List.copyOf(list)));
			return new Table(Collections.unmodifiableMap(new LinkedHashMap<>(byName)), Collections.unmodifiableMap(lists));
		}
	}

	/** The client's own definitions (config and jars), restored when it leaves a server */
	private static Table local;
	/** The table in use */
	private static volatile Table active = new Builder(true).build();
	/** Bumped whenever the table in use changes */
	private static volatile int version;

	private CustomMaterialRegistry() {}

	public static void load()
	{
		if (local != null)
			return;
		createConfigDir();
		Builder builder = new Builder(false);
		readFiles(builder);
		local = builder.build();
		install(local);
		MineFantasyReforged.LOG.info("Loaded {} custom materials ({} metals, {} woods, {} leathers)", local.byName().size(),
				getList(CustomMaterialType.METAL_MATERIAL).size(), getList(CustomMaterialType.WOOD_MATERIAL).size(),
				getList(CustomMaterialType.LEATHER_MATERIAL).size());

		// Tag based ingredients cache their items: refresh them whenever tags change
		MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> active.byName().values().forEach(CustomMaterial::invalidateIngredient));
		MinecraftForge.EVENT_BUS.addListener(CustomMaterialRegistry::addReloadListener);
		MinecraftForge.EVENT_BUS.addListener(CustomMaterialRegistry::onDatapackSync);
	}

	private static void install(Table table)
	{
		table.byName().values().forEach(CustomMaterial::invalidateIngredient);
		active = table;
		version++;
	}

	/** Back to the client's own definitions (the client leaving a server) */
	public static void restoreLocal()
	{
		if (local != null && active != local)
			install(local);
	}

	public static boolean isLocal()
	{
		return active == local;
	}

	public static int version()
	{
		return version;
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

	/** The client's own sources: the config folder, then every mod jar */
	private static void readFiles(Builder builder)
	{
		loadFrom(builder, CONFIG_DIR, "config");
		readJars(builder);
	}

	private static void readJars(Builder builder)
	{
		for (IModFileInfo modFile : ModList.get().getModFiles())
		{
			Path root = modFile.getFile().findResource("assets", MineFantasyReforged.MOD_ID, ASSET_DIR);
			loadFrom(builder, root, modFile.getFile().getFileName());
		}
	}

	private static void loadFrom(Builder builder, Path root, String source)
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
						loadFile(builder, file, type);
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

	private static void loadFile(Builder builder, Path file, CustomMaterialType type)
	{
		try (Reader reader = Files.newBufferedReader(file))
		{
			JsonObject json = GSON.fromJson(reader, JsonObject.class);
			addAll(builder, GsonHelper.getAsJsonArray(json, type.getName()), type, ICondition.IContext.EMPTY, file.toString());
		}
		catch (Exception e)
		{
			MineFantasyReforged.LOG.error("Could not load custom materials from {}", file, e);
		}
	}

	private static void addAll(Builder builder, JsonArray array, CustomMaterialType type, ICondition.IContext context, String source)
	{
		for (JsonElement element : array)
		{
			try
			{
				JsonObject entry = GsonHelper.convertToJsonObject(element, type.getName() + " entry");
				if (!CraftingHelper.processConditions(entry, "conditions", context))
					continue;
				builder.add(parse(entry, type));
			}
			catch (Exception e)
			{
				MineFantasyReforged.LOG.error("Skipping a material in {}: {}", source, e.getMessage());
			}
		}
	}

	// ------------------------------------------------------------------ server: reload and sync

	private static void addReloadListener(AddReloadListenerEvent event)
	{
		event.addListener(new Loader(event.getConditionContext()));
	}

	private static final class Loader extends minefantasy.mfr.data.DataPrecedence.Listener {

		private final ICondition.IContext context;

		Loader(ICondition.IContext context)
		{
			super(MineFantasyReforged.MOD_ID + "/" + ASSET_DIR, context);
			this.context = context;
		}

		@Override
		protected void apply(List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files)
		{
			Builder builder = new Builder(true);
			loadFrom(builder, CONFIG_DIR, "config");
			for (CustomMaterial material : datapackMaterials(files, context, true).values())
				builder.add(material);
			readJars(builder);
			install(builder.build());
			MineFantasyReforged.LOG.info("Server material table: {} materials ({} datapack files)", active.byName().size(), files.size());
		}
	}

	/**
	 * Datapack materials by name, files in precedence order: a material defined by several files comes from the higher
	 * datapack, or with equal priority the later resource id (R5-01, DataPrecedence); conflicts are reported. The
	 * config folder still comes before and the jars after all datapacks.
	 */
	public static Map<String, CustomMaterial> datapackMaterials(List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files,
			ICondition.IContext context, boolean report)
	{
		minefantasy.mfr.data.DataPrecedence.Keyed<String, CustomMaterial> keyed = new minefantasy.mfr.data.DataPrecedence.Keyed<>("materials", name -> name);
		for (minefantasy.mfr.data.DataPrecedence.SourcedJson file : files)
		{
			if (!file.json().isJsonObject())
			{
				MineFantasyReforged.LOG.error("Skipping material file {}: not a JSON object", file.source());
				continue;
			}
			JsonObject json = file.json().getAsJsonObject();
			for (String key : json.keySet())
			{
				if (key.equals("mod"))
					continue;   // informational in the jar files too
				CustomMaterialType type = typeByName(key);
				if (type == null || type == CustomMaterialType.NONE || !json.get(key).isJsonArray())
				{
					MineFantasyReforged.LOG.error("Material file {}: \"{}\" is not a material type list", file.source(), key);
					continue;
				}
				for (JsonElement element : json.getAsJsonArray(key))
				{
					try
					{
						JsonObject entry = GsonHelper.convertToJsonObject(element, type.getName() + " entry");
						if (!CraftingHelper.processConditions(entry, "conditions", context))
							continue;
						CustomMaterial material = parse(entry, type);
						keyed.put(material.getName(), material, file.source());
					}
					catch (Exception e)
					{
						MineFantasyReforged.LOG.error("Skipping a material in {}: {}", file.source(), e.getMessage());
					}
				}
			}
		}
		return keyed.build(report);
	}

	private static CustomMaterialType typeByName(String name)
	{
		for (CustomMaterialType type : CustomMaterialType.values())
			if (type.getName().equals(name))
				return type;
		return null;
	}

	private static void onDatapackSync(OnDatapackSyncEvent event)
	{
		SyncPacket packet = new SyncPacket(List.copyOf(active.byName().values()));
		if (event.getPlayer() != null)
			minefantasy.mfr.network.MFRNetwork.sendTo(event.getPlayer(), packet);
		else
			for (ServerPlayer player : event.getPlayerList().getPlayers())
				minefantasy.mfr.network.MFRNetwork.sendTo(player, packet);
	}

	/** The server's complete material table (registered with consumerMainThread) */
	public record SyncPacket(List<CustomMaterial> materials) {

		public void encode(FriendlyByteBuf buf)
		{
			buf.writeVarInt(materials.size());
			for (CustomMaterial m : materials)
			{
				buf.writeUtf(m.getName());
				buf.writeEnum(m.getType());
				JsonElement ingredient = m.getIngredientJson();
				buf.writeBoolean(ingredient != null && !ingredient.isJsonNull());
				if (ingredient != null && !ingredient.isJsonNull())
					buf.writeUtf(ingredient.toString(), 262144);
				buf.writeInt(m.getColour());
				buf.writeFloat(m.getHardness());
				buf.writeFloat(m.getDurability());
				buf.writeFloat(m.getFlexibility());
				buf.writeFloat(m.getSharpness());
				buf.writeFloat(m.getResistance());
				buf.writeFloat(m.getDensity());
				buf.writeVarInt(m.getTier());
				buf.writeEnum(m.getRarity());
				buf.writeVarInt(m.getEnchantability());
				buf.writeVarInt(m.getCrafterTier());
				buf.writeInt(m.getCrafterAnvilTier());
				buf.writeFloat(m.getCraftTimeModifier());
				buf.writeInt(m.getMeltingPoint());
				for (int i = 0; i < 3; i++)
					buf.writeFloat(m.getArmourProtection(i));
				buf.writeBoolean(m.isUnbreakable());
			}
		}

		public static SyncPacket decode(FriendlyByteBuf buf)
		{
			int size = buf.readVarInt();
			List<CustomMaterial> materials = new ArrayList<>(size);
			for (int i = 0; i < size; i++)
			{
				String name = buf.readUtf();
				CustomMaterialType type = buf.readEnum(CustomMaterialType.class);
				JsonElement ingredient = buf.readBoolean() ? GSON.fromJson(buf.readUtf(262144), JsonElement.class) : null;
				int colour = buf.readInt();
				float hardness = buf.readFloat(), durability = buf.readFloat(), flexibility = buf.readFloat(), sharpness = buf.readFloat(),
						resistance = buf.readFloat(), density = buf.readFloat();
				int tier = buf.readVarInt();
				MFRRarity rarity = buf.readEnum(MFRRarity.class);
				int enchantability = buf.readVarInt(), crafterTier = buf.readVarInt(), crafterAnvilTier = buf.readInt();
				float craftTime = buf.readFloat();
				int meltingPoint = buf.readInt();
				float[] armour = {buf.readFloat(), buf.readFloat(), buf.readFloat()};
				boolean unbreakable = buf.readBoolean();
				materials.add(new CustomMaterial(name, type, ingredient, colour, hardness, durability, flexibility, sharpness, resistance,
						density, tier, rarity, enchantability, crafterTier, crafterAnvilTier, craftTime, meltingPoint, armour, unbreakable));
			}
			return new SyncPacket(materials);
		}

		public void handle(Supplier<NetworkEvent.Context> context)
		{
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> minefantasy.mfr.client.ClientMaterials.received(this));
			context.get().setPacketHandled(true);
		}

		/** Makes the received set the table in use (client side; the config's disabled list was applied by the server) */
		public void install()
		{
			Map<String, CustomMaterial> byName = new LinkedHashMap<>();
			Map<CustomMaterialType, List<CustomMaterial>> byType = new EnumMap<>(CustomMaterialType.class);
			for (CustomMaterialType type : CustomMaterialType.values())
				byType.put(type, new ArrayList<>());
			for (CustomMaterial material : materials)
				if (byName.putIfAbsent(material.getName(), material) == null)
					byType.get(material.getType()).add(material);
			Map<CustomMaterialType, List<CustomMaterial>> lists = new EnumMap<>(CustomMaterialType.class);
			byType.forEach((type, list) -> lists.put(type, List.copyOf(list)));
			CustomMaterialRegistry.install(new Table(Collections.unmodifiableMap(byName), Collections.unmodifiableMap(lists)));
		}
	}

	// ------------------------------------------------------------------ parsing and lookups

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

	public static Collection<CustomMaterial> getValues()
	{
		return active.byName().values();
	}

	/** @return the material, or {@link #NONE} when it doesn't exist */
	public static CustomMaterial getMaterial(String name)
	{
		if (name == null || name.isEmpty())
			return NONE;
		return active.byName().getOrDefault(name.toLowerCase(), NONE);
	}

	public static List<CustomMaterial> getList(CustomMaterialType type)
	{
		return active.byType().getOrDefault(type, List.of());
	}
}
