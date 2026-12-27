/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.BigFurnaceBlockEntity;
import minefantasy.mfr.blockentity.BlastFurnaceBlockEntity;
import minefantasy.mfr.blockentity.BloomeryBlockEntity;
import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.blockentity.CrucibleBlockEntity;
import minefantasy.mfr.blockentity.ForgeBlockEntity;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.recipe.AlloyRecipe;
import minefantasy.mfr.recipe.BlastFurnaceRecipe;
import minefantasy.mfr.recipe.BloomeryRecipe;
import minefantasy.mfr.recipe.CarpenterRecipe;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.tool.IToolMFR;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Carpenter, crucible, bloomery, big furnace and blast furnace against the 1.12.2 tile entities (v0.3.9). Each test
 * states the 1.12.2 rule it checks; ticks are driven directly so the counts are exact. Built in the 9x9x9 template.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StationTests {

	private StationTests() {}

	// ---------------------------------------------------------------------------------------------------------------
	/**
	 * Carpenter (TileEntityCarpenter.tryCraft): any non-OTHER tool damages by 1 per click; with the recipe's tool at
	 * bench and tool tier, known research and room for the result, progress += max(0.2, efficiency); otherwise no
	 * progress. Checked: another tool type, missing research, stroke count ⌈time / max(0.2, eff)⌉, save/reload, result.
	 */
	@GameTest(template = "empty")
	public static void carpenterWork(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.CARPENTER_BENCH.get().defaultBlockState());
		String what = "";
		try
		{
			if (!(helper.getLevel().getBlockEntity(pos) instanceof CarpenterBlockEntity bench))
				throw new NoSuchFieldException("no carpenter block entity");
			Field lastHit = CarpenterBlockEntity.class.getDeclaredField("lastHit");
			lastHit.setAccessible(true);
			// getProgress() is the fraction shown in the screen; the checks use the raw progress
			Field rawProgress = CarpenterBlockEntity.class.getDeclaredField("progress");
			rawProgress.setAccessible(true);
			CarpenterRecipe recipe = null;
			ItemStack tool = ItemStack.EMPTY;
			// recipes that need research first, so the research check runs; any other recipe as a fallback
			List<CarpenterRecipe> candidates = new ArrayList<>(helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.CARPENTER.get()));
			candidates.sort((a, b) -> Boolean.compare(a.getResearch().isEmpty(), b.getResearch().isEmpty()));
			for (CarpenterRecipe candidate : candidates)
			{
				if (candidate.getBenchTier() > CarpenterBlockEntity.TIER || candidate.getTool() == Tool.HANDS)
					continue;
				ItemStack found = tool(candidate.getTool(), candidate.getToolTier());
				if (found.isEmpty() || !fillGrid(bench.getInventory(), CarpenterBlockEntity.WIDTH, CarpenterBlockEntity.HEIGHT, candidate))
					continue;
				bench.updateCraftingData();
				if (bench.canCraft() && candidate.getTime() > 3 * Math.max(0.2F, ToolHelper.getCrafterEfficiency(found)))
				{
					recipe = candidate;
					tool = found;
					break;
				}
				clearGrid(bench.getInventory(), CarpenterBlockEntity.OUTPUT);
			}
			if (recipe == null)
				throw new NoSuchFieldException("no carpenter recipe with research and a tool could be laid out");
			what = recipe.getId().toString();
			float step = Math.max(0.2F, ToolHelper.getCrafterEfficiency(tool));

			// research not known yet: the click wears the tool but adds nothing
			player.setItemInHand(InteractionHand.MAIN_HAND, tool);
			if (!recipe.getResearch().isEmpty())
			{
				PlayerData.get(player).removeResearch(recipe.getResearch());
				lastHit.setLong(bench, -100L);
				bench.tryCraft(player);
				if (rawProgress.getFloat(bench) != 0F)
					problems.add("worked without the research " + recipe.getResearch());
				if (player.getMainHandItem().isDamageableItem() && player.getMainHandItem().getDamageValue() != 1)
					problems.add("a refused click did not wear the tool (1.12.2 damages any tool)");
				PlayerData.get(player).addResearch(recipe.getResearch());
			}

			ItemStack other = otherTool(recipe.getTool());
			if (!other.isEmpty())
			{
				player.setItemInHand(InteractionHand.MAIN_HAND, other);
				lastHit.setLong(bench, -100L);
				bench.tryCraft(player);
				if (rawProgress.getFloat(bench) != 0F)
					problems.add("a " + ToolHelper.getToolType(other) + " worked a " + recipe.getTool() + " recipe");
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, tool);
			int strokes = (int) Math.ceil(recipe.getTime() / step);
			for (int i = 0; i < strokes - 1; i++)
			{
				lastHit.setLong(bench, -100L);
				bench.tryCraft(player);
			}
			if (!Gt.near(rawProgress.getFloat(bench), (strokes - 1) * step))
				problems.add("progress " + rawProgress.getFloat(bench) + " after " + (strokes - 1) + " strokes, 1.12.2 " + (strokes - 1) * step);
			if (!bench.getInventory().getStackInSlot(CarpenterBlockEntity.OUTPUT).isEmpty())
				problems.add("finished before " + strokes + " strokes");
			BlockEntity copy = BlockEntity.loadStatic(pos, bench.getBlockState(), bench.saveWithFullMetadata());
			if (!(copy instanceof CarpenterBlockEntity reloaded) || rawProgress.getFloat(reloaded) != rawProgress.getFloat(bench))
				problems.add("progress lost through save/reload");
			lastHit.setLong(bench, -100L);
			bench.tryCraft(player);
			ItemStack out = Heatable.unwrap(bench.getInventory().getStackInSlot(CarpenterBlockEntity.OUTPUT));
			if (!out.is(recipe.getResult().getItem()))
				problems.add("after " + strokes + " strokes the output holds " + out + ", expected " + recipe.getResult());
		}
		catch (ReflectiveOperationException e)
		{
			problems.add(e.getMessage() == null ? e.toString() : e.getMessage());
		}
		finally
		{
			helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			Gt.remove(player);
		}
		Gt.check(helper, "carpenterWork", problems, what);
	}

	// ---------------------------------------------------------------------------------------------------------------
	/**
	 * Crucible on a forge (TileEntityCrucible.update): heat = the forge's temperature; while an alloy matches,
	 * progress += max(1, round(temperature / 600)) per tick up to 400 (tier 0), then one of each input becomes the
	 * result; no heat, no progress (and progress resets).
	 */
	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void crucibleAlloy(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		BlockPos forgePos = helper.absolutePos(new BlockPos(4, 1, 4));
		BlockPos pos = forgePos.above();
		String what = "";
		try
		{
			level.setBlockAndUpdate(forgePos, MFRBlocks.FORGE_STONE.get().defaultBlockState());
			level.setBlockAndUpdate(pos, MFRBlocks.CRUCIBLE_STONE.get().defaultBlockState());
			if (!(level.getBlockEntity(forgePos) instanceof ForgeBlockEntity forge) || !(level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible))
				throw new NoSuchFieldException("forge or crucible missing");
			Field forgeTemperature = ForgeBlockEntity.class.getDeclaredField("temperature");
			Field lit = ForgeBlockEntity.class.getDeclaredField("lit");
			Method tick = CrucibleBlockEntity.class.getDeclaredMethod("tick", BlockState.class);
			forgeTemperature.setAccessible(true);
			lit.setAccessible(true);
			tick.setAccessible(true);
			AlloyRecipe recipe = null;
			for (AlloyRecipe candidate : level.getRecipeManager().getAllRecipesFor(MFRRecipes.ALLOY.get()))
			{
				if (candidate.getCrucibleTier() > crucible.getTier())
					continue;
				clearGrid(crucible.getInventory(), CrucibleBlockEntity.OUTPUT);
				int slot = 0;
				boolean ok = true;
				for (AlloyRecipe.Part part : candidate.getRatio())
				{
					ItemStack[] items = part.ingredient().getItems();
					if (items.length == 0)
						ok = false;
					for (int i = 0; ok && i < part.count(); i++, slot++)
						if (slot < CrucibleBlockEntity.OUTPUT)
							crucible.getInventory().setStackInSlot(slot, items[0].copyWithCount(1));
						else
							ok = false;
				}
				if (ok && candidate.match(minefantasy.mfr.recipe.CraftingGrid.of(crucible.getInventory(), 3, 3)) > 0)
				{
					recipe = candidate;
					break;
				}
			}
			if (recipe == null)
				throw new NoSuchFieldException("no tier-0 alloy could be laid out");
			if (!recipe.getResearch().isEmpty())
				crucible.setKnownResearch(Set.of(recipe.getResearch()));
			what = recipe.getId().toString();
			int[] before = counts(crucible.getInventory(), CrucibleBlockEntity.OUTPUT);
			ItemStack expected = recipe.getResult(minefantasy.mfr.recipe.CraftingGrid.of(crucible.getInventory(), 3, 3));

			// cold forge: nothing happens
			lit.setBoolean(forge, false);
			for (int i = 0; i < 20; i++)
				tick.invoke(crucible, level.getBlockState(pos));
			if (crucible.getData().get(0) != 0)
				problems.add("progress " + crucible.getData().get(0) + " without heat");

			lit.setBoolean(forge, true);
			int temperature = 1500;
			forgeTemperature.setFloat(forge, temperature);
			int perTick = Math.max(1, Math.round(temperature / 600F));
			int ticks = (int) Math.ceil(400 / (double) perTick);
			for (int i = 0; i < ticks - 1; i++)
				tick.invoke(crucible, level.getBlockState(pos));
			if (crucible.getData().get(0) != (ticks - 1) * perTick)
				problems.add("progress " + crucible.getData().get(0) + " after " + (ticks - 1) + " ticks at " + temperature + ", 1.12.2 " + (ticks - 1) * perTick);
			if (!crucible.getInventory().getStackInSlot(CrucibleBlockEntity.OUTPUT).isEmpty())
				problems.add("alloy done early");
			tick.invoke(crucible, level.getBlockState(pos));
			ItemStack out = crucible.getInventory().getStackInSlot(CrucibleBlockEntity.OUTPUT);
			if (!ItemStack.isSameItemSameTags(out, expected) || out.getCount() != expected.getCount())
				problems.add("after " + ticks + " ticks the output holds " + out + ", expected " + expected);
			int[] after = counts(crucible.getInventory(), CrucibleBlockEntity.OUTPUT);
			for (int s = 0; s < before.length; s++)
				if (before[s] > 0 && after[s] != before[s] - 1)
					problems.add("input slot " + s + ": " + before[s] + " -> " + after[s] + ", expected one used");
		}
		catch (ReflectiveOperationException e)
		{
			problems.add(e.getMessage() == null ? e.toString() : e.getMessage());
		}
		finally
		{
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(forgePos, Blocks.AIR.defaultBlockState());
		}
		Gt.check(helper, "crucibleAlloy", problems, what);
	}

	// ---------------------------------------------------------------------------------------------------------------
	/**
	 * Bloomery (TileEntityBloomery): carbon must be exactly ⌈ore / uses⌉ (hasEnoughCarbon); lit, it runs 300 ticks per
	 * ore and turns all of it into a bloom of as many results, using up ore and carbon; hammer blows knock out at most
	 * one bar each, so the bars that come out plus those left always equal the bloom.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void bloomeryRun(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		level.setBlockAndUpdate(pos, MFRBlocks.BLOOMERY.get().defaultBlockState());
		// the bloomery needs open sky (1.12.2 too); open the column above it and give sky light time to settle
		java.util.Map<BlockPos, BlockState> roof = new java.util.LinkedHashMap<>();
		for (BlockPos above = pos.above(); above.getY() < level.getMaxBuildHeight(); above = above.above())
			if (!level.getBlockState(above).isAir())
			{
				roof.put(above.immutable(), level.getBlockState(above));
				level.setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
			}
		helper.runAfterDelay(40, () -> bloomeryAfterLight(helper, player, pos, roof));
	}

	private static String skyNote = "";

	/** Which blocks were above the test position (diagnostics for the sky check) */
	private static String describe(java.util.Map<BlockPos, BlockState> roof)
	{
		java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (var entry : roof.entrySet())
		{
			counts.merge(ForgeRegistries.BLOCKS.getKey(entry.getValue().getBlock()).toString(), 1, Integer::sum);
			low = Math.min(low, entry.getKey().getY());
			high = Math.max(high, entry.getKey().getY());
		}
		return roof.isEmpty() ? "nothing above" : counts + " between y " + low + " and " + high;
	}

	private static void bloomeryAfterLight(GameTestHelper helper, ServerPlayer player, BlockPos pos, java.util.Map<BlockPos, BlockState> roof)
	{
		List<String> problems = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		String what = "";
		try
		{
			if (!(level.getBlockEntity(pos) instanceof BloomeryBlockEntity bloomery))
				throw new NoSuchFieldException("no bloomery block entity");
			BloomeryRecipe recipe = null;
			for (BloomeryRecipe candidate : level.getRecipeManager().getAllRecipesFor(MFRRecipes.BLOOMERY.get()))
				if (candidate.getIngredient().getItems().length > 0)
				{
					recipe = candidate;
					break;
				}
			Item carbon = null;
			for (Item item : List.of(Items.CHARCOAL, Items.COAL))
				if (SmithingData.getCarbonUses(new ItemStack(item)) > 0)
				{
					carbon = item;
					break;
				}
			if (recipe == null || carbon == null)
				throw new NoSuchFieldException("no bloomery recipe or carbon item");
			if (!recipe.getResearch().isEmpty())
				bloomery.setKnownResearch(Set.of(recipe.getResearch()));
			what = recipe.getId().toString();
			int ore = 3;
			int uses = SmithingData.getCarbonUses(new ItemStack(carbon));
			int needed = (int) Math.ceil(ore / (float) uses);
			bloomery.getInventory().setStackInSlot(BloomeryBlockEntity.INPUT, recipe.getIngredient().getItems()[0].copyWithCount(ore));
			bloomery.getInventory().setStackInSlot(BloomeryBlockEntity.CARBON, new ItemStack(carbon, needed + 1));
			if (bloomery.getCurrentRecipe() != null)
				problems.add("accepts " + (needed + 1) + " carbon; 1.12.2 needs exactly " + needed);
			bloomery.getInventory().setStackInSlot(BloomeryBlockEntity.CARBON, new ItemStack(carbon, needed));
			if (bloomery.getCurrentRecipe() == null)
				problems.add("no recipe with " + ore + " ore and exactly " + needed + " carbon (" + uses + " uses each)");
			Field ticksPerItem = BloomeryBlockEntity.class.getDeclaredField("TICKS_PER_ITEM");
			ticksPerItem.setAccessible(true);
			if (ticksPerItem.getInt(null) != 300)
				problems.add("smelting time " + ticksPerItem.getInt(null) + " ticks per ore, 1.12.2 300");
			BlockState state = level.getBlockState(pos);
			if (level.canSeeSky(pos.above()))
			{
				// the full run: lit under open sky, 300 ticks per ore
				if (!bloomery.ignite())
					problems.add("does not light with exactly " + needed + " carbon under open sky");
				for (int i = 0; i < ore * 300 - 1; i++)
					BloomeryBlockEntity.serverTick(level, pos, state, bloomery);
				if (!bloomery.isActive() || bloomery.hasBloom())
					problems.add("not still burning one tick before " + ore * 300);
				BloomeryBlockEntity.serverTick(level, pos, state, bloomery);
				skyNote = "full run under open sky";
			}
			else
			{
				// No sky light at the test position, even after opening the column above it and waiting (see the
				// summary for the evidence). The sky condition itself can't be exercised here; it stays covered by
				// 1.12.2 parity reading (same canSeeSky check at ignition and every tick). Smelting is checked by
				// running the end of the job directly.
				if (bloomery.canIgnite())
					problems.add("ignites without open sky");
				skyNote = "no sky light in the GameTest world here (sky light " + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos.above())
						+ " after clearing " + roof.size() + " blocks above, " + describe(roof) + "; dimension has sky light: "
						+ level.dimensionType().hasSkyLight() + "): ignition under sky not exercised, smelting checked directly";
				Method smelt = BloomeryBlockEntity.class.getDeclaredMethod("smelt");
				smelt.setAccessible(true);
				smelt.invoke(bloomery);
			}
			ItemStack bloom = bloomery.getInventory().getStackInSlot(BloomeryBlockEntity.BLOOM);
			if (!bloom.is(recipe.getResult().getItem()) || bloom.getCount() != ore)
				problems.add("bloom " + bloom + ", expected " + ore + " x " + recipe.getResult());
			if (!bloomery.getInventory().getStackInSlot(BloomeryBlockEntity.INPUT).isEmpty()
					|| !bloomery.getInventory().getStackInSlot(BloomeryBlockEntity.CARBON).isEmpty())
				problems.add("ore or carbon left after smelting");
			ItemStack hammer = tool(Tool.HAMMER, 0);
			player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
			for (int i = 0; i < 200 && bloomery.hasBloom(); i++)
			{
				player.getMainHandItem().setDamageValue(0);
				bloomery.tryHammer(player);
			}
			int out = 0;
			for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3)))
				if (Heatable.unwrap(entity.getItem()).is(recipe.getResult().getItem()))
					out += entity.getItem().getCount();
			int left = bloomery.getInventory().getStackInSlot(BloomeryBlockEntity.BLOOM).getCount();
			if (out + left != ore)
				problems.add("hammering: " + out + " bars out + " + left + " left, expected " + ore + " in total");
		}
		catch (ReflectiveOperationException e)
		{
			problems.add(e.getMessage() == null ? e.toString() : e.getMessage());
		}
		finally
		{
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			roof.forEach(level::setBlockAndUpdate);
			for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3)))
				entity.discard();
			Gt.remove(player);
		}
		Gt.check(helper, "bloomeryRun", problems, what + "; " + skyNote);
	}

	// ---------------------------------------------------------------------------------------------------------------
	/**
	 * Big furnace (TileEntityBigFurnace): built = front open, both sides and back firebrick or furnace, and firebrick
	 * on top of the furnace. The heater burns forge fuel for ⌈duration / 8⌉ ticks, its heat moves 1 per tick towards the
	 * fuel's temperature; the furnace above takes the heater's heat and adds it to progress each tick while it can
	 * smelt, smelting one item per slot once progress has reached 100000 at the start of a tick.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void bigFurnaceRun(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		BlockPos heaterPos = helper.absolutePos(new BlockPos(4, 1, 4));
		BlockPos furnacePos = heaterPos.above();
		List<BlockPos> placed = new ArrayList<>();
		try
		{
			set(level, placed, heaterPos, MFRBlocks.FURNACE_HEATER.get().defaultBlockState());
			set(level, placed, furnacePos, MFRBlocks.FURNACE_STONE.get().defaultBlockState());
			Direction facing = level.getBlockState(furnacePos).getValue(HorizontalDirectionalBlock.FACING);
			for (BlockPos base : List.of(heaterPos, furnacePos))
				for (Direction side : List.of(facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()))
					set(level, placed, base.relative(side), MFRBlocks.FIREBRICKS.get().defaultBlockState());
			set(level, placed, furnacePos.above(), MFRBlocks.FIREBRICKS.get().defaultBlockState());
			if (!(level.getBlockEntity(heaterPos) instanceof BigFurnaceBlockEntity heater) || !(level.getBlockEntity(furnacePos) instanceof BigFurnaceBlockEntity furnace))
				throw new NoSuchFieldException("big furnace block entities missing");
			Method exists = BigFurnaceBlockEntity.class.getDeclaredMethod("structureExists");
			Field heat = BigFurnaceBlockEntity.class.getDeclaredField("heat");
			Field progress = BigFurnaceBlockEntity.class.getDeclaredField("progress");
			exists.setAccessible(true);
			heat.setAccessible(true);
			progress.setAccessible(true);
			if (!(Boolean) exists.invoke(heater) || !(Boolean) exists.invoke(furnace))
				problems.add("complete structure not recognised");
			level.setBlockAndUpdate(furnacePos.above(), Blocks.AIR.defaultBlockState());
			if ((Boolean) exists.invoke(furnace))
				problems.add("furnace recognised without firebrick on top");
			level.setBlockAndUpdate(furnacePos.above(), MFRBlocks.FIREBRICKS.get().defaultBlockState());

			// heater: 10 ticks to notice the structure, then fuel
			heater.getInventory().setStackInSlot(0, new ItemStack(Items.COAL, 2));
			SmithingData.ForgeFuel coal = SmithingData.getFuel(new ItemStack(Items.COAL));
			int burn = (int) Math.ceil(coal.duration() / 8F);
			for (int i = 0; i < 10; i++)
				BigFurnaceBlockEntity.serverTick(level, heaterPos, level.getBlockState(heaterPos), heater);
			// tick 10: built, fuel loaded (no heat gained that tick, heat < maxHeat was checked before loading)
			for (int i = 0; i < 50; i++)
				BigFurnaceBlockEntity.serverTick(level, heaterPos, level.getBlockState(heaterPos), heater);
			if (heat.getInt(heater) != 50)
				problems.add("heater heat " + heat.getInt(heater) + " 50 ticks after lighting, 1.12.2 50 (1 per tick towards " + coal.temperature() + ")");
			if (heater.getInventory().getStackInSlot(0).getCount() != 1)
				problems.add("heater used " + (2 - heater.getInventory().getStackInSlot(0).getCount()) + " coal in its first " + burn + " ticks");

			// furnace: fixed heater heat, exact smelting tick
			furnace.getInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 2));
			for (int i = 0; i < 10; i++)
			{
				heat.setInt(heater, 1500);
				BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
			}
			progress.setInt(furnace, 0);
			int ticks = (int) Math.ceil(BigFurnaceBlockEntity.MAX_PROGRESS / 1500.0) + 1;
			for (int i = 0; i < ticks - 1; i++)
			{
				heat.setInt(heater, 1500);
				BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
			}
			if (!furnace.getInventory().getStackInSlot(4).isEmpty())
				problems.add("smelted before tick " + ticks);
			heat.setInt(heater, 1500);
			BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
			if (!furnace.getInventory().getStackInSlot(4).is(Items.STONE) || furnace.getInventory().getStackInSlot(0).getCount() != 1)
				problems.add("tick " + ticks + ": output " + furnace.getInventory().getStackInSlot(4) + ", input " + furnace.getInventory().getStackInSlot(0));
		}
		catch (ReflectiveOperationException e)
		{
			problems.add(e.getMessage() == null ? e.toString() : e.getMessage());
		}
		finally
		{
			for (BlockPos p : placed)
				level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
		}
		Gt.check(helper, "bigFurnaceRun", problems, "structure, heater heat, smelting tick");
	}

	// ---------------------------------------------------------------------------------------------------------------
	/**
	 * Blast furnace (TileEntityBlastHeater/Chamber): heater = firebrick on its four corners, four sides open; chamber =
	 * firebrick on four sides. While built, below the smoke limit and burning (blast fuel ÷ 4 ticks per item),
	 * progress += 1 per tick; at 1200 every chamber above with carbon smelts one input, into a crucible under the heater.
	 * Smoke is cleared each tick here (no chimney in the test), as a chimney would.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void blastFurnaceRun(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		BlockPos cruciblePos = helper.absolutePos(new BlockPos(4, 1, 4));
		BlockPos heaterPos = cruciblePos.above();
		BlockPos chamberPos = heaterPos.above();
		List<BlockPos> placed = new ArrayList<>();
		String what = "";
		try
		{
			set(level, placed, cruciblePos, MFRBlocks.CRUCIBLE_STONE.get().defaultBlockState());
			set(level, placed, heaterPos, MFRBlocks.BLAST_HEATER.get().defaultBlockState());
			set(level, placed, chamberPos, MFRBlocks.BLAST_CHAMBER.get().defaultBlockState());
			for (int[] c : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}})
				set(level, placed, heaterPos.offset(c[0], 0, c[1]), MFRBlocks.FIREBRICKS.get().defaultBlockState());
			for (Direction side : Direction.Plane.HORIZONTAL)
				set(level, placed, chamberPos.relative(side), MFRBlocks.FIREBRICKS.get().defaultBlockState());
			if (!(level.getBlockEntity(heaterPos) instanceof BlastFurnaceBlockEntity heater) || !(level.getBlockEntity(chamberPos) instanceof BlastFurnaceBlockEntity chamber)
					|| !(level.getBlockEntity(cruciblePos) instanceof CrucibleBlockEntity crucible))
				throw new NoSuchFieldException("blast furnace block entities missing");
			BlastFurnaceRecipe recipe = null;
			for (BlastFurnaceRecipe candidate : level.getRecipeManager().getAllRecipesFor(MFRRecipes.BLAST_FURNACE.get()))
				if (candidate.getIngredient().getItems().length > 0)
				{
					recipe = candidate;
					break;
				}
			Item fuel = null;
			for (Item item : List.of(Items.COAL, Items.CHARCOAL))
				if (SmithingData.getBlastBurnTime(new ItemStack(item)) > 0 && SmithingData.getCarbonUses(new ItemStack(item)) > 0)
				{
					fuel = item;
					break;
				}
			if (recipe == null || fuel == null)
				throw new NoSuchFieldException("no blast furnace recipe or blast fuel / carbon item");
			what = recipe.getId().toString();
			if (!recipe.getResearch().isEmpty())
				chamber.setKnownResearch(Set.of(recipe.getResearch()));
			chamber.getInventory().setStackInSlot(BlastFurnaceBlockEntity.CARBON, new ItemStack(fuel));
			chamber.getInventory().setStackInSlot(BlastFurnaceBlockEntity.INPUT, recipe.getIngredient().getItems()[0].copyWithCount(1));
			heater.getInventory().setStackInSlot(BlastFurnaceBlockEntity.FUEL, new ItemStack(fuel, 64));
			chamber.updateBuilt();
			// 1.12.2 order per tick: fuel--; if burning progress++ (blast at 1200) else load fuel (that tick adds nothing)
			int burn = SmithingData.getBlastBurnTime(new ItemStack(fuel)) / 4;
			int modelFuel = 0, modelProgress = 0, blastTick = 0;
			for (int t = 1; blastTick == 0 && t < 10000; t++)
			{
				if (modelFuel > 0)
					modelFuel--;
				if (modelFuel > 0)
				{
					if (++modelProgress >= BlastFurnaceBlockEntity.MAX_PROGRESS)
						blastTick = t;
				}
				else
					modelFuel = burn;
			}
			for (int i = 0; i < blastTick - 1; i++)
			{
				heater.setSmoke(0);
				BlastFurnaceBlockEntity.serverTick(level, heaterPos, level.getBlockState(heaterPos), heater);
			}
			if (!crucible.getInventory().getStackInSlot(CrucibleBlockEntity.OUTPUT).isEmpty())
				problems.add("blast before tick " + blastTick + " (fuel lasts " + burn + " ticks)");
			heater.setSmoke(0);
			BlastFurnaceBlockEntity.serverTick(level, heaterPos, level.getBlockState(heaterPos), heater);
			ItemStack out = crucible.getInventory().getStackInSlot(CrucibleBlockEntity.OUTPUT);
			if (!out.is(recipe.getResult().getItem()))
				problems.add("after " + blastTick + " ticks the crucible holds " + out + ", expected " + recipe.getResult());
			if (!chamber.getInventory().getStackInSlot(BlastFurnaceBlockEntity.INPUT).isEmpty())
				problems.add("chamber input not used");
		}
		catch (ReflectiveOperationException e)
		{
			problems.add(e.getMessage() == null ? e.toString() : e.getMessage());
		}
		finally
		{
			for (BlockPos p : placed)
				level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
			for (Direction side : Direction.Plane.HORIZONTAL)
				if (level.getBlockState(heaterPos.relative(side)).is(Blocks.FIRE))
					level.setBlockAndUpdate(heaterPos.relative(side), Blocks.AIR.defaultBlockState());
		}
		Gt.check(helper, "blastFurnaceRun", problems, what);
	}

	// ---------------------------------------------------------------------------------------------------------------

	/**
	 * R4-07 (intentional difference, D-R4-21): blast furnace results that miss a crucible. Hardcore ingots on: as in
	 * 1.12.2, 1 in 3 drops and the rest is lost. Hardcore ingots off: every result drops (1.12.2 destroyed them all).
	 * The config is switched and restored within this one tick.
	 */
	@GameTest(template = "empty")
	public static void blastFurnaceOutputWithoutCrucible(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		BlockPos heaterPos = helper.absolutePos(new BlockPos(2, 2, 2));
		List<BlockPos> placed = new ArrayList<>();
		boolean original = minefantasy.mfr.config.MFRConfig.get(minefantasy.mfr.config.MFRConfig.HARDCORE_INGOTS);
		String summary = "";
		try
		{
			set(level, placed, heaterPos, MFRBlocks.BLAST_HEATER.get().defaultBlockState());
			if (!(level.getBlockEntity(heaterPos) instanceof BlastFurnaceBlockEntity heater))
				throw new NoSuchFieldException("blast heater block entity missing");
			Method output = BlastFurnaceBlockEntity.class.getDeclaredMethod("output", ItemStack.class);
			output.setAccessible(true);
			net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(heaterPos).inflate(3);
			clearDrops(level, area);
			int runs = 300;
			minefantasy.mfr.config.MFRConfig.HARDCORE_INGOTS.set(true);
			for (int i = 0; i < runs; i++)
				output.invoke(heater, new ItemStack(Items.IRON_INGOT));
			int hardcoreDropped = clearDrops(level, area);
			// binomial(300, 1/3): mean 100, sd 8.2; 60..140 is about five standard deviations
			if (hardcoreDropped < 60 || hardcoreDropped > 140)
				problems.add("hardcore ingots on: " + hardcoreDropped + " of " + runs + " results dropped, 1.12.2 drops 1 in 3 (expected 60..140)");
			minefantasy.mfr.config.MFRConfig.HARDCORE_INGOTS.set(false);
			for (int i = 0; i < 50; i++)
				output.invoke(heater, new ItemStack(Items.IRON_INGOT, 2));
			int plainDropped = clearDrops(level, area);
			if (plainDropped != 100)
				problems.add("hardcore ingots off: " + plainDropped + " of 100 ingots dropped, expected every one");
			summary = "on: " + hardcoreDropped + "/" + runs + " dropped; off: " + plainDropped + "/100";
		}
		catch (ReflectiveOperationException e)
		{
			problems.add(e.getMessage() == null ? e.toString() : e.getMessage());
		}
		finally
		{
			minefantasy.mfr.config.MFRConfig.HARDCORE_INGOTS.set(original);
			for (BlockPos p : placed)
				level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
		}
		Gt.check(helper, "blastFurnaceOutputWithoutCrucible", problems, summary);
	}

	private static int clearDrops(ServerLevel level, net.minecraft.world.phys.AABB area)
	{
		int count = 0;
		for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, area))
		{
			count += drop.getItem().getCount();
			drop.discard();
		}
		return count;
	}

	/**
	 * R4-08 (intentional correction, D-R4-21): without its heater the big furnace's heat falls by 4 per tick and stops
	 * at 0 (1.12.2 kept going negative, so progress shrank and a restored heater first had to climb back). Checks: the
	 * falling heat adds exactly what 1.12.2 added while it was positive, nothing once it is 0, the restored heater's
	 * heat applies on the next tick, and the furnace then smelts exactly one item when progress gets there.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void bigFurnaceHeaterRemovedAndRestored(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		BlockPos heaterPos = helper.absolutePos(new BlockPos(4, 1, 4));
		BlockPos furnacePos = heaterPos.above();
		List<BlockPos> placed = new ArrayList<>();
		try
		{
			set(level, placed, heaterPos, MFRBlocks.FURNACE_HEATER.get().defaultBlockState());
			set(level, placed, furnacePos, MFRBlocks.FURNACE_STONE.get().defaultBlockState());
			Direction facing = level.getBlockState(furnacePos).getValue(HorizontalDirectionalBlock.FACING);
			for (BlockPos base : List.of(heaterPos, furnacePos))
				for (Direction side : List.of(facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()))
					set(level, placed, base.relative(side), MFRBlocks.FIREBRICKS.get().defaultBlockState());
			set(level, placed, furnacePos.above(), MFRBlocks.FIREBRICKS.get().defaultBlockState());
			if (!(level.getBlockEntity(heaterPos) instanceof BigFurnaceBlockEntity heater) || !(level.getBlockEntity(furnacePos) instanceof BigFurnaceBlockEntity furnace))
				throw new NoSuchFieldException("big furnace block entities missing");
			Field heat = BigFurnaceBlockEntity.class.getDeclaredField("heat");
			Field progress = BigFurnaceBlockEntity.class.getDeclaredField("progress");
			heat.setAccessible(true);
			progress.setAccessible(true);
			furnace.getInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 2));

			// phase 1: heater at 200
			for (int i = 0; i < 10; i++)
			{
				heat.setInt(heater, 200);
				BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
			}
			int base = progress.getInt(furnace);
			if (heat.getInt(furnace) != 200)
				problems.add("furnace heat " + heat.getInt(furnace) + " with the heater at 200");

			// phase 2: heater gone; 196 + 192 + ... + 4 = 4900, then nothing
			level.setBlockAndUpdate(heaterPos, Blocks.AIR.defaultBlockState());
			int minHeat = Integer.MAX_VALUE;
			int atFifty = 0;
			for (int i = 1; i <= 100; i++)
			{
				BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
				minHeat = Math.min(minHeat, heat.getInt(furnace));
				if (i == 50)
					atFifty = progress.getInt(furnace);
			}
			if (minHeat < 0)
				problems.add("heat went negative (" + minHeat + ") without the heater");
			if (heat.getInt(furnace) != 0)
				problems.add("heat " + heat.getInt(furnace) + " after 100 ticks without the heater, expected 0");
			if (progress.getInt(furnace) != base + 4900)
				problems.add("progress without the heater: +" + (progress.getInt(furnace) - base) + ", the falling heat gives exactly +4900");
			if (progress.getInt(furnace) != atFifty)
				problems.add("progress changed after heat reached 0: " + atFifty + " -> " + progress.getInt(furnace));
			if (!furnace.getInventory().getStackInSlot(4).isEmpty())
				problems.add("output without enough progress: " + furnace.getInventory().getStackInSlot(4));

			// phase 3: heater back at 1500: applies on the very next tick
			set(level, placed, heaterPos, MFRBlocks.FURNACE_HEATER.get().defaultBlockState());
			if (!(level.getBlockEntity(heaterPos) instanceof BigFurnaceBlockEntity restored))
				throw new NoSuchFieldException("restored heater block entity missing");
			int before = progress.getInt(furnace);
			heat.setInt(restored, 1500);
			BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
			if (heat.getInt(furnace) != 1500 || progress.getInt(furnace) != before + 1500)
				problems.add("first tick with the heater back: heat " + heat.getInt(furnace) + ", progress +" + (progress.getInt(furnace) - before)
						+ "; expected 1500 and +1500 (no recovery delay)");
			// smelts once progress reaches 100000 at the start of a tick
			int p = progress.getInt(furnace);
			int ticks = 0;
			while (p < BigFurnaceBlockEntity.MAX_PROGRESS)
			{
				p += 1500;
				ticks++;
			}
			for (int i = 0; i < ticks; i++)
			{
				heat.setInt(restored, 1500);
				BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
			}
			if (!furnace.getInventory().getStackInSlot(4).isEmpty())
				problems.add("smelted before progress reached " + BigFurnaceBlockEntity.MAX_PROGRESS);
			heat.setInt(restored, 1500);
			BigFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
			ItemStack out = furnace.getInventory().getStackInSlot(4);
			if (!out.is(Items.STONE) || out.getCount() != 1 || furnace.getInventory().getStackInSlot(0).getCount() != 1)
				problems.add("after the restored run: output " + out + ", input " + furnace.getInventory().getStackInSlot(0) + "; expected 1 stone, 1 cobblestone left");
			if (clearDrops(level, new net.minecraft.world.phys.AABB(furnacePos).inflate(3)) != 0)
				problems.add("items dropped around the furnace");
		}
		catch (ReflectiveOperationException e)
		{
			problems.add(e.getMessage() == null ? e.toString() : e.getMessage());
		}
		finally
		{
			for (BlockPos p : placed)
				level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
		}
		Gt.check(helper, "bigFurnaceHeaterRemovedAndRestored", problems, "floor at 0, exact progress, immediate recovery, one item");
	}

	private static void set(ServerLevel level, List<BlockPos> placed, BlockPos pos, BlockState state)
	{
		level.setBlockAndUpdate(pos, state);
		placed.add(0, pos);
	}

	static boolean fillGrid(ItemStackHandler inventory, int width, int height, GridRecipe recipe)
	{
		if (recipe.isCustomMaterial() || recipe.getWidth() > width || recipe.getHeight() > height
				|| recipe.getIngredients().size() != recipe.getWidth() * recipe.getHeight())
			return false;
		for (int y = 0; y < recipe.getHeight(); y++)
			for (int x = 0; x < recipe.getWidth(); x++)
			{
				var ingredient = recipe.getIngredients().get(y * recipe.getWidth() + x);
				if (ingredient.isEmpty())
					continue;
				ItemStack[] items = ingredient.getItems();
				if (items.length == 0)
					return false;
				inventory.setStackInSlot(y * width + x, items[0].copyWithCount(1));
			}
		return true;
	}

	static void clearGrid(ItemStackHandler inventory, int upTo)
	{
		for (int slot = 0; slot <= upTo && slot < inventory.getSlots(); slot++)
			inventory.setStackInSlot(slot, ItemStack.EMPTY);
	}

	private static int[] counts(ItemStackHandler inventory, int upTo)
	{
		int[] counts = new int[upTo];
		for (int slot = 0; slot < upTo; slot++)
			counts[slot] = inventory.getStackInSlot(slot).getCount();
		return counts;
	}

	private static ItemStack tool(Tool type, int tier)
	{
		for (Item item : ForgeRegistries.ITEMS)
		{
			if (!(item instanceof IToolMFR))
				continue;
			ItemStack stack = item instanceof IMaterialItem ? MaterialHelper.construct(item, "steel") : new ItemStack(item);
			if (ToolHelper.getToolType(stack) == type && ToolHelper.getCrafterTier(stack) >= tier && ToolHelper.getCrafterEfficiency(stack) > 0F)
				return stack;
		}
		return ItemStack.EMPTY;
	}

	private static ItemStack otherTool(Tool type)
	{
		for (Item item : ForgeRegistries.ITEMS)
		{
			if (!(item instanceof IToolMFR))
				continue;
			ItemStack stack = item instanceof IMaterialItem ? MaterialHelper.construct(item, "steel") : new ItemStack(item);
			Tool other = ToolHelper.getToolType(stack);
			if (other != type && other != Tool.OTHER && other != Tool.HANDS)
				return stack;
		}
		return ItemStack.EMPTY;
	}
}
