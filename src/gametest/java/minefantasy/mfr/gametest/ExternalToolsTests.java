/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.recipe.CarpenterRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * R3-01 data maps (D-R4-02 schema, D-R4-09 resolution) with the fixtures in data/mfr_gametest/minefantasyreforged:
 * gt_exact_oak_log (knife 0 1.25), gt_tag_logs (#minecraft:logs: saw 1 2.0), z_tag_logs_that_burn
 * (#minecraft:logs_that_burn: spanner 3 4.0), a_blaze_rod (hammer 1 1.0) and z_blaze_rod (mallet 2 3.0),
 * gt_missing_and_invalid (absent mod, absent item, feather: brush 0 0.5), gt_echo_shard_hammer (hammer 2 3.0, for the
 * carpenter: MineFantasy has no mallet carpenter recipes), and malformed files (unknown tool, negative
 * efficiency, not an object, all-zero ratio) that must be skipped; damage_ratios gt_snowball_entity, gt_tag_entities
 * (#minecraft:arrows) and gt_endermite (creature).
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExternalToolsTests {

	private ExternalToolsTests() {}

	/** Exact beats tag; equal precedence goes to the file id that sorts last; absent mods and bad files are skipped */
	@GameTest(template = "empty")
	public static void crafterToolResolution(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		expect(problems, Items.OAK_LOG, Tool.KNIFE, 0, 1.25F, "exact id beats the #logs and #logs_that_burn tags");
		expect(problems, Items.BIRCH_LOG, Tool.SPANNER, 3, 4.0F, "two tags of equal precedence: z_tag_logs_that_burn sorts last");
		expect(problems, Items.CRIMSON_STEM, Tool.SAW, 1, 2.0F, "only #minecraft:logs covers it");
		expect(problems, Items.BLAZE_ROD, Tool.MALLET, 2, 3.0F, "two exact files: z_blaze_rod sorts last");
		expect(problems, Items.FEATHER, Tool.BRUSH, 0, 0.5F, "absent mod and absent item skipped, the rest of the file kept");
		for (Item skipped : new Item[] {Items.BONE, Items.ARROW, Items.STRING})
			if (ToolHelper.getToolType(new ItemStack(skipped)) != Tool.OTHER)
				problems.add(skipped + " comes from a malformed file and must stay unmapped, is " + ToolHelper.getToolType(new ItemStack(skipped)));
		// MineFantasy's own tools keep their properties
		for (Item item : net.minecraftforge.registries.ForgeRegistries.ITEMS)
			if (item instanceof minefantasy.mfr.tool.IToolMFR tool)
			{
				ItemStack stack = new ItemStack(item);
				if (ToolHelper.getToolType(stack) != tool.getToolType(stack))
					problems.add(item + ": a MineFantasy tool changed type");
			}
		Gt.check(helper, "crafterToolResolution", problems, "exact, tags, equal-precedence ties, skipped files");
	}

	/** Item and entity damage types, including an entity tag, a projectile hit, and a file with only zeros skipped */
	@GameTest(template = "empty")
	public static void damageRatioResolution(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerPlayer thrower = Gt.serverPlayer(helper);
		Snowball snowball = new Snowball(helper.getLevel(), thrower);
		float[] direct = minefantasy.mfr.tool.ExternalTools.ratio(snowball);
		if (direct == null || !Arrays.equals(direct, new float[] {0F, 1F, 0F}))
			problems.add("snowball entity ratio " + Arrays.toString(direct) + ", fixture 0/1/0");
		float[] viaSource = ArmourCalculator.getRatio(helper.getLevel().damageSources().thrown(snowball, thrower));
		if (viaSource == null || !Arrays.equals(viaSource, new float[] {0F, 1F, 0F}))
			problems.add("snowball hit ratio " + Arrays.toString(viaSource) + ", fixture 0/1/0");
		var arrow = EntityType.ARROW.create(helper.getLevel());
		float[] tagged = arrow == null ? null : minefantasy.mfr.tool.ExternalTools.ratio(arrow);
		if (tagged == null || !Arrays.equals(tagged, new float[] {0F, 1F, 4F}))
			problems.add("arrow (#minecraft:arrows) ratio " + Arrays.toString(tagged) + ", fixture 0/1/4");
		var endermite = EntityType.ENDERMITE.create(helper.getLevel());
		float[] creature = endermite == null ? null : ArmourCalculator.getRatio(helper.getLevel().damageSources().mobAttack(endermite));
		if (creature == null || !Arrays.equals(creature, new float[] {3F, 0F, 1F}))
			problems.add("unarmed endermite attack ratio " + Arrays.toString(creature) + ", fixture 3/0/1");
		if (endermite != null)
		{
			endermite.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
			float[] armed = ArmourCalculator.getRatio(helper.getLevel().damageSources().mobAttack(endermite));
			if (Arrays.equals(armed, new float[] {3F, 0F, 1F}))
				problems.add("an armed creature must use its weapon's ratio, not the creature's");
			endermite.discard();
		}
		if (ArmourCalculator.getRatioForWeapon(null, new ItemStack(Items.CARROT)) != null)
			problems.add("carrot comes from an all-zero file and must stay unmapped");
		Gt.remove(thrower);
		Gt.check(helper, "damageRatioResolution", problems, "entity id, entity tag, projectile hit, unarmed and armed creature, all-zero file skipped");
	}

	/** A mapped external item works a carpenter recipe that needs its tool type, with its efficiency */
	@GameTest(template = "empty")
	public static void externalToolAtWorkstation(GameTestHelper helper)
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
			java.lang.reflect.Field lastHit = CarpenterBlockEntity.class.getDeclaredField("lastHit");
			java.lang.reflect.Field raw = CarpenterBlockEntity.class.getDeclaredField("progress");
			java.lang.reflect.Field craftField = CarpenterBlockEntity.class.getDeclaredField("craft");
			lastHit.setAccessible(true);
			raw.setAccessible(true);
			craftField.setAccessible(true);
			ItemStack shard = new ItemStack(Items.ECHO_SHARD);   // gt_echo_shard_hammer: hammer, tier 2, efficiency 3.0
			CarpenterRecipe recipe = null;
			// recipes without research first (a pre-unlocked entry counts only once its parent is known, so adding the
			// entry alone isn't always enough); the research is checked below either way
			List<CarpenterRecipe> candidates = new ArrayList<>(helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.CARPENTER.get()));
			candidates.sort((a, b) -> Boolean.compare(!a.getResearch().isEmpty(), !b.getResearch().isEmpty()));
			for (CarpenterRecipe candidate : candidates)
			{
				if (candidate.getTool() != Tool.HAMMER || candidate.getToolTier() > 2 || candidate.getBenchTier() > CarpenterBlockEntity.TIER
						|| candidate.getTime() <= 6F)
					continue;
				if (StationTestsAccess.fill(bench, candidate))
				{
					bench.updateCraftingData();
					// the bench matches the first recipe that fits the grid: it must be this one, with a hammer, and
					// need more than one stroke (craft time, possibly scaled by the material, above the efficiency 3)
					minefantasy.mfr.recipe.GridRecipe.Craft craft = (minefantasy.mfr.recipe.GridRecipe.Craft) craftField.get(bench);
					if (craft != null && !craft.research().isEmpty())
						minefantasy.mfr.knowledge.PlayerData.get(player).addResearch(craft.research());
					if (bench.canCraft() && craft != null && craft.recipe() == candidate && craft.time() > 6 && craft.toolTier() <= 2
							&& bench.knowsCraft(player))
					{
						recipe = candidate;
						break;
					}
				}
				StationTestsAccess.clear(bench);
			}
			if (recipe == null)
				throw new NoSuchFieldException("no carpenter recipe for a hammer of tier 2 or less could be laid out");
			what = recipe.getId().toString();
			String research = ((minefantasy.mfr.recipe.GridRecipe.Craft) craftField.get(bench)).research();
			if (!research.isEmpty())
				minefantasy.mfr.knowledge.PlayerData.get(player).addResearch(research);
			player.setItemInHand(InteractionHand.MAIN_HAND, shard);
			if (!bench.knowsCraft(player))
				problems.add("test setup: the player does not know the research \"" + research + "\" of " + what);
			lastHit.setLong(bench, -100L);
			bench.tryCraft(player);
			if (!Gt.near(raw.getFloat(bench), 3.0F))
				problems.add("an echo shard mapped as hammer (efficiency 3.0) added " + raw.getFloat(bench) + " progress on " + what
						+ " (tool type " + ToolHelper.getToolType(shard) + ", output " + bench.getInventory().getStackInSlot(CarpenterBlockEntity.OUTPUT) + ")");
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
		Gt.check(helper, "externalToolAtWorkstation", problems, what);
	}

	/** /reload rebuilds the tool maps, the R5-01 data maps and the material table (MFR-025) with identical results */
	@GameTest(template = "empty", timeoutTicks = 600)
	public static void dataStableAcrossReload(GameTestHelper helper)
	{
		var server = helper.getLevel().getServer();
		String before = snapshot();
		CompletableFuture<Void> reload = server.reloadResources(server.getPackRepository().getSelectedIds());
		waitFor(helper, reload, 0, before);
	}

	private static void waitFor(GameTestHelper helper, CompletableFuture<Void> reload, int waited, String before)
	{
		if (!reload.isDone() && waited < 500)
		{
			helper.runAfterDelay(5, () -> waitFor(helper, reload, waited + 5, before));
			return;
		}
		List<String> problems = new ArrayList<>();
		if (!reload.isDone())
			problems.add("reload did not finish within 500 ticks");
		else if (reload.isCompletedExceptionally())
			problems.add("reload failed");
		else if (!snapshot().equals(before))
			problems.add("results differ after /reload: before " + before + ", after " + snapshot());
		Gt.check(helper, "dataStableAcrossReload", problems, "identical after a reload: " + before);
	}

	private static String snapshot()
	{
		StringBuilder out = new StringBuilder();
		for (Item item : new Item[] {Items.OAK_LOG, Items.BIRCH_LOG, Items.CRIMSON_STEM, Items.BLAZE_ROD, Items.FEATHER, Items.BONE, Items.DEBUG_STICK})
		{
			ItemStack stack = new ItemStack(item);
			out.append(item).append('=').append(ToolHelper.getToolType(stack)).append('/').append(ToolHelper.getCrafterTier(stack)).append('/')
					.append(ToolHelper.getCrafterEfficiency(stack)).append(' ');
		}
		out.append("debug_stick ratio ").append(Arrays.toString(ArmourCalculator.getRatioForWeapon(null, new ItemStack(Items.DEBUG_STICK))));
		// R5-01 data maps
		out.append(" armour ").append(minefantasy.mfr.armour.ArmourWeights.get(new ItemStack(Items.IRON_HORSE_ARMOR)))
				.append(minefantasy.mfr.armour.ArmourWeights.get(new ItemStack(Items.TURTLE_HELMET)));
		out.append(" fuels ").append(minefantasy.mfr.heating.SmithingData.getFuels().size()).append(' ')
				.append(java.util.Optional.ofNullable(minefantasy.mfr.heating.SmithingData.getFuel(new ItemStack(Items.DRIED_KELP)))
						.map(f -> f.duration() + "/" + f.temperature()).orElse("none"));
		out.append(" heatables ").append(minefantasy.mfr.heating.SmithingData.getHeatables().size())
				.append(" carbon ").append(minefantasy.mfr.heating.SmithingData.getCarbon().size())
				.append(" blast ").append(minefantasy.mfr.heating.SmithingData.getBlastFuels().size());
		out.append(" drops ").append(minefantasy.mfr.tool.RandomDrops.getEntries().stream().map(e -> e.drop().getItem() + "@" + e.chance()).toList());
		out.append(" materials ");
		for (minefantasy.mfr.material.CustomMaterial material : minefantasy.mfr.material.CustomMaterialRegistry.getValues())
			out.append(MaterialSyncTests.describe(material)).append(';');
		return out.toString();
	}

	private static void expect(List<String> problems, Item item, Tool tool, int tier, float efficiency, String why)
	{
		ItemStack stack = new ItemStack(item);
		Tool actualTool = ToolHelper.getToolType(stack);
		int actualTier = ToolHelper.getCrafterTier(stack);
		float actualEfficiency = ToolHelper.getCrafterEfficiency(stack);
		if (actualTool != tool || actualTier != tier || !Gt.near(actualEfficiency, efficiency))
			problems.add(item + ": " + actualTool + "/" + actualTier + "/" + actualEfficiency + ", expected " + tool + "/" + tier + "/" + efficiency + " (" + why + ")");
	}

	/** Grid helpers shared with StationTests */
	static final class StationTestsAccess {
		static boolean fill(CarpenterBlockEntity bench, CarpenterRecipe recipe)
		{
			return StationTests.fillGrid(bench.getInventory(), CarpenterBlockEntity.WIDTH, CarpenterBlockEntity.HEIGHT, recipe);
		}

		static void clear(CarpenterBlockEntity bench)
		{
			StationTests.clearGrid(bench.getInventory(), CarpenterBlockEntity.OUTPUT);
		}
	}
}
