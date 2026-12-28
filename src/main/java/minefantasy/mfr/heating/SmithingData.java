/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Datapack smithing data, replacing the 1.12.2 hard coded registries:
 * <ul>
 * <li>{@code data/<ns>/minefantasyreforged/forge_fuels/*.json} (1.12.2 MineFantasyFuels.addForgeFuel):
 * {@code {"ingredient": {...}, "duration": 900, "temperature": 1500, "lights": false}}. Duration is in forge fuel
 * units (a stone forge holds 6000 and burns 4 a second), temperature in Celsius; "lights" fuels set the forge alight.</li>
 * <li>{@code data/<ns>/minefantasyreforged/heatables/*.json} (1.12.2 setHeatableStats):
 * {@code {"ingredient": {...}, "workable": 1000, "unstable": 2000}} or {@code {"ingredient": {...}, "from_material": true}}
 * for items whose NBT material decides (bars, hunks). Anything a metal material is made from is heatable anyway.</li>
 * <li>{@code data/<ns>/minefantasyreforged/carbon/*.json} (1.12.2 MineFantasyFuels.addCarbon): bloomery carbon,
 * {@code {"ingredient": {...}, "uses": 1}}: one item smelts that many ores.</li>
 * <li>{@code data/<ns>/minefantasyreforged/blast_fuels/*.json} (1.12.2 AdvancedFuelHandler): blast furnace heater
 * fuel, {@code {"ingredient": {...}, "burn_time": 1200}} in furnace ticks (the heater burns a quarter of that).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
@SuppressWarnings("unchecked")
public final class SmithingData {

	private static final Gson GSON = new GsonBuilder().create();

	/** @param refined refined fuels (coke, magma cream) also run a cogwork suit */
	public record ForgeFuel(Ingredient ingredient, float duration, int temperature, boolean lights, boolean refined) {}

	public record HeatableEntry(Ingredient ingredient, boolean fromMaterial, int workable, int unstable) {}

	/** Carbon for the bloomery (and later the blast furnace): how many items one carbon item smelts */
	public record Carbon(Ingredient ingredient, int uses) {}

	public record BlastFuel(Ingredient ingredient, int burnTime) {}

	private static List<ForgeFuel> fuels = List.of();
	private static List<HeatableEntry> heatables = List.of();
	private static List<Carbon> carbon = List.of();
	private static List<BlastFuel> blastFuels = List.of();

	private SmithingData() {}

	@SubscribeEvent
	public static void addReloadListeners(AddReloadListenerEvent event)
	{
		event.addListener(new Loader("forge_fuels", event.getConditionContext()));
		event.addListener(new Loader("heatables", event.getConditionContext()));
		event.addListener(new Loader("carbon", event.getConditionContext()));
		event.addListener(new Loader("blast_fuels", event.getConditionContext()));
	}

	/**
	 * Clients get the data too (I2): JEI shows heating and fuels, and hot item tooltips work on servers. Sent on join
	 * and after /reload.
	 */
	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event)
	{
		SyncPacket packet = new SyncPacket(fuels, heatables, carbon, blastFuels);
		if (event.getPlayer() != null)
			minefantasy.mfr.network.MFRNetwork.sendTo(event.getPlayer(), packet);
		else
			for (ServerPlayer player : event.getPlayerList().getPlayers())
				minefantasy.mfr.network.MFRNetwork.sendTo(player, packet);
	}

	public static List<HeatableEntry> getHeatables()
	{
		return heatables;
	}

	public static List<Carbon> getCarbon()
	{
		return carbon;
	}

	public static List<BlastFuel> getBlastFuels()
	{
		return blastFuels;
	}

	/** Server -> client: the smithing data as the server loaded it */
	public record SyncPacket(List<ForgeFuel> fuels, List<HeatableEntry> heatables, List<Carbon> carbon, List<BlastFuel> blastFuels) {

		public void encode(FriendlyByteBuf buf)
		{
			buf.writeCollection(fuels, (b, fuel) -> {
				fuel.ingredient().toNetwork(b);
				b.writeFloat(fuel.duration());
				b.writeVarInt(fuel.temperature());
				b.writeBoolean(fuel.lights());
				b.writeBoolean(fuel.refined());
			});
			buf.writeCollection(heatables, (b, entry) -> {
				entry.ingredient().toNetwork(b);
				b.writeBoolean(entry.fromMaterial());
				b.writeVarInt(entry.workable());
				b.writeVarInt(entry.unstable());
			});
			buf.writeCollection(carbon, (b, entry) -> {
				entry.ingredient().toNetwork(b);
				b.writeVarInt(entry.uses());
			});
			buf.writeCollection(blastFuels, (b, entry) -> {
				entry.ingredient().toNetwork(b);
				b.writeVarInt(entry.burnTime());
			});
		}

		public static SyncPacket decode(FriendlyByteBuf buf)
		{
			List<ForgeFuel> fuels = buf.readList(b -> new ForgeFuel(Ingredient.fromNetwork(b), b.readFloat(), b.readVarInt(), b.readBoolean(),
					b.readBoolean()));
			List<HeatableEntry> heatables = buf.readList(b -> new HeatableEntry(Ingredient.fromNetwork(b), b.readBoolean(), b.readVarInt(),
					b.readVarInt()));
			List<Carbon> carbon = buf.readList(b -> new Carbon(Ingredient.fromNetwork(b), b.readVarInt()));
			List<BlastFuel> blastFuels = buf.readList(b -> new BlastFuel(Ingredient.fromNetwork(b), b.readVarInt()));
			return new SyncPacket(fuels, heatables, carbon, blastFuels);
		}

		/** In single player the server already filled the same lists; this sets them again to equal copies */
		public void handle(Supplier<NetworkEvent.Context> context)
		{
			SmithingData.fuels = List.copyOf(fuels);
			SmithingData.heatables = List.copyOf(heatables);
			SmithingData.carbon = List.copyOf(carbon);
			SmithingData.blastFuels = List.copyOf(blastFuels);
			minefantasy.mfr.compat.common.CompatHooks.smithingDataChanged.run();
			context.get().setPacketHandled(true);
		}
	}

	/** Blast furnace fuel burn time in furnace ticks, 0 when it isn't one */
	public static int getBlastBurnTime(ItemStack stack)
	{
		if (stack.isEmpty())
			return 0;
		for (BlastFuel fuel : blastFuels)
			if (fuel.ingredient().test(stack))
				return fuel.burnTime();
		return 0;
	}

	@Nullable
	public static ForgeFuel getFuel(ItemStack stack)
	{
		if (stack.isEmpty())
			return null;
		for (ForgeFuel fuel : fuels)
			if (fuel.ingredient().test(stack))
				return fuel;
		return null;
	}

	@Nullable
	public static HeatableEntry getHeatable(ItemStack stack)
	{
		for (HeatableEntry entry : heatables)
			if (entry.ingredient().test(stack))
				return entry;
		return null;
	}

	/** Items one piece of this carbon smelts, 0 when it isn't carbon */
	public static int getCarbonUses(ItemStack stack)
	{
		if (stack.isEmpty())
			return 0;
		for (Carbon entry : carbon)
			if (entry.ingredient().test(stack))
				return entry.uses();
		return 0;
	}

	public static List<ForgeFuel> getFuels()
	{
		return fuels;
	}

	/**
	 * Each file is one entry and a lookup takes the first entry that matches, so the entries are kept in descending
	 * precedence: an item matched by several files gets the one from the higher datapack, or with equal priority the
	 * later resource id (R5-01, DataPrecedence). The client receives the lists in that order.
	 */
	private static final class Loader extends minefantasy.mfr.data.DataPrecedence.Listener {

		private final String kind;

		Loader(String kind, net.minecraftforge.common.crafting.conditions.ICondition.IContext context)
		{
			super(MineFantasyReforged.MOD_ID + "/" + kind, context);
			this.kind = kind;
		}

		@Override
		protected void apply(List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files)
		{
			Parsed parsed = parse(kind, files);
			SOURCES.put(kind, parsed.sources());
			switch (kind)
			{
				case "forge_fuels" -> fuels = (List<ForgeFuel>) parsed.entries();
				case "carbon" -> carbon = (List<Carbon>) parsed.entries();
				case "blast_fuels" -> blastFuels = (List<BlastFuel>) parsed.entries();
				default -> heatables = (List<HeatableEntry>) parsed.entries();
			}
		}
	}

	/** Entries in descending precedence with their sources (parallel lists) */
	public record Parsed(List<?> entries, List<minefantasy.mfr.data.DataPrecedence.Source> sources) {}

	/** Server side: where each entry of each kind came from, for the conflict report after tags are loaded */
	private static final Map<String, List<minefantasy.mfr.data.DataPrecedence.Source>> SOURCES = new java.util.concurrent.ConcurrentHashMap<>();

	/** Parses files given in ascending precedence into entries in descending precedence (also used by the GameTests) */
	public static Parsed parse(String kind, List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files)
	{
		List<Object> entries = new ArrayList<>();
		List<minefantasy.mfr.data.DataPrecedence.Source> sources = new ArrayList<>();
		for (int i = files.size() - 1; i >= 0; i--)
		{
			minefantasy.mfr.data.DataPrecedence.SourcedJson file = files.get(i);
			try
			{
				JsonObject json = GsonHelper.convertToJsonObject(file.json(), kind);
				Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
				Object entry = switch (kind)
				{
					case "forge_fuels" -> new ForgeFuel(ingredient, GsonHelper.getAsFloat(json, "duration"),
							GsonHelper.getAsInt(json, "temperature"), GsonHelper.getAsBoolean(json, "lights", false),
							GsonHelper.getAsBoolean(json, "refined", false));
					case "blast_fuels" -> new BlastFuel(ingredient, GsonHelper.getAsInt(json, "burn_time"));
					case "carbon" -> new Carbon(ingredient, GsonHelper.getAsInt(json, "uses", 1));
					default -> new HeatableEntry(ingredient, GsonHelper.getAsBoolean(json, "from_material", false),
							GsonHelper.getAsInt(json, "workable", 0), GsonHelper.getAsInt(json, "unstable", 0));
				};
				entries.add(entry);
				sources.add(file.source());
			}
			catch (RuntimeException e)
			{
				MineFantasyReforged.LOG.error("Skipping {} {}: {}", kind, file.source(), e.getMessage());
			}
		}
		return new Parsed(List.copyOf(entries), List.copyOf(sources));
	}

	private static Ingredient ingredientOf(Object entry)
	{
		if (entry instanceof ForgeFuel fuel)
			return fuel.ingredient();
		if (entry instanceof BlastFuel fuel)
			return fuel.ingredient();
		if (entry instanceof Carbon c)
			return c.ingredient();
		return ((HeatableEntry) entry).ingredient();
	}

	/**
	 * Conflict report once tags are bound after a server (re)load: every item matched by entries from more than one
	 * file, with the winner (the first match) and why. Not on clients, and never during play.
	 */
	@SubscribeEvent
	public static void reportConflicts(net.minecraftforge.event.TagsUpdatedEvent event)
	{
		if (event.getUpdateCause() != net.minecraftforge.event.TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD)
			return;
		Map<String, List<?>> lists = Map.of("forge_fuels", fuels, "heatables", heatables, "carbon", carbon, "blast_fuels", blastFuels);
		lists.forEach((kind, entries) -> {
			List<minefantasy.mfr.data.DataPrecedence.Source> sources = SOURCES.get(kind);
			if (sources == null || sources.size() != entries.size())
				return;
			for (net.minecraft.world.item.Item item : net.minecraftforge.registries.ForgeRegistries.ITEMS)
			{
				ItemStack stack = new ItemStack(item);
				List<Integer> matches = new ArrayList<>();
				for (int i = 0; i < entries.size(); i++)
					if (ingredientOf(entries.get(i)).test(stack))
						matches.add(i);
				if (matches.size() > 1)
					minefantasy.mfr.data.DataPrecedence.reportIfConflict(kind,
							String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item)), matches, sources::get, matches.get(0), null);
			}
		});
	}
}
