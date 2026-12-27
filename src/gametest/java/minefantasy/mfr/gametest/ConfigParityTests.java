/*=============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Config defaults against 1.12.2 (R3 config audit: every 1.12.2 option with a port equivalent; 1.12.2 config classes
 * ConfigHardcore, ConfigCrafting, ConfigArmour, ConfigClient, ConfigMobs, ConfigSpecials, ConfigStamina, ConfigTools,
 * ConfigWeapon and RPGElements.levelUpModifier). Keyed by the port's option name.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConfigParityTests {

	/** port option name -> 1.12.2 default */
	private static final Map<String, String> UPSTREAM_DEFAULTS = Map.ofEntries(
			Map.entry("allowStoneAge", "true"),
			Map.entry("hardcoreIngots", "true"),
			Map.entry("hardcoreQuench", "true"),
			Map.entry("hotBurn", "true"),
			Map.entry("preventFurnaceCeramic", "false"),
			Map.entry("preventFurnaceFood", "false"),
			Map.entry("removeCraftFlintAndSteel", "true"),
			Map.entry("removeTalismansCraft", "false"),
			Map.entry("removeBooksCraft", "false"),
			Map.entry("removeCraftBread", "true"),
			Map.entry("removeCraftBucket", "true"),
			Map.entry("removeCraftCake", "true"),
			Map.entry("removeCraftPumpkinPie", "true"),
			Map.entry("weakVanillaItems", "true"),
			Map.entry("easyResearch", "false"),
			Map.entry("unlockAll", "false"),
			Map.entry("overheat", "true"),
			Map.entry("benchDirtMax", "100"),
			Map.entry("dirtSkillModifier", "2"),
			Map.entry("dropRawhide", "true"),
			Map.entry("repeatLimit", "3"),
			Map.entry("lessHunt", "false"),
			Map.entry("hunterKnife", "false"),
			Map.entry("dragonforgeTemperature", "12250"),
			Map.entry("blastFurnaceMaxHeight", "16"),
			Map.entry("stoveCooksBasics", "true"),
			Map.entry("slowMovement", "true"),
			Map.entry("durabilityModifier", "1"),
			Map.entry("fuelModifier", "1"),
			Map.entry("deflectArrows", "true"),
			Map.entry("slowRate", "1"),
			Map.entry("minSpeed", "10"),
			Map.entry("ratingModifier", "1"),
			Map.entry("grief", "true"),
			Map.entry("jump", "true"),
			Map.entry("advancedDamageTypes", "true"),
			Map.entry("apparel", "0"),
			Map.entry("breathSound", "true"),
			Map.entry("hitSounds", "true"),
			Map.entry("criticalLimp", "true"),
			Map.entry("saveArrows", "true"),
			Map.entry("syringeCooldown", "80"),
			Map.entry("giveResearchBook", "true"),
			Map.entry("mythicOreMessage", "false"),
			Map.entry("affectSpeed", "true"),
			Map.entry("regenModifier", "1"),
			Map.entry("decayModifier", "1"),
			Map.entry("dodgeShieldCost", "100"),
			Map.entry("eatDelayModifier", "10"),
			Map.entry("exhaustedDamageDealt", "0.85"),
			Map.entry("exhaustedDamageTaken", "1.5"),
			Map.entry("fatThreshold", "400"),
			Map.entry("idleModifier", "1"),
			Map.entry("maxStamina", "100"),
			Map.entry("levelUp", "false"),
			Map.entry("sprintModifier", "1"),
			Map.entry("weaponModifier", "1"),
			Map.entry("bowModifier", "1"),
			Map.entry("scaleWithDifficulty", "false"),
			Map.entry("dodgeForce", "1"),
			Map.entry("dodgeCost", "1"),
			Map.entry("fatModifier", "10"),
			Map.entry("regenSeconds", "15"),
			Map.entry("heavyToolRuinChance", "25"),
			Map.entry("handpickBonus", "20"),
			Map.entry("handpickFortune", "false"),
			Map.entry("lumberAxeMaxLogs", "150"),
			Map.entry("arrowsBreakOnGround", "true"),
			Map.entry("balance", "true"),
			Map.entry("parrySpeed", "1.5"),
			Map.entry("arrowBreakModifier", "1"),
			Map.entry("vanillaArrowFirepower", "1.5"),
			Map.entry("vanillaSpecialArrowFirepower", "3"),
			Map.entry("vanillaArrowSpread", "3.5"),
			Map.entry("vanillaSpecialArrowSpread", "1.25"),
			Map.entry("stepSound", "true"),
			Map.entry("levelUpDifficulty", "1.5")
	);

	@GameTest(template = "empty")
	public static void upstreamConfigDefaults(GameTestHelper helper) throws IllegalAccessException
	{
		Map<String, List<Object>> defaults = new HashMap<>();
		for (Field field : MFRConfig.class.getDeclaredFields())
		{
			if (!Modifier.isStatic(field.getModifiers()) || !ForgeConfigSpec.ConfigValue.class.isAssignableFrom(field.getType()))
				continue;
			field.setAccessible(true);
			ForgeConfigSpec.ConfigValue<?> value = (ForgeConfigSpec.ConfigValue<?>) field.get(null);
			List<String> path = value.getPath();
			defaults.computeIfAbsent(path.get(path.size() - 1), k -> new ArrayList<>()).add(value.getDefault());
		}
		List<String> problems = new ArrayList<>();
		for (Map.Entry<String, String> e : UPSTREAM_DEFAULTS.entrySet())
		{
			List<Object> found = defaults.get(e.getKey());
			if (found == null)
			{
				problems.add(e.getKey() + " missing in the port");
				continue;
			}
			if (found.size() != 1)
			{
				problems.add(e.getKey() + " is defined " + found.size() + " times");
				continue;
			}
			Object actual = found.get(0);
			boolean same = actual instanceof Boolean b ? b.toString().equals(e.getValue())
					: actual instanceof Number num && Math.abs(num.doubleValue() - Double.parseDouble(e.getValue())) < 1.0E-6;
			if (!same)
				problems.add(e.getKey() + " default " + actual + ", 1.12.2 " + e.getValue());
		}
		Gt.check(helper, "config defaults", problems, UPSTREAM_DEFAULTS.size() + " options");
	}
}
