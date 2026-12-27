/*=============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.food.FoodData;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Skills, research and player-data persistence against 1.12.2 (constants.Skill, mechanics.RPGElements, PlayerData). */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public class SkillTests {

	/** 1.12.2 RPGElements.levelUpModifier (default; the port's levelUpDifficulty) */
	private static final float LEVEL_UP_MODIFIER = 1.5F;

	/** 1.12.2 Skill.getLvlXP: (int) floor(10 * (1 + 0.2 * levelUpModifier * (level - 1))), in float arithmetic */
	private static int upstreamLevelXP(int level)
	{
		float rise = 0.2F * LEVEL_UP_MODIFIER;
		return (int) Math.floor(10F * (1.0F + (rise * (level - 1))));
	}

	@GameTest(template = "empty")
	public static void levelXpCurve(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		for (int level = 1; level <= Skill.MAX_LEVEL; level++)
			if (Skill.getLevelXP(level) != upstreamLevelXP(level))
				problems.add("level " + level + ": " + Skill.getLevelXP(level) + ", 1.12.2 " + upstreamLevelXP(level));
		if (Skill.MAX_LEVEL != 100 || Skill.START_LEVEL != 1)
			problems.add("levels " + Skill.START_LEVEL + "-" + Skill.MAX_LEVEL + ", 1.12.2 1-100");
		Gt.check(helper, "level XP curve", problems, "levels 1-100");
	}

	/** 1.12.2 RPGElements.getWeaponModifier: 1 up to level 25, then 1 + (level - 25) / (100 - 25) */
	@GameTest(template = "empty")
	public static void weaponModifier(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		Player player = helper.makeMockPlayer();
		for (int level : new int[] {1, 24, 25, 26, 50, 75, 99, 100})
		{
			Skills.setLevel(player, Skill.COMBAT, level);
			float expected = level <= 25 ? 1.0F : 1.0F + ((float) level - 25) / ((float) 100 - 25);
			float actual = Skills.getWeaponModifier(player, Skill.COMBAT);
			if (!Gt.near(actual, expected))
				problems.add("level " + level + ": " + actual + ", 1.12.2 " + expected);
		}
		Gt.check(helper, "weapon modifier", problems, "8 levels");
	}

	/**
	 * 1.12.2 Skill.addXP: one call gains at most one level (surplus XP stays in the bar), loses at most one level, and
	 * does nothing at the maximum level. Expected to fail until R5 (finding R4-01: the port carries over several levels).
	 */
	@GameTest(template = "empty", required = false)
	public static void r5_addXpOneLevelPerCall(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try
		{
			Skills.setLevel(player, Skill.ARTISANRY, 1);
			Skills.addXP(player, Skill.ARTISANRY, 1000);
			int level = Skills.getLevel(player, Skill.ARTISANRY);
			int xp = PlayerData.get(player).getSkill(Skill.ARTISANRY).getXP();
			if (level != 2 || xp != 1000 - upstreamLevelXP(1))
				problems.add("1000 XP at level 1: level " + level + " xp " + xp + ", 1.12.2 level 2 xp " + (1000 - upstreamLevelXP(1)));
			Skills.setLevel(player, Skill.ARTISANRY, 100);
			Skills.addXP(player, Skill.ARTISANRY, -5);
			if (Skills.getLevel(player, Skill.ARTISANRY) != 100)
				problems.add("negative XP at level 100 lowered the level (1.12.2: no change at the maximum)");
		}
		finally
		{
			player.discard();
		}
		Gt.pending(helper, "R4-01", problems);
	}

	/**
	 * Persistence (1.12.2 PlayerData Persistence.ALWAYS; IStoredVariable persistence, audit MFR-009): research and
	 * skills survive death and dimension changes; food data (fat, eat delay, repeats) always; stamina only through a
	 * dimension change.
	 */
	@GameTest(template = "empty")
	public static void persistenceThroughCloning(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		for (boolean death : new boolean[] {true, false})
		{
			Player original = helper.makeMockPlayer();
			PlayerData.get(original).addResearch("gt_research");
			Skills.setLevel(original, Skill.PROVISIONING, 17);
			original.getPersistentData().put(FoodData.TAG, marker());
			original.getPersistentData().put(Stamina.TAG, marker());
			Player clone = helper.makeMockPlayer();
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(clone, original, death));
			String when = death ? "after death" : "after a dimension change";
			if (!PlayerData.get(clone).hasResearch("gt_research"))
				problems.add("research lost " + when);
			if (Skills.getLevel(clone, Skill.PROVISIONING) != 17)
				problems.add("skill level " + Skills.getLevel(clone, Skill.PROVISIONING) + " " + when + ", expected 17");
			if (!clone.getPersistentData().contains(FoodData.TAG))
				problems.add("food data lost " + when);
			if (clone.getPersistentData().contains(Stamina.TAG) == death)
				problems.add("stamina " + (death ? "kept after death" : "lost after a dimension change"));
		}
		Gt.check(helper, "persistence through cloning", problems, "death and dimension change");
	}

	private static CompoundTag marker()
	{
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("gt", true);
		return tag;
	}
}
