/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.TanningRackBlockEntity;
import minefantasy.mfr.compat.common.Compat;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.HotItem;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.knowledge.KnowledgeRegistry;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.ResearchLogic;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.stamina.StaminaEvents;
import minefantasy.mfr.storage.ComponentBlockEntity;
import minefantasy.mfr.storage.ComponentPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Regression tests for the duplication defects of the post-port audit (MFR-001, MFR-002, MFR-012; fixed in M8c-M8e,
 * validation steps from docs/audits/POST_PORT_AUDIT.md), config changes at runtime, datapack additions, MFR-024 and
 * optional-mod isolation.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RegressionTests {

	private RegressionTests() {}

	/**
	 * MFR-001: a hot bar cooling in the off-hand must cool in place. Vanilla's Inventory.tick passes the index within
	 * each section (off-hand = 0), which once made the cooled bar overwrite hotbar slot 1 every 80 ticks.
	 */
	@GameTest(template = "empty", timeoutTicks = 260)
	public static void mfr001_offhandCoolsInPlace(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		ItemStack bar = MaterialHelper.construct(MFRItems.BAR.get(), CustomMaterialRegistry.getMaterial("steel"), 1);
		ItemStack hot = Heatable.createHot(bar, 1);
		if (!(hot.getItem() instanceof HotItem))
		{
			Gt.remove(player);
			Gt.check(helper, "mfr001_offhandCoolsInPlace", List.of("could not make a hot steel bar: " + hot), "");
			return;
		}
		player.getInventory().items.set(0, new ItemStack(Items.IRON_SWORD));
		player.setItemSlot(EquipmentSlot.OFFHAND, hot);
		// test players are not ticked by a connection: run the real Inventory.tick, which carries the per-section index
		helper.onEachTick(() -> player.getInventory().tick());
		helper.runAfterDelay(170, () -> {
			if (!player.getInventory().items.get(0).is(Items.IRON_SWORD))
				problems.add("hotbar slot 1 now holds " + player.getInventory().items.get(0) + " instead of the sword");
			ItemStack offhand = player.getOffhandItem();
			if (offhand.getItem() instanceof HotItem || !offhand.is(MFRItems.BAR.get()) || offhand.getCount() != 1)
				problems.add("off-hand holds " + offhand + ", expected one cold steel bar");
			int bars = 0;
			for (ItemStack stack : player.getInventory().items)
				if (stack.is(MFRItems.BAR.get()) || stack.getItem() instanceof HotItem)
					bars += stack.getCount();
			if (bars != 0)
				problems.add(bars + " extra bar(s) in the main inventory");
			Gt.remove(player);
			Gt.check(helper, "mfr001_offhandCoolsInPlace", problems, "cooled in the off-hand, sword kept");
		});
	}

	/** MFR-002: sneak-taking a 64-bar pile with room for 10 gives 10 and leaves 54 */
	@GameTest(template = "empty")
	public static void mfr002_pileTakesOnlyWhatFits(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.COMPONENT.get().defaultBlockState());
		if (!(helper.getLevel().getBlockEntity(pos) instanceof ComponentBlockEntity pile))
		{
			Gt.remove(player);
			Gt.check(helper, "mfr002_pileTakesOnlyWhatFits", List.of("no pile block entity"), "");
			return;
		}
		Item barItem = MFRItems.BAR.get();
		var steel = CustomMaterialRegistry.getMaterial("steel");
		ComponentPlacement.Placement placement = ComponentPlacement.get(barItem);
		if (placement == null)
		{
			Gt.remove(player);
			Gt.check(helper, "mfr002_pileTakesOnlyWhatFits", List.of("bars have no pile placement"), "");
			return;
		}
		pile.setItem(MaterialHelper.construct(barItem, steel, 64), placement);
		for (int i = 0; i < player.getInventory().items.size(); i++)
			player.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
		player.getInventory().items.set(0, new ItemStack(Items.STICK));
		player.getInventory().selected = 0;
		player.getInventory().items.set(1, MaterialHelper.construct(barItem, steel, 54));
		player.setShiftKeyDown(true);
		pile.take(player);
		int inInventory = 0;
		for (ItemStack stack : player.getInventory().items)
			if (stack.is(barItem))
				inInventory += stack.getCount();
		if (inInventory != 64)
			problems.add("inventory has " + inInventory + " bars, expected 54 + 10 = 64");
		if (pile.getStack().getCount() != 54)
			problems.add("pile holds " + pile.getStack().getCount() + ", expected 54");
		if (!player.getMainHandItem().is(Items.STICK))
			problems.add("held stick replaced by " + player.getMainHandItem());
		helper.getLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		Gt.remove(player);
		Gt.check(helper, "mfr002_pileTakesOnlyWhatFits", problems, "10 taken, 54 left");
	}

	/** MFR-012: taking a finished stack of 5 from a tanning rack with room for 2: 2 into the inventory, 3 dropped once */
	@GameTest(template = "empty")
	public static void mfr012_tanningRackTakesOnce(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.TANNER.get().defaultBlockState());
		if (!(helper.getLevel().getBlockEntity(pos) instanceof TanningRackBlockEntity rack))
		{
			Gt.remove(player);
			Gt.check(helper, "mfr012_tanningRackTakesOnce", List.of("no tanning rack block entity"), "");
			return;
		}
		for (int i = 0; i < player.getInventory().items.size(); i++)
			player.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
		player.getInventory().items.set(1, new ItemStack(Items.LEATHER, 62));
		// a stick is not a tool (the rack treats it like a bare hand) and keeps slot 1 from being free space
		player.getInventory().items.set(0, new ItemStack(Items.STICK));
		player.getInventory().selected = 0;
		rack.getInventory().setStackInSlot(0, new ItemStack(Items.LEATHER, 5));
		boolean used = rack.interact(player, false);
		int held = 0;
		for (ItemStack stack : player.getInventory().items)
			if (stack.is(Items.LEATHER))
				held += stack.getCount();
		int dropped = 0;
		for (ItemEntity entity : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4)))
			if (entity.getItem().is(Items.LEATHER))
				dropped += entity.getItem().getCount();
		if (!used)
			problems.add("rack refused the take");
		if (held + dropped != 67)
			problems.add("leather: " + held + " held + " + dropped + " dropped = " + (held + dropped) + ", expected 62 + 5 = 67");
		if (!rack.getHung().isEmpty())
			problems.add("rack still holds " + rack.getHung());
		helper.getLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		Gt.remove(player);
		Gt.check(helper, "mfr012_tanningRackTakesOnce", problems, held + " taken, " + dropped + " dropped");
	}

	/** A config value changed at runtime takes effect at once and is restored afterwards (dodge cost, easy research) */
	@GameTest(template = "empty")
	public static void configChangesApply(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		double oldCost = MFRConfig.STAMINA_DODGE_COST.get();
		boolean oldEasy = MFRConfig.EASY_RESEARCH.get();
		try
		{
			float base = StaminaEvents.getDodgeCost(player, 0);
			MFRConfig.STAMINA_DODGE_COST.set(oldCost * 2);
			float doubled = StaminaEvents.getDodgeCost(player, 0);
			if (!Gt.near(doubled, base * 2F))
				problems.add("dodge cost " + doubled + " after doubling the multiplier, expected " + base * 2F);
			KnowledgeEntry artefactEntry = null;
			for (KnowledgeEntry entry : KnowledgeRegistry.getAll())
				if (!entry.isPerk() && entry.getArtefactCount() > 0)
				{
					artefactEntry = entry;
					break;
				}
			if (artefactEntry == null)
				problems.add("no research entry that needs artefacts");
			else
			{
				MFRConfig.EASY_RESEARCH.set(false);
				boolean hard = !ResearchLogic.isEasy(artefactEntry);
				MFRConfig.EASY_RESEARCH.set(true);
				boolean easy = ResearchLogic.isEasy(artefactEntry);
				if (!hard || !easy)
					problems.add("easy research switch: " + artefactEntry.getName() + " easy=" + !hard + " when off, " + easy + " when on");
			}
		}
		finally
		{
			MFRConfig.STAMINA_DODGE_COST.set(oldCost);
			MFRConfig.EASY_RESEARCH.set(oldEasy);
		}
		if (MFRConfig.STAMINA_DODGE_COST.get() != oldCost || MFRConfig.EASY_RESEARCH.get() != oldEasy)
			problems.add("config not restored");
		Gt.remove(player);
		Gt.check(helper, "configChangesApply", problems, "dodge cost and easy research follow the config, restored");
	}

	/** A datapack can add smithing data: the GameTest data adds a forge fuel for bamboo (data/mfr_gametest) */
	@GameTest(template = "empty")
	public static void datapackAddsForgeFuel(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		SmithingData.ForgeFuel fuel = SmithingData.getFuel(new ItemStack(Items.BAMBOO));
		if (fuel == null)
			problems.add("forge fuel from the test datapack not loaded");
		else if (fuel.duration() != 77F || fuel.temperature() != 88 || fuel.lights())
			problems.add("forge fuel loaded as " + fuel + ", expected duration 77, temperature 88, not lighting");
		if (SmithingData.getFuel(new ItemStack(Items.CHARCOAL)) == null)
			problems.add("built-in charcoal fuel missing next to the added one");
		Gt.check(helper, "datapackAddsForgeFuel", problems, "added fuel loaded next to the built-in ones");
	}

	/** MFR-024: the player-data capability must invalidate the LazyOptional it handed out when the player's caps go */
	@GameTest(template = "empty", required = false)
	public static void r5_playerDataInvalidated(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		LazyOptional<PlayerData> held = player.getCapability(PlayerData.CAPABILITY);
		if (!held.isPresent())
			problems.add("no player data capability on a new player");
		player.invalidateCaps();
		if (held.isPresent())
			problems.add("LazyOptional handed out before invalidateCaps is still present afterwards");
		player.reviveCaps();
		Gt.remove(player);
		Gt.pending(helper, "MFR-024 player-data-invalidate", problems);
	}

	/** Optional integrations that aren't installed are inactive; nothing registered under their namespaces */
	@GameTest(template = "empty")
	public static void optionalModsIsolated(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		List<String> absent = new ArrayList<>();
		for (Compat.Mod mod : Compat.Mod.values())
		{
			boolean installed = net.minecraftforge.fml.ModList.get().isLoaded(mod.modId());
			if (mod.isLoaded() != installed)
				problems.add(mod + ": isLoaded " + mod.isLoaded() + " but the mod list says " + installed);
			if (!installed)
			{
				absent.add(mod.modId());
				if (mod.isActive())
					problems.add(mod + " is active without the mod installed");
			}
		}
		for (var key : net.minecraftforge.registries.ForgeRegistries.ITEMS.getKeys())
			if (absent.contains(key.getNamespace()))
				problems.add("item " + key + " registered although " + key.getNamespace() + " is not installed");
		Gt.check(helper, "optionalModsIsolated", problems, "inactive: " + absent);
	}
}
