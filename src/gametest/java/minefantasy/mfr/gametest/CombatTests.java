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
