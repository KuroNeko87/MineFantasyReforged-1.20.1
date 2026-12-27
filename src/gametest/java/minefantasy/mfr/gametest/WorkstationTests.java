/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.blockentity.ForgeBlockEntity;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.recipe.AnvilRecipe;
import minefantasy.mfr.blockentity.TanningRackBlockEntity;
import minefantasy.mfr.gametest.reference.UpstreamForge;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.material.CustomMaterialRegistry;
import net.minecraft.resources.ResourceLocation;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.recipe.TannerRecipe;
import minefantasy.mfr.tool.IToolMFR;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Workstation flows against the 1.12.2 rules. Tanning (TileEntityTanningRack.interact, v0.3.9): the hung item needs the
 * recipe's tool type at the recipe's tier or better; every stroke damages the tool by 1 and adds the tool's crafter
 * efficiency to the progress; the result replaces the input when progress reaches the recipe time; other tools do
 * nothing. The 1.12.2 swing penalty (swingProgress) does not apply to a right click by a player at rest, so plain
 * strokes are comparable.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkstationTests {

	private WorkstationTests() {}

	@GameTest(template = "empty")
	public static void tanningFlow(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		try
		{
			run(helper, player, pos, problems);
		}
		finally
		{
			helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			Gt.remove(player);
		}
		Gt.check(helper, "tanningFlow", problems, "strokes, tool wear, wrong tool, save/reload mid-work, result");
	}

	private static void run(GameTestHelper helper, ServerPlayer player, BlockPos pos, List<String> problems)
	{
		// the refined rack: the basic one may break at random when a job finishes (1.12.2 too)
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.TANNER_REFINED.get().defaultBlockState());
		if (!(helper.getLevel().getBlockEntity(pos) instanceof TanningRackBlockEntity rack))
		{
			problems.add("no tanning rack block entity");
			return;
		}
		TannerRecipe recipe = null;
		ItemStack tool = ItemStack.EMPTY;
		for (TannerRecipe candidate : helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.TANNER.get()))
		{
			ItemStack found = findTool(candidate.getTool(), candidate.getToolTier(), true);
			if (!found.isEmpty() && candidate.getIngredients().get(0).getItems().length > 0)
			{
				recipe = candidate;
				tool = found;
				break;
			}
		}
		if (recipe == null)
		{
			problems.add("no tanner recipe with a usable MineFantasy tool");
			return;
		}
		if (!recipe.getResearch().isEmpty())
			rack.setKnownResearch(Set.of(recipe.getResearch()));
		ItemStack input = recipe.getIngredients().get(0).getItems()[0].copyWithCount(1);
		rack.getInventory().setStackInSlot(0, input.copy());
		float efficiency = ToolHelper.getCrafterEfficiency(tool);
		int strokes = (int) Math.ceil(recipe.getTime() / efficiency);
		String what = recipe.getId() + " (time " + recipe.getTime() + ", " + recipe.getTool() + " tier " + recipe.getToolTier()
				+ ", efficiency " + efficiency + ", " + strokes + " strokes)";

		// a tool of another type does nothing
		ItemStack wrong = findOtherTool(recipe.getTool());
		if (!wrong.isEmpty())
		{
			player.setItemInHand(InteractionHand.MAIN_HAND, wrong);
			rack.interact(player, false);
			if (rack.getProgress() != 0F || !ItemStack.isSameItemSameTags(rack.getHung(), input))
				problems.add("a " + ToolHelper.getToolType(wrong) + " changed the work on " + what);
		}

		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		for (int i = 0; i < strokes - 1; i++)
			rack.interact(player, false);
		if (!ItemStack.isSameItemSameTags(rack.getHung(), input))
			problems.add("finished early after " + (strokes - 1) + " strokes: " + what);
		if (!Gt.near(rack.getProgress(), (strokes - 1) * efficiency))
			problems.add("progress " + rack.getProgress() + " after " + (strokes - 1) + " strokes, expected " + (strokes - 1) * efficiency);
		if (player.getMainHandItem().isDamageableItem() && player.getMainHandItem().getDamageValue() != strokes - 1)
			problems.add("tool damage " + player.getMainHandItem().getDamageValue() + " after " + (strokes - 1) + " strokes");

		// save and reload in the middle of the work
		CompoundTag saved = rack.saveWithFullMetadata();
		BlockEntity reloaded = BlockEntity.loadStatic(pos, rack.getBlockState(), saved);
		if (!(reloaded instanceof TanningRackBlockEntity copy) || copy.getProgress() != rack.getProgress()
				|| !ItemStack.isSameItemSameTags(copy.getHung(), rack.getHung()))
			problems.add("progress or hung item lost through save/reload");

		if (strokes > 0)
			rack.interact(player, false);
		ItemStack expected = recipe.getResult();
		if (!ItemStack.isSameItemSameTags(rack.getHung(), expected) || rack.getHung().getCount() != expected.getCount())
			problems.add("after " + strokes + " strokes the rack holds " + rack.getHung() + ", expected " + expected + ": " + what);
	}

	/** The 10 built-in forge fuels load with the values 1.12.2 registered (MineFantasyItems.init, addForgeFuel) */
	@GameTest(template = "empty")
	public static void forgeFuelParity(GameTestHelper helper)
	{
		// item, duration (ticks), temperature, lights, refined
		Object[][] upstream = {
				{"minecraft:coal", 900F, 1500, false, false}, {"minecraft:charcoal", 1200F, 1800, false, false},
				{"minecraft:blaze_powder", 200F, 3000, true, false}, {"minecraft:blaze_rod", 300F, 3000, true, false},
				{"minecraft:fire_charge", 1200F, 3500, true, false}, {"minecraft:lava_bucket", 2400F, 5000, true, false},
				{"minecraft:magma_cream", 2400F, 4000, true, true}, {"minefantasyreforged:coke", 1200F, 2500, false, true},
				{"minefantasyreforged:magma_cream_refined", 2400F, 5000, true, true}, {"minefantasyreforged:coal_dust", 1200F, 180, false, false}};
		List<String> problems = new ArrayList<>();
		for (Object[] row : upstream)
		{
			Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation((String) row[0]));
			SmithingData.ForgeFuel fuel = item == null ? null : SmithingData.getFuel(new ItemStack(item));
			if (fuel == null)
				problems.add(row[0] + ": not a forge fuel");
			else if (fuel.duration() != (Float) row[1] || fuel.temperature() != (Integer) row[2] || fuel.lights() != (Boolean) row[3]
					|| fuel.refined() != (Boolean) row[4])
				problems.add(row[0] + ": " + fuel + ", 1.12.2 " + java.util.Arrays.toString(row));
		}
		Gt.check(helper, "forgeFuelParity", problems, upstream.length + " fuels");
	}

	/**
	 * Heating steps in a lit forge against 1.12.2 modifyItem: cold item becomes hot, rises by
	 * (int) (T / (20 * (1 + count / 16))) per step up to the forge temperature, drops to a lower forge temperature at
	 * once, cools by 10 per step in a cold forge and turns back into the cold item with its count.
	 */
	@GameTest(template = "empty")
	public static void forgeHeatingSteps(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.FORGE_STONE.get().defaultBlockState());
		try
		{
			if (!(helper.getLevel().getBlockEntity(pos) instanceof ForgeBlockEntity forge))
				throw new NoSuchFieldException("no forge block entity at the test position");
			java.lang.reflect.Field temperature = ForgeBlockEntity.class.getDeclaredField("temperature");
			java.lang.reflect.Field lit = ForgeBlockEntity.class.getDeclaredField("lit");
			java.lang.reflect.Method heat = ForgeBlockEntity.class.getDeclaredMethod("heatItem");
			temperature.setAccessible(true);
			lit.setAccessible(true);
			heat.setAccessible(true);
			lit.setBoolean(forge, true);
			for (int[] heatCase : new int[][] {{1500, 1}, {1500, 16}, {777, 40}, {2500, 64}})
			{
				int forgeTemp = heatCase[0];
				int count = heatCase[1];
				ItemStack bar = MaterialHelper.construct(MFRItems.BAR.get(), CustomMaterialRegistry.getMaterial("steel"), count);
				forge.getInventory().setStackInSlot(0, bar);
				temperature.setFloat(forge, forgeTemp);
				heat.invoke(forge);
				ItemStack hot = forge.getInventory().getStackInSlot(0);
				if (!Heatable.isHot(hot) || hot.getCount() != count)
				{
					problems.add("T" + forgeTemp + " x" + count + ": first step gave " + hot);
					continue;
				}
				int expected = Heatable.getTemperature(hot);
				for (int step = 1; step <= 60; step++)
				{
					expected = UpstreamForge.step(expected, forgeTemp, count);
					heat.invoke(forge);
					int actual = Heatable.getTemperature(forge.getInventory().getStackInSlot(0));
					if (actual != expected)
					{
						problems.add("T" + forgeTemp + " x" + count + " step " + step + ": " + actual + ", 1.12.2 " + expected);
						break;
					}
				}
				// forge drops to 600: the item follows at once
				temperature.setFloat(forge, 600F);
				expected = UpstreamForge.step(expected, 600F, count);
				heat.invoke(forge);
				if (Heatable.getTemperature(forge.getInventory().getStackInSlot(0)) != expected)
					problems.add("T" + forgeTemp + " x" + count + " after dropping to 600: " + Heatable.getTemperature(forge.getInventory().getStackInSlot(0)) + ", 1.12.2 " + expected);
			}
			// cold forge: -10 per step, back to a cold bar of the same count
			ItemStack hot = Heatable.createHot(MaterialHelper.construct(MFRItems.BAR.get(), CustomMaterialRegistry.getMaterial("steel"), 5), 35);
			forge.getInventory().setStackInSlot(0, hot);
			temperature.setFloat(forge, 0F);
			int expected = 35;
			for (int step = 1; step <= 4; step++)
			{
				expected = UpstreamForge.step(expected, 0F, 5);
				heat.invoke(forge);
				ItemStack now = forge.getInventory().getStackInSlot(0);
				if (expected > 0 && Heatable.getTemperature(now) != expected)
					problems.add("cooling step " + step + ": " + Heatable.getTemperature(now) + ", 1.12.2 " + expected);
				if (expected <= 0 && (Heatable.isHot(now) || !now.is(MFRItems.BAR.get()) || now.getCount() != 5))
					problems.add("cooled item " + now + ", expected 5 cold steel bars");
			}
		}
		catch (ReflectiveOperationException e)
		{
			problems.add("forge internals changed: " + e);
		}
		finally
		{
			helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		}
		Gt.check(helper, "forgeHeatingSteps", problems, "4 heating cases, temperature drop, cooling");
	}

	/**
	 * Anvil hammer work against 1.12.2 TileEntityAnvil.tryCraft/upset/ruinCraft: a blow adds max(0.2, efficiency)
	 * progress (a right-click blow 0.75 of the efficiency), moves the quality balance by -leftHit / +rightHit (doubled
	 * when the hammer's tier is too low), ruins the work at |balance| >= 1 (one of each ingredient consumed, progress
	 * and balance reset); upsetting knocks back a tenth of the work time and ruins below zero; a non-hammer does
	 * nothing; the work survives save/reload; enough blows produce the result. The 1.12.2 threshold method was never
	 * called, so 10% applies there too (comment in AnvilBlockEntity). The port's 3-tick hit spacing is reset between
	 * blows here because the test runs in a single tick.
	 */
	@GameTest(template = "empty")
	public static void anvilWork(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.ANVIL_IRON.get().defaultBlockState());
		String what = "";
		try
		{
			if (!(helper.getLevel().getBlockEntity(pos) instanceof AnvilBlockEntity anvil))
				throw new NoSuchFieldException("no anvil block entity");
			java.lang.reflect.Field lastHit = AnvilBlockEntity.class.getDeclaredField("lastHit");
			java.lang.reflect.Field leftHit = AnvilBlockEntity.class.getDeclaredField("leftHit");
			java.lang.reflect.Field rightHit = AnvilBlockEntity.class.getDeclaredField("rightHit");
			java.lang.reflect.Field balance = AnvilBlockEntity.class.getDeclaredField("qualityBalance");
			// getProgress() is the fraction shown in the screen; the checks use the raw progress
			java.lang.reflect.Field raw = AnvilBlockEntity.class.getDeclaredField("progress");
			for (java.lang.reflect.Field f : new java.lang.reflect.Field[] {lastHit, leftHit, rightHit, balance, raw})
				f.setAccessible(true);
			AnvilRecipe recipe = null;
			ItemStack hammer = ItemStack.EMPTY;
			for (AnvilRecipe candidate : helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.ANVIL.get()))
			{
				if (candidate.getBenchTier() > anvil.getTier())
					continue;
				ItemStack tool = findTool(candidate.getTool(), candidate.getToolTier(), true);
				// long enough that two blows and an upset don't finish it
				if (tool.isEmpty() || candidate.getTime() <= 4 * Math.max(0.2F, ToolHelper.getCrafterEfficiency(tool))
						|| !fillGrid(anvil, candidate))
					continue;
				if (!candidate.getResearch().isEmpty())
					PlayerData.get(player).addResearch(candidate.getResearch());
				anvil.updateCraftingData();
				if (anvil.canCraft() && anvil.knowsCraft(player))
				{
					recipe = candidate;
					hammer = tool;
					break;
				}
				clearGrid(anvil);
			}
			if (recipe == null)
				throw new NoSuchFieldException("no anvil recipe could be laid out on the test anvil");
			what = recipe.getId() + " (time " + recipe.getTime() + ")";
			float efficiency = ToolHelper.getCrafterEfficiency(hammer);

			// a non-hammer does nothing
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STICK));
			if (anvil.tryCraft(player, false) || raw.getFloat(anvil) != 0F)
				problems.add("a stick worked the anvil");

			player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
			float left = leftHit.getFloat(anvil);
			float right = rightHit.getFloat(anvil);
			lastHit.setLong(anvil, -100L);
			anvil.tryCraft(player, false);
			if (!Gt.near(raw.getFloat(anvil), Math.max(0.2F, efficiency)))
				problems.add("left blow: progress " + raw.getFloat(anvil) + ", 1.12.2 " + Math.max(0.2F, efficiency));
			if (!Gt.near(balance.getFloat(anvil), -left))
				problems.add("left blow: balance " + balance.getFloat(anvil) + ", 1.12.2 " + -left);
			float before = raw.getFloat(anvil);
			lastHit.setLong(anvil, -100L);
			anvil.tryCraft(player, true);
			if (!Gt.near(raw.getFloat(anvil) - before, Math.max(0.2F, efficiency * 0.75F)))
				problems.add("right blow: +" + (raw.getFloat(anvil) - before) + ", 1.12.2 " + Math.max(0.2F, efficiency * 0.75F));
			if (!Gt.near(balance.getFloat(anvil), right - left))
				problems.add("right blow: balance " + balance.getFloat(anvil) + ", 1.12.2 " + (right - left));

			// save/reload in the middle of the work
			CompoundTag saved = anvil.saveWithFullMetadata();
			BlockEntity reloaded = BlockEntity.loadStatic(pos, anvil.getBlockState(), saved);
			if (!(reloaded instanceof AnvilBlockEntity copy) || raw.getFloat(copy) != raw.getFloat(anvil)
					|| copy.getQualityBalance() != anvil.getQualityBalance())
				problems.add("progress or balance lost through save/reload");

			// upset: a tenth of the work time back
			float progress = raw.getFloat(anvil);
			anvil.upset(player);
			float expectedUpset = progress - recipe.getTime() / 10F;
			if (expectedUpset >= 0 && !Gt.near(raw.getFloat(anvil), expectedUpset))
				problems.add("upset: progress " + raw.getFloat(anvil) + ", 1.12.2 " + expectedUpset);

			// ruin: balance pushed past -1 consumes one of each ingredient and resets the work
			int[] counts = new int[AnvilBlockEntity.OUTPUT];
			for (int slot = 0; slot < counts.length; slot++)
				counts[slot] = anvil.getInventory().getStackInSlot(slot).getCount();
			balance.setFloat(anvil, -0.95F);
			lastHit.setLong(anvil, -100L);
			anvil.tryCraft(player, false);
			if (raw.getFloat(anvil) != 0F || anvil.getQualityBalance() != 0F)
				problems.add("ruined work kept progress " + raw.getFloat(anvil) + " / balance " + anvil.getQualityBalance());
			for (int slot = 0; slot < counts.length; slot++)
				if (counts[slot] > 0 && anvil.getInventory().getStackInSlot(slot).getCount() != counts[slot] - 1
						&& anvil.getInventory().getStackInSlot(slot).getCraftingRemainingItem().isEmpty())
					problems.add("ruin: slot " + slot + " holds " + anvil.getInventory().getStackInSlot(slot).getCount() + ", expected " + (counts[slot] - 1));

			// lay the work out again and finish it with left blows (balance kept at 0 so it cannot ruin)
			clearGrid(anvil);
			fillGrid(anvil, recipe);
			anvil.updateCraftingData();
			int blows = (int) Math.ceil(recipe.getTime() / Math.max(0.2F, efficiency));
			for (int i = 0; i < blows; i++)
			{
				balance.setFloat(anvil, 0F);
				lastHit.setLong(anvil, -100L);
				anvil.tryCraft(player, false);
			}
			ItemStack out = Heatable.unwrap(anvil.getInventory().getStackInSlot(AnvilBlockEntity.OUTPUT));
			if (!out.is(recipe.getResult().getItem()))
				problems.add("after " + blows + " blows the output holds " + out + ", expected " + recipe.getResult());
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
		Gt.check(helper, "anvilWork", problems, what);
	}

	/**
	 * Anvil result quality against 1.12.2 (reference/UpstreamAnvil): the final quality balance decides perfect
	 * (quality 200), plain, damaged (durability damage) or inferior (quality from the damage). For each balance the work
	 * is laid out again, set one blow short, and the last left blow lands exactly on the balance under test.
	 */
	@GameTest(template = "empty")
	public static void anvilResultQuality(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.ANVIL_IRON.get().defaultBlockState());
		String what = "";
		try
		{
			if (!(helper.getLevel().getBlockEntity(pos) instanceof AnvilBlockEntity anvil))
				throw new NoSuchFieldException("no anvil block entity");
			java.lang.reflect.Field lastHit = AnvilBlockEntity.class.getDeclaredField("lastHit");
			java.lang.reflect.Field leftHit = AnvilBlockEntity.class.getDeclaredField("leftHit");
			java.lang.reflect.Field balance = AnvilBlockEntity.class.getDeclaredField("qualityBalance");
			java.lang.reflect.Field progress = AnvilBlockEntity.class.getDeclaredField("progress");
			for (java.lang.reflect.Field f : new java.lang.reflect.Field[] {lastHit, leftHit, balance, progress})
				f.setAccessible(true);
			AnvilRecipe recipe = null;
			ItemStack hammer = ItemStack.EMPTY;
			for (AnvilRecipe candidate : helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.ANVIL.get()))
			{
				ItemStack result = candidate.getResult();
				if (candidate.getBenchTier() > anvil.getTier() || result.getMaxStackSize() != 1 || !result.isDamageableItem()
						|| !result.isEnchantable())
					continue;
				ItemStack tool = findTool(candidate.getTool(), candidate.getToolTier(), true);
				if (tool.isEmpty() || !fillGrid(anvil, candidate))
					continue;
				if (!candidate.getResearch().isEmpty())
					PlayerData.get(player).addResearch(candidate.getResearch());
				anvil.updateCraftingData();
				if (anvil.canCraft() && anvil.knowsCraft(player))
				{
					recipe = candidate;
					hammer = tool;
					break;
				}
				clearGrid(anvil);
			}
			if (recipe == null)
				throw new NoSuchFieldException("no anvil recipe for a damageable, enchantable tool could be laid out");
			what = recipe.getId().toString();
			player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
			for (float target : new float[] {0.02F, 0.05F, 0.12F, 0.30F, 0.55F, 0.80F, 0.95F})
			{
				clearGrid(anvil);
				fillGrid(anvil, recipe);
				anvil.updateCraftingData();
				progress.setFloat(anvil, recipe.getTime() - 0.1F);
				// a left blow subtracts leftHit: start at target + leftHit to end on +target. The model gets the balance the
				// anvil really ends on, (target + leftHit) - leftHit in float, not the decimal target
				float left = leftHit.getFloat(anvil);
				balance.setFloat(anvil, target + left);
				float finalBalance = (target + left) - left;
				lastHit.setLong(anvil, -100L);
				player.getMainHandItem().setDamageValue(0);
				anvil.tryCraft(player, false);
				ItemStack out = Heatable.unwrap(anvil.getInventory().getStackInSlot(AnvilBlockEntity.OUTPUT));
				if (out.isEmpty())
				{
					problems.add("balance " + target + ": no result");
					continue;
				}
				float expectedQuality = minefantasy.mfr.gametest.reference.UpstreamAnvil.quality(finalBalance);
				float quality = minefantasy.mfr.tool.ToolHelper.getQuality(out);
				boolean qualitySet = out.hasTag() && out.getTag().contains(ToolHelper.QUALITY_TAG);
				if (expectedQuality >= 0F && !Gt.near(quality, expectedQuality))
					problems.add("balance " + target + ": quality " + quality + ", 1.12.2 " + expectedQuality);
				int expectedDamage = minefantasy.mfr.gametest.reference.UpstreamAnvil.perfect(finalBalance) ? 0
						: (int) (minefantasy.mfr.gametest.reference.UpstreamAnvil.damage(finalBalance) * out.getMaxDamage());
				if (out.getDamageValue() != expectedDamage)
					problems.add("balance " + target + ": durability damage " + out.getDamageValue() + ", 1.12.2 " + expectedDamage);
				boolean inferior = out.hasTag() && out.getTag().getBoolean(ToolHelper.INFERIOR_TAG);
				boolean expectedInferior = !minefantasy.mfr.gametest.reference.UpstreamAnvil.perfect(finalBalance)
						&& minefantasy.mfr.gametest.reference.UpstreamAnvil.damage(finalBalance) > 0.5F;
				if (inferior != expectedInferior)
					problems.add("balance " + target + ": inferior " + inferior + ", 1.12.2 " + expectedInferior);
				if (expectedQuality < 0F && qualitySet && Gt.near(quality, 200F))
					problems.add("balance " + target + ": marked superior");
				anvil.getInventory().setStackInSlot(AnvilBlockEntity.OUTPUT, ItemStack.EMPTY);
			}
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
		Gt.check(helper, "anvilResultQuality", problems, what + ", 7 final balances");
	}

	/** Lays a shaped recipe's first matching items into the anvil grid, top-left aligned; false if it can't */
	private static boolean fillGrid(AnvilBlockEntity anvil, AnvilRecipe recipe)
	{
		if (recipe.isCustomMaterial() || recipe.getWidth() > AnvilBlockEntity.WIDTH || recipe.getHeight() > AnvilBlockEntity.HEIGHT
				|| recipe.getIngredients().size() != recipe.getWidth() * recipe.getHeight())
			return false;
		for (int y = 0; y < recipe.getHeight(); y++)
			for (int x = 0; x < recipe.getWidth(); x++)
			{
				var ingredient = recipe.getIngredients().get(y * recipe.getWidth() + x);
				ItemStack[] items = ingredient.getItems();
				if (ingredient.isEmpty())
					continue;
				if (items.length == 0)
					return false;
				// heatable inputs must be hot and workable on the anvil (1.12.2 checkMatch): halfway between the two limits
				ItemStack input = items[0].copyWithCount(1);
				if (Heatable.canHeat(input))
				{
					Heatable.Stats stats = Heatable.getStats(input);
					if (stats == null)
						return false;
					input = Heatable.createHot(input, (stats.workable() + stats.unstable()) / 2);
				}
				anvil.getInventory().setStackInSlot(y * AnvilBlockEntity.WIDTH + x, input);
			}
		return true;
	}

	private static void clearGrid(AnvilBlockEntity anvil)
	{
		for (int slot = 0; slot <= AnvilBlockEntity.OUTPUT; slot++)
			anvil.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
	}

	/** A MineFantasy tool of the type, made of steel when it takes a material; tier at least (or below) the value */
	private static ItemStack findTool(minefantasy.mfr.tool.Tool type, int tier, boolean atLeast)
	{
		for (Item item : ForgeRegistries.ITEMS)
		{
			if (!(item instanceof IToolMFR))
				continue;
			ItemStack stack = item instanceof IMaterialItem ? MaterialHelper.construct(item, "steel") : new ItemStack(item);
			if (ToolHelper.getToolType(stack) == type && ToolHelper.getCrafterEfficiency(stack) > 0F
					&& (atLeast ? ToolHelper.getCrafterTier(stack) >= tier : ToolHelper.getCrafterTier(stack) < tier))
				return stack;
		}
		return ItemStack.EMPTY;
	}

	private static ItemStack findOtherTool(minefantasy.mfr.tool.Tool type)
	{
		for (Item item : ForgeRegistries.ITEMS)
		{
			if (!(item instanceof IToolMFR))
				continue;
			ItemStack stack = item instanceof IMaterialItem ? MaterialHelper.construct(item, "steel") : new ItemStack(item);
			minefantasy.mfr.tool.Tool other = ToolHelper.getToolType(stack);
			if (other != type && other != minefantasy.mfr.tool.Tool.OTHER && other != minefantasy.mfr.tool.Tool.HANDS)
				return stack;
		}
		return ItemStack.EMPTY;
	}
}
