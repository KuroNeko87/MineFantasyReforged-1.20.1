/*=============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import io.netty.buffer.Unpooled;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.food.FoodData;
import minefantasy.mfr.gametest.reference.UpstreamSkill;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.network.SyncPlayerDataPacket;
import minefantasy.mfr.recipe.AnvilRecipe;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Skills, research and player-data persistence against 1.12.2 (constants.Skill, mechanics.RPGElements, PlayerData).
 * XP behaviour is compared step by step with {@link UpstreamSkill}, a line-for-line copy of 1.12.2 Skill.addXP.
 * The r5_* tests cover finding R4-01 (one level per XP grant) and are expected to fail until R5.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public class SkillTests {

	private static final Skill SKILL = Skill.ARTISANRY;

	@GameTest(template = "empty")
	public static void levelXpCurve(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		for (int level = 1; level <= Skill.MAX_LEVEL; level++)
			if (Skill.getLevelXP(level) != UpstreamSkill.getLvlXP(level))
				problems.add("level " + level + ": " + Skill.getLevelXP(level) + ", 1.12.2 " + UpstreamSkill.getLvlXP(level));
		if (Skill.MAX_LEVEL != UpstreamSkill.MAX_LEVEL || Skill.START_LEVEL != UpstreamSkill.START_LEVEL)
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

	// ------------------------------------------------------------------ R4-01: one level per XP grant

	/** Applies the same grants to a real player and to the 1.12.2 model and reports where they differ */
	private static void compareGrants(GameTestHelper helper, String testCase, boolean awaitsR5, int startLevel, int... grants)
	{
		List<String> problems = new ArrayList<>();
		ServerPlayer player = Gt.serverPlayer(helper);
		try
		{
			Skills.setLevel(player, SKILL, startLevel);
			UpstreamSkill.State expected = UpstreamSkill.manualLvlUp(startLevel);
			for (int grant : grants)
			{
				Skills.addXP(player, SKILL, grant);
				expected = UpstreamSkill.addXP(expected, grant);
				UpstreamSkill.State actual = state(player);
				if (!actual.equals(expected))
					problems.add("after " + grant + " XP: level " + actual.level() + " xp " + actual.xp() + ", 1.12.2 level "
							+ expected.level() + " xp " + expected.xp());
			}
		}
		finally
		{
			Gt.remove(player);
		}
		if (awaitsR5)
			Gt.pending(helper, "R4-01 " + testCase, problems);
		else
			Gt.check(helper, "skill XP " + testCase, problems, grants.length + " grants");
	}

	private static UpstreamSkill.State state(Player player)
	{
		return new UpstreamSkill.State(Skills.getLevel(player, SKILL), PlayerData.get(player).getSkill(SKILL).getXP());
	}

	/** Below the threshold XP accumulates; the port already agrees, so this one is required */
	@GameTest(template = "empty")
	public static void xpBelowThreshold(GameTestHelper helper)
	{
		compareGrants(helper, "below threshold", false, 5, UpstreamSkill.getLvlXP(5) - 1, 1);
	}

	/** Exactly the bar: one level, empty bar; the port already agrees (required) */
	@GameTest(template = "empty")
	public static void xpExactlyThreshold(GameTestHelper helper)
	{
		compareGrants(helper, "exact threshold", false, 5, UpstreamSkill.getLvlXP(5));
	}

	@GameTest(template = "empty", required = false)
	public static void r5_xpForSeveralLevels(GameTestHelper helper)
	{
		compareGrants(helper, "several levels in one grant", true, 5, 1000);
	}

	@GameTest(template = "empty", required = false)
	public static void r5_repeatedLargeGrants(GameTestHelper helper)
	{
		compareGrants(helper, "repeated large grants", true, 5, 1000, 1000, 1000, 1);
	}

	@GameTest(template = "empty", required = false)
	public static void r5_largeNegativeGrants(GameTestHelper helper)
	{
		compareGrants(helper, "large negative grants", true, 10, -1000, -1000, 5);
	}

	@GameTest(template = "empty", required = false)
	public static void r5_minimumLevelBoundary(GameTestHelper helper)
	{
		compareGrants(helper, "level 1 boundary", true, 1, -3, -50, 100);
	}

	@GameTest(template = "empty", required = false)
	public static void r5_maximumLevelBoundary(GameTestHelper helper)
	{
		compareGrants(helper, "level 99 to 100, then XP at 100", true, 99, 10000, 5, -5, -100000);
	}

	/** Reached by a skill book or command (empty bar): XP changes nothing; the port already agrees (required) */
	@GameTest(template = "empty")
	public static void xpAtMaximumLevel(GameTestHelper helper)
	{
		compareGrants(helper, "positive and negative XP at level 100", false, 100, 50, -50);
	}

	/**
	 * Skill book (1.12.2 ItemSkillBook: addXP of a random amount below the current level's bar): never more than one
	 * level per use. Both versions already satisfy this (the amount never covers two bars), so it is required.
	 */
	@GameTest(template = "empty")
	public static void skillBookUses(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerPlayer player = Gt.serverPlayer(helper);
		try
		{
			Item book = ForgeRegistries.ITEMS.getValue(new ResourceLocation(MineFantasyReforged.MOD_ID, "skillbook_artisanry"));
			Skills.setLevel(player, SKILL, 5);
			Skills.addXP(player, SKILL, UpstreamSkill.getLvlXP(5) - 1); // one point below the bar
			for (int use = 0; use < 40; use++)
			{
				UpstreamSkill.State before = state(player);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(book));
				book.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
				UpstreamSkill.State after = state(player);
				if (after.level() > before.level() + 1)
					problems.add("one book use raised level " + before.level() + " to " + after.level());
				if (after.level() == before.level() && after.xp() < before.xp())
					problems.add("a book use lost XP");
			}
		}
		finally
		{
			Gt.remove(player);
		}
		Gt.check(helper, "skill books", problems, "40 uses");
	}

	/** High-XP craft: GridRecipe.giveXp adds skill XP through Skills.addXP (1.12.2 giveSkillXp -> Skill.addXP) */
	@GameTest(template = "empty", required = false)
	public static void r5_highXpCraft(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		AnvilRecipe recipe = null;
		for (AnvilRecipe candidate : helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.ANVIL.get()))
			if (candidate.getSkill() == SKILL)
			{
				recipe = candidate;
				break;
			}
		if (recipe == null)
			problems.add("no artisanry anvil recipe found");
		else
		{
			ServerPlayer player = Gt.serverPlayer(helper);
			try
			{
				Skills.setLevel(player, SKILL, 5);
				recipe.giveXp(player, 2000F, 0F);
				UpstreamSkill.State expected = UpstreamSkill.addXP(UpstreamSkill.manualLvlUp(5), (int) (2000F + recipe.getSkillXp()));
				UpstreamSkill.State actual = state(player);
				if (!actual.equals(expected))
					problems.add("craft with " + (int) (2000F + recipe.getSkillXp()) + " skill XP: level " + actual.level() + " xp "
							+ actual.xp() + ", 1.12.2 level " + expected.level() + " xp " + expected.xp());
			}
			finally
			{
				Gt.remove(player);
			}
		}
		Gt.pending(helper, "R4-01 high-XP craft", problems);
	}

	/** Surplus XP (1.12.2 keeps it in the bar) survives save and load and the client sync packet unchanged */
	@GameTest(template = "empty", required = false)
	public static void r5_surplusXpSaveAndSync(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerPlayer player = Gt.serverPlayer(helper);
		try
		{
			Skills.setLevel(player, SKILL, 5);
			Skills.addXP(player, SKILL, 1000);
			UpstreamSkill.State expected = UpstreamSkill.addXP(UpstreamSkill.manualLvlUp(5), 1000);
			UpstreamSkill.State actual = state(player);
			if (!actual.equals(expected))
				problems.add("before saving: level " + actual.level() + " xp " + actual.xp() + ", 1.12.2 level " + expected.level() + " xp " + expected.xp());
			CompoundTag saved = PlayerData.get(player).save();
			PlayerData reloaded = new PlayerData();
			reloaded.load(saved);
			if (reloaded.getSkill(SKILL).getLevel() != expected.level() || reloaded.getSkill(SKILL).getXP() != expected.xp())
				problems.add("after save/load: level " + reloaded.getSkill(SKILL).getLevel() + " xp " + reloaded.getSkill(SKILL).getXP());
			FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
			new SyncPlayerDataPacket(saved).encode(buf);
			PlayerData client = new PlayerData();
			client.load(SyncPlayerDataPacket.decode(buf).data());
			if (client.getSkill(SKILL).getLevel() != expected.level() || client.getSkill(SKILL).getXP() != expected.xp())
				problems.add("after the sync packet: level " + client.getSkill(SKILL).getLevel() + " xp " + client.getSkill(SKILL).getXP());
		}
		finally
		{
			Gt.remove(player);
		}
		Gt.pending(helper, "R4-01 save and sync", problems);
	}

	// ------------------------------------------------------------------ persistence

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
			ServerPlayer original = Gt.serverPlayer(helper);
			ServerPlayer clone = Gt.serverPlayer(helper);
			try
			{
				PlayerData.get(original).addResearch("gt_research");
				Skills.setLevel(original, Skill.PROVISIONING, 17);
				original.getPersistentData().put(FoodData.TAG, marker());
				original.getPersistentData().put(Stamina.TAG, marker());
				clone.getPersistentData().remove(FoodData.TAG);
				clone.getPersistentData().remove(Stamina.TAG);
				MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(clone, original, death));
				String when = death ? "after death" : "after a dimension change";
				if (!PlayerData.get(clone).hasResearch("gt_research"))
					problems.add("research lost " + when);
				if (Skills.getLevel(clone, Skill.PROVISIONING) != 17)
					problems.add("skill level " + Skills.getLevel(clone, Skill.PROVISIONING) + " " + when + ", expected 17");
				if (!clone.getPersistentData().getCompound(FoodData.TAG).getBoolean("gt"))
					problems.add("food data lost " + when);
				boolean staminaCopied = clone.getPersistentData().getCompound(Stamina.TAG).getBoolean("gt");
				if (staminaCopied == death)
					problems.add("stamina " + (death ? "kept after death" : "lost after a dimension change"));
			}
			finally
			{
				Gt.remove(original);
				Gt.remove(clone);
			}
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
