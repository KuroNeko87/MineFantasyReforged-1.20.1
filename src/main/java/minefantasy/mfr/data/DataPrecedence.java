/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The datapack override policy shared by MineFantasy's data maps (R5-01, D-R5-06):
 * <ol>
 * <li>Minecraft's own rules first: a file in a higher datapack with the same resource id replaces the lower one
 * entirely (that is not a conflict and is not reported).</li>
 * <li>When files with different ids define the same entry, the file from the higher-priority datapack wins.</li>
 * <li>Between files of the same datapack (all mods' built-in data share Forge's single "mod_resources" pack), the file
 * whose full resource id ({@code namespace:path}) sorts later wins.</li>
 * <li>Maps that match by item id or tag (crafter_tools, damage_ratios) apply "exact id beats tag" before 2 and 3.</li>
 * </ol>
 * Datapack priority comes from the resource manager: its packs are listed lowest first, and every resource names the
 * pack it came from. Conflicts are reported once per (re)load, naming the entry, the competing files and their packs,
 * the winner and why it won.
 */
public final class DataPrecedence {

	/** A data file's identity: resource id (without folder and extension), datapack id and the pack's position */
	public record Source(ResourceLocation id, String pack, int rank) {

		/** Ascending precedence: higher pack, then later full resource id */
		public static final Comparator<Source> ORDER = Comparator.comparingInt(Source::rank).thenComparing(s -> s.id().toString());

		public boolean beats(Source other)
		{
			return ORDER.compare(this, other) > 0;
		}

		@Override
		public String toString()
		{
			return id + " [" + pack + "]";
		}

		public void write(FriendlyByteBuf buf)
		{
			buf.writeResourceLocation(id);
			buf.writeUtf(pack);
			buf.writeVarInt(rank);
		}

		public static Source read(FriendlyByteBuf buf)
		{
			return new Source(buf.readResourceLocation(), buf.readUtf(), buf.readVarInt());
		}
	}

	/** One parsed file */
	public record SourcedJson(Source source, JsonElement json) {}

	private DataPrecedence() {}

	/** {@link #read(ResourceManager, String, ICondition.IContext)} without tag-dependent conditions */
	public static List<SourcedJson> read(ResourceManager manager, String directory)
	{
		return read(manager, directory, ICondition.IContext.EMPTY);
	}

	/**
	 * Every JSON file under {@code directory}, lowest precedence first. Minecraft has already applied same-id
	 * replacement: each id comes from the highest pack that has it. Unreadable files are reported and skipped. A file
	 * whose top-level {@code "conditions"} (Forge conditions, as in recipes: {@code forge:mod_loaded}, {@code forge:not},
	 * {@code forge:false}, {@code minefantasyreforged:config}, ...) are not met is left out, at debug level: that is how
	 * a pack disables a built-in file (same id, {@code [{"type": "forge:false"}]}) or ships optional-mod data.
	 */
	public static List<SourcedJson> read(ResourceManager manager, String directory, ICondition.IContext context)
	{
		Map<String, Integer> ranks = new HashMap<>();
		List<PackResources> packs = manager.listPacks().toList();
		for (int i = 0; i < packs.size(); i++)
			ranks.put(packs.get(i).packId(), i);
		FileToIdConverter converter = FileToIdConverter.json(directory);
		List<SourcedJson> files = new ArrayList<>();
		for (Map.Entry<ResourceLocation, Resource> entry : converter.listMatchingResources(manager).entrySet())
		{
			ResourceLocation id = converter.fileToId(entry.getKey());
			String pack = entry.getValue().sourcePackId();
			try (Reader reader = entry.getValue().openAsReader())
			{
				JsonElement json = JsonParser.parseReader(reader);
				if (json.isJsonObject() && json.getAsJsonObject().has("conditions")
						&& !CraftingHelper.processConditions(json.getAsJsonObject(), "conditions", context))
				{
					MineFantasyReforged.LOG.debug("{} {} from {}: conditions not met, left out", directory, id, pack);
					continue;
				}
				files.add(new SourcedJson(new Source(id, pack, ranks.getOrDefault(pack, -1)), json));
			}
			catch (Exception e)
			{
				MineFantasyReforged.LOG.error("Couldn't read {} {} from {}: {}", directory, id, pack, e.getMessage());
			}
		}
		files.sort(Comparator.comparing(SourcedJson::source, Source.ORDER));
		return files;
	}

	/** A reload listener that hands its files over in precedence order, lowest first, with their sources */
	public abstract static class Listener extends SimplePreparableReloadListener<List<SourcedJson>> {

		private final String directory;
		private final ICondition.IContext context;

		/** @param context the reload's condition context (AddReloadListenerEvent#getConditionContext) */
		protected Listener(String directory, ICondition.IContext context)
		{
			this.directory = directory;
			this.context = context;
		}

		@Override
		protected List<SourcedJson> prepare(ResourceManager manager, ProfilerFiller profiler)
		{
			return read(manager, directory, context);
		}

		@Override
		protected void apply(List<SourcedJson> files, ResourceManager manager, ProfilerFiller profiler)
		{
			apply(files);
		}

		protected abstract void apply(List<SourcedJson> files);
	}

	/** Why {@code winner} beats {@code loser} */
	public static String reason(Source winner, Source loser)
	{
		if (winner.rank() != loser.rank())
			return "higher-priority datapack " + winner.pack() + " over " + loser.pack();
		return "same datapack priority (" + winner.pack() + "), later resource id";
	}

	/** One diagnostic line for an entry defined by several files */
	public static void reportConflict(String kind, String entry, Source winner, List<Source> competitors, String reason)
	{
		MineFantasyReforged.LOG.warn("{}: {} is defined by {}; {} wins: {}", kind, entry, competitors, winner, reason);
	}

	/** The source among {@code candidates} with the highest precedence */
	public static <T> T best(List<T> candidates, Function<T, Source> source)
	{
		T best = candidates.get(0);
		for (T candidate : candidates)
			if (source.apply(candidate).beats(source.apply(best)))
				best = candidate;
		return best;
	}

	/** Reports the winner among several candidates for one entry, when they come from more than one file */
	public static <T> void reportIfConflict(String kind, String entry, List<T> candidates, Function<T, Source> source, T winner, String extraReason)
	{
		List<Source> sources = candidates.stream().map(source).distinct().toList();
		if (sources.size() < 2)
			return;
		Source win = source.apply(winner);
		Source runnerUp = null;
		for (Source s : sources)
			if (!s.equals(win) && (runnerUp == null || s.beats(runnerUp)))
				runnerUp = s;
		reportConflict(kind, entry, win, sources, extraReason != null ? extraReason : reason(win, runnerUp));
	}

	/**
	 * Entries keyed by an item or name, filled in precedence order (lowest first): a later file's entry replaces an
	 * earlier one, and within one file a later entry replaces an earlier one (as a map always did). Cross-file
	 * conflicts are reported when the map is built.
	 */
	public static final class Keyed<K, V> {

		private final String kind;
		private final Function<K, String> describe;
		private final Map<K, V> values = new LinkedHashMap<>();
		private final Map<K, List<Source>> sources = new LinkedHashMap<>();

		public Keyed(String kind, Function<K, String> describe)
		{
			this.kind = kind;
			this.describe = describe;
		}

		/** Must be called in precedence order (as {@link #read} returns the files) */
		public void put(K key, V value, Source source)
		{
			values.put(key, value);
			List<Source> list = sources.computeIfAbsent(key, k -> new ArrayList<>());
			if (!list.contains(source))
				list.add(source);
		}

		public Map<K, V> build(boolean report)
		{
			if (report)
				sources.forEach((key, list) -> {
					if (list.size() > 1)
						reportIfConflict(kind, describe.apply(key), list, s -> s, best(list, s -> s), null);
				});
			return java.util.Collections.unmodifiableMap(new LinkedHashMap<>(values));   // keeps the order entries first appeared in
		}
	}
}
