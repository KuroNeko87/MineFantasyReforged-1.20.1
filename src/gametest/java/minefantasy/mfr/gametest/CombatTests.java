/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.tool.CrafterToolItem;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import minefantasy.mfr.weapon.WeaponItem;
import minefantasy.mfr.weapon.WeaponType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Damage types (cutting, blunt, piercing) of weapons and crafting tools against 1.12.2: ItemWeaponMFR's ratio
 * arrays (slashing 1/0/0, crushing 0/1/0, hacking 4/1/0, heavy hacking 3/1/0, piercing 0/0/1, heavy piercing 0/1/9,
 * heavy slashing 9/1/0) as each weapon class returns them from getWeaponRatio, and ItemHammer 0/1/0, ItemSaw 1/0/0.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CombatTests {

	private CombatTests() {}

	/**
	 * Armour damage reduction by damage type against 1.12.2 ItemArmourBaseMFR.getProperties for physical blows:
	 * AC = protection × getArmourValueMod (inferior 0.8 / superior 1.2; below 80% durability × max(0.1, cond / 0.8)),
	 * × (Σ ratio·trait / Σ ratio) with advanced damage types, × (1 + penetration); share = min(0.99, 1 - 1 / (AC + 1)) ×
	 * piece size. Checked on a plate piece against a sword, a mace and a spear blow, plain, inferior, superior, half worn.
	 */
	@GameTest(template = "empty")
	public static void armourReductionByType(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		net.minecraft.server.level.ServerPlayer wearer = Gt.serverPlayer(helper);
		net.minecraft.server.level.ServerPlayer attacker = Gt.serverPlayer(helper);
		minefantasy.mfr.armour.MFRArmourItem plate = null;
		for (Item item : ForgeRegistries.ITEMS)
			if (item instanceof minefantasy.mfr.armour.MFRArmourItem armour && "fieldplate".equals(armour.getDesign().getName())
					&& armour.getType() == net.minecraft.world.item.ArmorItem.Type.CHESTPLATE)
			{
				plate = armour;
				break;
			}
		if (plate == null)
			problems.add("no plate chestplate (field plate design, as in 1.12.2)");
		else
		{
			for (WeaponType type : new WeaponType[] {WeaponType.SWORD, WeaponType.MACE, WeaponType.SPEAR})
			{
				ItemStack weapon = ItemStack.EMPTY;
				for (Item item : ForgeRegistries.ITEMS)
					if (item instanceof WeaponItem w && w.getType() == type)
					{
						weapon = MaterialHelper.construct(item, "steel");
						break;
					}
				if (weapon.isEmpty())
				{
					problems.add("no " + type);
					continue;
				}
				attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, weapon);
				var source = helper.getLevel().damageSources().playerAttack(attacker);
				float[] ratio = ArmourCalculator.getRatio(source);
				float penetration = ArmourCalculator.getPenetration(source);
				for (String condition : new String[] {"plain", "inferior", "superior", "half worn"})
				{
					ItemStack piece = MaterialHelper.construct(plate, "steel");
					float valueMod = 1F;
					switch (condition)
					{
						case "inferior" -> { piece.getOrCreateTag().putBoolean(minefantasy.mfr.tool.ToolHelper.INFERIOR_TAG, true); valueMod = 0.8F; }
						case "superior" -> { piece.getOrCreateTag().putBoolean(minefantasy.mfr.tool.ToolHelper.INFERIOR_TAG, false); valueMod = 1.2F; }
						case "half worn" -> { piece.setDamageValue(piece.getMaxDamage() / 2); valueMod = Math.max(0.1F, (1F - (float) piece.getDamageValue() / piece.getMaxDamage()) / 0.8F); }
						default -> { }
					}
					float ac = plate.getProtection(piece) * valueMod;
					if (ArmourCalculator.advancedDamageTypes())
					{
						float total = ratio[0] + ratio[1] + ratio[2];
						ac *= (ratio[0] * plate.getTrait(piece, 0) + ratio[1] * plate.getTrait(piece, 1) + ratio[2] * plate.getTrait(piece, 2)) / total;
					}
					ac = Math.max(0F, ac * (1F + penetration));
					float expected = Math.max(0F, Math.min(0.99F, 1F - 1F / (ac + 1F)) * plate.getSize());
					float actual = ArmourCalculator.getAbsorbRatio(wearer, piece, plate, source);
					if (!Gt.near(actual, expected))
						problems.add(type + " vs " + condition + " plate: share " + actual + ", 1.12.2 " + expected);
				}
			}
			// 1.12.2 plate armour items use the field plate design (cutting 1.25, blunt 1.25, piercing 1.0)
			ItemStack piece = MaterialHelper.construct(plate, "steel");
			if (ArmourCalculator.advancedDamageTypes() && !(plate.getTrait(piece, 2) < plate.getTrait(piece, 0)))
				problems.add("plate piercing trait " + plate.getTrait(piece, 2) + " not below cutting " + plate.getTrait(piece, 0) + " (1.12.2 field plate 1.0 vs 1.25)");
		}
		Gt.remove(wearer);
		Gt.remove(attacker);
		Gt.check(helper, "armourReductionByType", problems, "plate vs sword, mace, spear; 4 conditions");
	}

	@GameTest(template = "empty")
	public static void damageRatios(GameTestHelper helper)
	{
		Map<WeaponType, float[]> upstream = new EnumMap<>(WeaponType.class);
		upstream.put(WeaponType.SWORD, new float[] {1F, 0F, 0F});        // ItemSword: slashingDamage
		upstream.put(WeaponType.WARAXE, new float[] {4F, 1F, 0F});       // ItemWaraxe: hackingDamage
		upstream.put(WeaponType.MACE, new float[] {0F, 1F, 0F});         // ItemMace: crushingDamage
		upstream.put(WeaponType.DAGGER, new float[] {0F, 0F, 1F});       // ItemDagger: piercingDamage
		upstream.put(WeaponType.SPEAR, new float[] {0F, 0F, 1F});        // ItemSpear: piercingDamage
		upstream.put(WeaponType.GREATSWORD, new float[] {9F, 1F, 0F});   // ItemHeavyWeapon: heavySlashingDamage
		upstream.put(WeaponType.BATTLEAXE, new float[] {3F, 1F, 0F});    // ItemBattleaxe: heavyHackingDamage
		upstream.put(WeaponType.WARHAMMER, new float[] {0F, 1F, 0F});    // ItemWarhammer: crushingDamage
		upstream.put(WeaponType.KATANA, new float[] {1F, 0F, 0F});       // ItemKatana: slashingDamage
		upstream.put(WeaponType.HALBEARD, new float[] {3F, 1F, 0F});     // ItemHalbeard: heavyHackingDamage (no user)
		upstream.put(WeaponType.LANCE, new float[] {0F, 1F, 9F});        // ItemLance: heavyPiercingDamage
		List<String> problems = new ArrayList<>();
		Map<WeaponType, Integer> checked = new EnumMap<>(WeaponType.class);
		boolean hammer = false, saw = false;
		for (Item item : ForgeRegistries.ITEMS)
		{
			ItemStack stack = item instanceof IMaterialItem ? MaterialHelper.construct(item, "steel") : new ItemStack(item);
			if (item instanceof WeaponItem weapon && upstream.containsKey(weapon.getType()))
			{
				float[] ratio = ArmourCalculator.getRatioForWeapon(null, stack);
				if (!Arrays.equals(ratio, upstream.get(weapon.getType())))
					problems.add(ForgeRegistries.ITEMS.getKey(item) + " (" + weapon.getType() + "): " + Arrays.toString(ratio)
							+ ", 1.12.2 " + Arrays.toString(upstream.get(weapon.getType())));
				checked.merge(weapon.getType(), 1, Integer::sum);
			}
			else if (item instanceof CrafterToolItem)
			{
				Tool type = ToolHelper.getToolType(stack);
				float[] expected = type == Tool.HAMMER || type == Tool.HEAVY_HAMMER ? new float[] {0F, 1F, 0F}
						: type == Tool.SAW ? new float[] {1F, 0F, 0F} : null;
				if (expected == null)
					continue;
				hammer |= expected[1] == 1F;
				saw |= expected[0] == 1F;
				float[] ratio = ArmourCalculator.getRatioForWeapon(null, stack);
				if (!Arrays.equals(ratio, expected))
					problems.add(ForgeRegistries.ITEMS.getKey(item) + " (" + type + "): " + Arrays.toString(ratio) + ", 1.12.2 " + Arrays.toString(expected));
			}
		}
		for (WeaponType type : upstream.keySet())
			if (!checked.containsKey(type))
				problems.add("no item of weapon type " + type);
		if (!hammer || !saw)
			problems.add("hammer or saw not found");
		Gt.check(helper, "damageRatios", problems, checked.values().stream().mapToInt(Integer::intValue).sum() + " weapons in "
				+ checked.size() + " classes, hammers, saws");
	}
}
