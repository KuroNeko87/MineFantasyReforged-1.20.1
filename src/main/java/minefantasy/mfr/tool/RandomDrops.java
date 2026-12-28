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
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.recipe.GridRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Random finds while mining with a handpick or digging with a trow (1.12.2 RandomOre/RandomDigs), from
 * {@code data/<ns>/minefantasyreforged/random_drops/*.json}:
 * <pre>
 * {"tool": "handpick", "block": "#forge:stone", "drop": {"item": "minefantasyreforged:flux"}, "chance": 2.0,
 *  "harvest_level": -1, "min_y": -64, "max_y": 64, "silk_disable": false, "research": ""}
 * </pre>
 * "chance" is in percent, raised by fortune (x 1 + fortune / 2). "harvest_level" is what the tool must reach.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class RandomDrops {

	public enum Tool { HANDPICK, TROW }

	public record Entry(Tool tool, @Nullable TagKey<Block> tag, @Nullable Block block, ItemStack drop, float chance, int harvestLevel,
			int minY, int maxY, boolean silkDisable, String research) {

		public boolean matches(BlockState state)
		{
			return tag != null ? state.is(tag) : state.is(block);
		}
	}

	private static final Gson GSON = new GsonBuilder().create();
	private static List<Entry> entries = List.of();

	private RandomDrops() {}

	@SubscribeEvent
	public static void addReloadListener(AddReloadListenerEvent event)
	{
		event.addListener(new Loader(event.getConditionContext()));
	}

	public static List<ItemStack> roll(Tool tool, Player player, BlockState state, int harvestLevel, int fortune, boolean silk, int y,
			RandomSource random)
	{
		List<ItemStack> found = new ArrayList<>();
		float multiplier = fortune / 2F + 1F;
		for (Entry entry : entries)
		{
			if (entry.tool() != tool || !entry.matches(state) || entry.silkDisable() && silk || entry.harvestLevel() > harvestLevel)
				continue;
			if (y < entry.minY() || y > entry.maxY())
				continue;
			if (!entry.research().isEmpty() && !GridRecipe.knowsResearch(player, entry.research()))
				continue;
			if (random.nextFloat() < entry.chance() / 100F * multiplier)
				found.add(entry.drop().copy());
		}
		return found;
	}

	/**
	 * Random drops add up: every matching entry rolls, so files don't compete (R5-01). They are read in precedence
	 * order so the rolls happen in a fixed order; a datapack replaces a built-in drop by reusing its resource id (a
	 * chance of 0 turns it off).
	 */
	private static final class Loader extends minefantasy.mfr.data.DataPrecedence.Listener {

		Loader(net.minecraftforge.common.crafting.conditions.ICondition.IContext context)
		{
			super(MineFantasyReforged.MOD_ID + "/random_drops", context);
		}

		@Override
		protected void apply(List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files)
		{
			entries = parse(files);
		}
	}

	/** The loaded entries, in roll order (for the GameTests) */
	public static List<Entry> getEntries()
	{
		return entries;
	}

	/** All entries of the files, in the files' precedence order (also used by the GameTests) */
	public static List<Entry> parse(List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files)
	{
		List<Entry> loaded = new ArrayList<>();
		for (minefantasy.mfr.data.DataPrecedence.SourcedJson file : files)
		{
			try
			{
				JsonObject json = GsonHelper.convertToJsonObject(file.json(), "random drop");
				Tool tool = Tool.valueOf(GsonHelper.getAsString(json, "tool").toUpperCase(java.util.Locale.ROOT));
				String block = GsonHelper.getAsString(json, "block");
				TagKey<Block> tag = null;
				Block single = null;
				if (block.startsWith("#"))
					tag = TagKey.create(Registries.BLOCK, new ResourceLocation(block.substring(1)));
				else
					single = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(block));
				loaded.add(new Entry(tool, tag, single, CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "drop"), true),
						GsonHelper.getAsFloat(json, "chance"), GsonHelper.getAsInt(json, "harvest_level", -1),
						GsonHelper.getAsInt(json, "min_y", Integer.MIN_VALUE), GsonHelper.getAsInt(json, "max_y", Integer.MAX_VALUE),
						GsonHelper.getAsBoolean(json, "silk_disable", false), GsonHelper.getAsString(json, "research", "")));
			}
			catch (RuntimeException e)
			{
				MineFantasyReforged.LOG.error("Skipping random drop {}: {}", file.source(), e.getMessage());
			}
		}
		return List.copyOf(loaded);
	}
}
