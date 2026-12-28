/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import minefantasy.mfr.blockentity.BloomeryBlockEntity;
import minefantasy.mfr.init.MFRBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Bloomery and the sky (R7 release-candidate item; the GameTest world gives its test positions no sky light,
 * D-R4-21). On server A, in the ordinary overworld high above spawn, three bloomeries with raw iron, one coal and the
 * Iron Smithing research known:
 * <ul>
 * <li>open: it lights and, after 15 seconds, holds a bloom;</li>
 * <li>covered (a stone block above): it refuses to light;</li>
 * <li>covered while burning (stone placed after one second): it goes out without a bloom.</li>
 * </ul>
 * One result line, bloomery-sky, in this server's results.
 */
final class HarnessBloomery {

	/** Ticks after placing the blocks before lighting, so the sky light is settled */
	private static final int SETTLE = 40;
	/** One raw iron takes 300 ticks; checked with room to spare */
	private static final int DONE = SETTLE + 300 + 100;

	private static MinecraftServer server;
	private static BlockPos open, covered, coveredLater;
	private static int tick;
	private static boolean openLit, coveredLit, laterLit;
	private static final List<String> problems = new ArrayList<>();

	private HarnessBloomery() {}

	static void start(MinecraftServer started)
	{
		server = started;
		ServerLevel level = server.overworld();
		BlockPos spawn = level.getSharedSpawnPos();
		BlockPos base = new BlockPos(spawn.getX(), level.getMaxBuildHeight() - 12, spawn.getZ());
		open = base;
		covered = base.east(4);
		coveredLater = base.east(8);
		// a server without players stops ticking block entities after 300 ticks (ServerLevel's empty-time rule)
		// unless a chunk is forced: keep the probe's chunks forced while it runs (RC-01)
		for (BlockPos pos : List.of(open, covered, coveredLater))
			level.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
		for (BlockPos pos : List.of(open, covered, coveredLater))
		{
			level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(pos, MFRBlocks.BLOOMERY.get().defaultBlockState());
			if (!(level.getBlockEntity(pos) instanceof BloomeryBlockEntity bloomery))
			{
				problems.add("no bloomery block entity at " + pos.toShortString());
				continue;
			}
			bloomery.setKnownResearch(Set.of("smelt_iron"));
			bloomery.getInventory().setStackInSlot(BloomeryBlockEntity.INPUT, new ItemStack(Items.RAW_IRON));
			bloomery.getInventory().setStackInSlot(BloomeryBlockEntity.CARBON, new ItemStack(Items.COAL));
		}
		level.setBlockAndUpdate(covered.above(), Blocks.STONE.defaultBlockState());
		MinecraftForge.EVENT_BUS.addListener(HarnessBloomery::tick);
		HarnessLog.info("server bloomery probe at " + base.toShortString() + " (open, covered, covered while burning)");
	}

	private static BloomeryBlockEntity at(BlockPos pos)
	{
		return server.overworld().getBlockEntity(pos) instanceof BloomeryBlockEntity bloomery ? bloomery : null;
	}

	private static void tick(TickEvent.ServerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || tick > DONE)
			return;
		tick++;
		if (tick == SETTLE)
		{
			BloomeryBlockEntity a = at(open), b = at(covered), c = at(coveredLater);
			if (a == null || b == null || c == null)
			{
				problems.add("a bloomery is missing before lighting");
				tick = DONE;
			}
			else
			{
				openLit = a.ignite();
				coveredLit = b.ignite();
				laterLit = c.ignite();
			}
		}
		else if (tick == SETTLE + 20)
			server.overworld().setBlockAndUpdate(coveredLater.above(), Blocks.STONE.defaultBlockState());
		else if (tick == DONE)
			finish();
	}

	private static void finish()
	{
		BloomeryBlockEntity a = at(open), b = at(covered), c = at(coveredLater);
		if (!openLit)
			problems.add("the bloomery under open sky did not light");
		else if (a == null || !a.hasBloom())
			problems.add("the bloomery under open sky holds no bloom after " + (DONE - SETTLE) + " ticks");
		if (coveredLit)
			problems.add("the bloomery with a block above it lit");
		if (!laterLit)
			problems.add("the bloomery to be covered while burning did not light under open sky");
		else if (c == null || c.isActive() || c.hasBloom())
			problems.add("the bloomery covered while burning " + (c == null ? "is gone" : c.isActive() ? "still burns" : "made a bloom anyway"));
		HarnessLog.check("bloomery-sky", problems, "open sky: lit and smelted; covered: refused; covered while burning: went out");
		for (BlockPos pos : List.of(open, covered, coveredLater))
			server.overworld().setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
	}
}
