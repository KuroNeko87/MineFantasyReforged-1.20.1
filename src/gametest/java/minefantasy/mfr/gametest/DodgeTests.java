/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.armour.ArmourDesign;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.gametest.reference.UpstreamDodge;
import minefantasy.mfr.init.MFREntities;
import minefantasy.mfr.network.DodgePacket;
import minefantasy.mfr.stamina.Stamina;
import minefantasy.mfr.stamina.StaminaEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * R4-04: the dodge stamina cost, against the 1.12.2 calculation (UpstreamDodge: CombatMechanics.initDodge +
 * ArmourCalculator.getTotalBulk + ItemWeaponMFR.tryPerformAbility + StaminaBar.isStaminaAvailable). Expected values
 * come from 1.12.2's integer arithmetic in its order (round the base, add the shield, multiply and round again, then
 * the decay modifiers), never from rounding the port's result. All tests here wait for R5.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DodgeTests {

	private static final int[] DIRECTIONS = {0, 1, -1};
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final int SETTLE = 3;

	private DodgeTests() {}

	/**
	 * Armour combinations (pieces of light / medium / heavy, from no armour to bulk above 1) x the three directions x
	 * shield or not x cost multipliers 1.0, 1.5 and 0.7 (fractional intermediates), plus riding a cogwork suit.
	 */
	@GameTest(template = "empty", timeoutTicks = 200, required = false)
	public static void r5_dodgeCostMatrix(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		int[][] combos = {{0, 0, 0}, {4, 0, 0}, {0, 1, 0}, {0, 2, 0}, {0, 3, 0}, {0, 4, 0}, {0, 0, 1}, {0, 0, 2},
				{1, 1, 0}, {2, 1, 1}, {0, 2, 1}, {1, 0, 2}, {0, 1, 2}, {0, 0, 3}, {0, 0, 4}};
		double oldModifier = MFRConfig.STAMINA_DODGE_COST.get();
		int cases = 0;
		try
		{
			for (int[] combo : combos)
			{
				if (!dress(player, combo[0], combo[1], combo[2]))
				{
					problems.add("no armour for light/medium/heavy " + combo[0] + "/" + combo[1] + "/" + combo[2]);
					continue;
				}
				float bulk = UpstreamDodge.totalBulk(false, combo[1], combo[2]);
				if (!Gt.near(ArmourCalculator.getBulk(player), bulk))
					problems.add("bulk " + ArmourCalculator.getBulk(player) + " for " + label(combo) + ", 1.12.2 " + bulk);
				if (StaminaEvents.canDodge(player) != UpstreamDodge.canDodge(bulk))
					problems.add("can dodge " + StaminaEvents.canDodge(player) + " for " + label(combo) + ", 1.12.2 " + UpstreamDodge.canDodge(bulk));
				for (boolean shield : new boolean[] {false, true})
				{
					player.setItemSlot(EquipmentSlot.OFFHAND, shield ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
					for (double modifier : new double[] {1.0, 1.5, 0.7})
					{
						MFRConfig.STAMINA_DODGE_COST.set(modifier);
						for (int direction : DIRECTIONS)
						{
							cases++;
							float expected = UpstreamDodge.cost(bulk, shield, (int) MFRConfig.getF(MFRConfig.STAMINA_DODGE_SHIELD_COST),
									(float) modifier, direction);
							float actual = StaminaEvents.getDodgeCost(player, direction);
							if (!Gt.near(actual, expected))
								problems.add(label(combo) + (shield ? " +shield" : "") + " x" + modifier + " dir " + direction
										+ ": " + actual + ", 1.12.2 " + expected);
						}
					}
				}
			}
			MFRConfig.STAMINA_DODGE_COST.set(oldModifier);
			// riding a cogwork suit: 1.12.2 counts bulk 5, so no dodge
			undress(player);
			player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
			Entity suit = MFREntities.COGWORK.get().create(helper.getLevel());
			if (suit == null)
				problems.add("could not create a cogwork suit");
			else
			{
				suit.moveTo(player.getX(), player.getY(), player.getZ());
				helper.getLevel().addFreshEntity(suit);
				player.startRiding(suit, true);
				if (StaminaEvents.canDodge(player))
					problems.add("can dodge while riding a cogwork suit; 1.12.2 bulk 5 forbids it");
				player.stopRiding();
				suit.discard();
			}
		}
		finally
		{
			MFRConfig.STAMINA_DODGE_COST.set(oldModifier);
			Gt.remove(player);
		}
		Gt.pending(helper, "R4-04 dodge-cost-matrix (" + cases + " cases)", problems);
	}

	/** Stamina exactly equal to the cost is enough (1.12.2: value >= cost); a hair less refuses and charges nothing */
	@GameTest(template = "empty", required = false)
	public static void r5_dodgeExactStamina(GameTestHelper helper)
	{
		ServerPlayer enough = Gt.serverPlayer(helper);
		ServerPlayer short_ = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		float[] costs = new float[2];
		ServerPlayer[] players = {enough, short_};
		for (int i = 0; i < 2; i++)
		{
			dress(players[i], 0, 1, 0);
			costs[i] = expectedCharge(players[i], 0);
			Stamina.setValue(players[i], i == 0 ? costs[i] : costs[i] - 0.01F);
		}
		Gt.receiveOffThread(enough, new DodgePacket(0));
		Gt.receiveOffThread(short_, new DodgePacket(0));
		helper.runAfterDelay(SETTLE, () -> {
			if (Stamina.getValue(enough) > 0.0001F)
				problems.add("with exactly " + costs[0] + " stamina the dodge left " + Stamina.getValue(enough) + " (expected 0)");
			if (!Gt.near(Stamina.getValue(short_), costs[1] - 0.01F))
				problems.add("with " + (costs[1] - 0.01F) + " stamina (cost " + costs[1] + ") the dodge charged " + (costs[1] - 0.01F - Stamina.getValue(short_)));
			Gt.remove(enough);
			Gt.remove(short_);
			Gt.pending(helper, "R4-04 dodge-exact-stamina", problems);
		});
	}

	/** Repeated sideways dodges in one medium piece: 1.12.2 charges (int) 12.5 = 12 base each until stamina runs short */
	@GameTest(template = "empty", required = false)
	public static void r5_dodgeRepeatedFractional(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		dress(player, 0, 1, 0);
		Stamina.refill(player);
		float start = Stamina.getValue(player);
		float cost = expectedCharge(player, 1);
		int requests = (int) (start / cost) + 3;
		for (int i = 0; i < requests; i++)
			Gt.receiveOffThread(player, new DodgePacket(1));
		float expected = start;
		while (expected >= cost)
			expected -= cost;
		float expectedFinal = expected;
		helper.runAfterDelay(SETTLE, () -> {
			if (Math.abs(Stamina.getValue(player) - expectedFinal) > 0.01F)
				problems.add(requests + " dodges from " + start + " left " + Stamina.getValue(player) + ", 1.12.2 " + expectedFinal + " (" + cost + " each)");
			Gt.remove(player);
			Gt.pending(helper, "R4-04 dodge-repeated", problems);
		});
	}

	/** What 1.12.2 would take for this dodge: the integer base cost times the decay modifiers */
	private static float expectedCharge(ServerPlayer player, int direction)
	{
		float bulk = ArmourCalculator.getBulk(player);
		boolean shield = player.getOffhandItem().is(Items.SHIELD);
		return UpstreamDodge.cost(bulk, shield, (int) MFRConfig.getF(MFRConfig.STAMINA_DODGE_SHIELD_COST),
				MFRConfig.getF(MFRConfig.STAMINA_DODGE_COST), direction) * Stamina.getDecayModifier(player, true, true);
	}

	private static String label(int[] combo)
	{
		return "L" + combo[0] + "/M" + combo[1] + "/H" + combo[2];
	}

	private static void undress(ServerPlayer player)
	{
		for (EquipmentSlot slot : SLOTS)
			player.setItemSlot(slot, ItemStack.EMPTY);
	}

	/** Puts on light, then medium, then heavy pieces in the four armour slots (light = vanilla leather, medium = iron) */
	private static boolean dress(ServerPlayer player, int light, int medium, int heavy)
	{
		undress(player);
		int slot = 0;
		for (int[] group : new int[][] {{light, 0}, {medium, 1}, {heavy, 2}})
			for (int i = 0; i < group[0]; i++, slot++)
			{
				Item item = armour(SLOTS[slot], ArmourDesign.WeightClass.values()[group[1]]);
				if (item == null)
					return false;
				player.setItemSlot(SLOTS[slot], new ItemStack(item));
			}
		return true;
	}

	private static Item armour(EquipmentSlot slot, ArmourDesign.WeightClass weightClass)
	{
		Item preferred = switch (weightClass)
		{
			case LIGHT -> switch (slot) { case HEAD -> Items.LEATHER_HELMET; case CHEST -> Items.LEATHER_CHESTPLATE; case LEGS -> Items.LEATHER_LEGGINGS; default -> Items.LEATHER_BOOTS; };
			case MEDIUM -> switch (slot) { case HEAD -> Items.IRON_HELMET; case CHEST -> Items.IRON_CHESTPLATE; case LEGS -> Items.IRON_LEGGINGS; default -> Items.IRON_BOOTS; };
			default -> null;
		};
		if (preferred != null && ArmourCalculator.getWeightClass(new ItemStack(preferred)) == weightClass)
			return preferred;
		for (Item item : ForgeRegistries.ITEMS)
			if (item instanceof ArmorItem armour && armour.getEquipmentSlot() == slot
					&& ArmourCalculator.getWeightClass(new ItemStack(item)) == weightClass)
				return item;
		return null;
	}
}
