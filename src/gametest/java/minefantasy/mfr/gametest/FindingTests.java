/*=============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.armour.ArmourWeights;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.recipe.SalvageRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Regression tests for the R3 findings (docs/audits/R3_AUDIT.md), written before their R5 fixes. Each is optional and
 * expected to fail ("R5-PENDING") until its fix lands; then it passes and becomes required.
 * The R3-01 fixtures are in src/gametest/resources/data/mfr_gametest (development builds only); they map the
 * creative-only debug stick so normal play in a development client is unaffected.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public class FindingTests {

	/** R3-01: data map crafter_tools (fixture gt_debug_stick: needle, tier 2, efficiency 1.5; 1.12.2 Item_Registry "Crafter Registry") */
	@GameTest(template = "empty")
	public static void externalCrafterTool(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ItemStack stick = new ItemStack(Items.DEBUG_STICK);
		if (ToolHelper.getToolType(stick) != Tool.NEEDLE)
			problems.add("debug stick tool type " + ToolHelper.getToolType(stick) + ", fixture says needle");
		if (ToolHelper.getCrafterTier(stick) != 2)
			problems.add("debug stick tier " + ToolHelper.getCrafterTier(stick) + ", fixture says 2");
		if (!Gt.near(ToolHelper.getCrafterEfficiency(stick), 1.5F))
			problems.add("debug stick efficiency " + ToolHelper.getCrafterEfficiency(stick) + ", fixture says 1.5");
		if (ToolHelper.getToolType(new ItemStack(Items.STICK)) != Tool.OTHER)
			problems.add("an unmapped item must stay OTHER");
		Gt.check(helper, "R3-01 crafter_tools", problems, "fixed in R5");
	}

	/** R3-01: data map damage_ratios (fixture gt_debug_stick: cutting 1, blunt 2, piercing 3; 1.12.2 "Custom Damage Ratios") */
	@GameTest(template = "empty")
	public static void externalDamageRatio(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		float[] ratio = ArmourCalculator.getRatioForWeapon(null, new ItemStack(Items.DEBUG_STICK));
		float[] expected = new float[3];
		expected[ArmourCalculator.CUTTING] = 1F;
		expected[ArmourCalculator.BLUNT] = 2F;
		expected[ArmourCalculator.PIERCING] = 3F;
		if (ratio == null || ratio.length != 3 || !Gt.near(ratio[0], expected[0]) || !Gt.near(ratio[1], expected[1]) || !Gt.near(ratio[2], expected[2]))
			problems.add("debug stick ratio " + Arrays.toString(ratio) + ", fixture says " + Arrays.toString(expected));
		Gt.check(helper, "R3-01 damage_ratios", problems, "fixed in R5");
	}

	/** R3-02: flint and steel can be salvaged; by default (vanilla recipe removed) into what the anvil recipe used: 2 steel bars, coal, flint */
	@GameTest(template = "empty")
	public static void flintAndSteelSalvage(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ItemStack input = new ItemStack(Items.FLINT_AND_STEEL);
		SalvageRecipe found = null;
		for (SalvageRecipe recipe : helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.SALVAGE.get()))
			if (recipe.matches(input))
				found = recipe;
		if (found == null)
			problems.add("no salvage recipe for minecraft:flint_and_steel");
		else
		{
			int bars = 0;
			boolean coal = false, flint = false;
			ResourceLocation barId = new ResourceLocation(MineFantasyReforged.MOD_ID, "bar");
			for (SalvageRecipe.Output out : found.getOutputs())
			{
				ResourceLocation id = ForgeRegistries.ITEMS.getKey(out.stack().getItem());
				if (barId.equals(id))
					bars += out.stack().getCount();
				coal |= out.stack().is(Items.COAL);
				flint |= out.stack().is(Items.FLINT);
			}
			if (bars != 2 || !coal || !flint)
				problems.add("outputs " + found.getOutputs() + ", expected 2 steel bars, coal and flint");
		}
		Gt.check(helper, "R3-02", problems, "fixed in R5");
	}

	/** R3-03: armour weights reach clients (sent on datapack sync, like the smithing data) */
	@GameTest(template = "empty")
	public static void armourWeightsSynced(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		boolean listens = false;
		for (Method method : ArmourWeights.class.getDeclaredMethods())
			if (method.getParameterCount() == 1 && method.getParameterTypes()[0] == OnDatapackSyncEvent.class)
				listens = true;
		if (!listens)
			problems.add("ArmourWeights has no OnDatapackSyncEvent handler");
		// the packet carries every field unchanged (the harness checks a real client after joining and after /reload)
		java.util.Map<net.minecraft.world.item.Item, ArmourWeights.Entry> sent = new java.util.LinkedHashMap<>();
		sent.put(Items.TURTLE_HELMET, new ArmourWeights.Entry(2.5F, minefantasy.mfr.armour.ArmourDesign.WeightClass.HEAVY, true));
		sent.put(Items.LEATHER_BOOTS, new ArmourWeights.Entry(0.25F, minefantasy.mfr.armour.ArmourDesign.WeightClass.LIGHT, false));
		io.netty.buffer.ByteBuf raw = io.netty.buffer.Unpooled.buffer();
		try
		{
			net.minecraft.network.FriendlyByteBuf buf = new net.minecraft.network.FriendlyByteBuf(raw);
			new ArmourWeights.SyncPacket(sent).encode(buf);
			ArmourWeights.SyncPacket received = ArmourWeights.SyncPacket.decode(buf);
			if (!received.weights().equals(sent))
				problems.add("sync packet round trip changed the entries: " + received.weights() + " vs " + sent);
			if (buf.readableBytes() != 0)
				problems.add(buf.readableBytes() + " unread byte(s) after decoding");
		}
		finally
		{
			raw.release();
		}
		if (Gt.indexOf(new ArmourWeights.SyncPacket(java.util.Map.of()), net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT) < 0)
			problems.add("ArmourWeights.SyncPacket is not registered as a server-to-client message");
		Gt.check(helper, "armourWeightsSynced", problems, "handler, registration and round trip");
	}
}
