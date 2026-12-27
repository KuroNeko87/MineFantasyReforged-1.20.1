/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import io.netty.buffer.Unpooled;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.gametest.reference.UpstreamDodge;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.knowledge.KnowledgeRegistry;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.ResearchLogic;
import minefantasy.mfr.network.DodgePacket;
import minefantasy.mfr.network.RemoveOffhandPacket;
import minefantasy.mfr.network.ResearchPurchasePacket;
import minefantasy.mfr.network.StaminaSyncPacket;
import minefantasy.mfr.network.SyncPlayerDataPacket;
import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.armour.ArmourDesign;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.stamina.Stamina;
import minefantasy.mfr.stamina.StaminaEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The three client-to-server packets, fed through a real player connection from a separate thread (see
 * {@link Gt#receiveOffThread}); and the server-to-client syncs, captured on the test channel. Audit:
 * docs/audits/R4_NETWORK_AUDIT.md.
 *
 * Every test here is required (the R4-03 and R4-10 corrections landed in R5).
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetworkTests {

	/** Ticks to wait for queued work: the queue is drained between ticks */
	private static final int SETTLE = 3;

	private NetworkTests() {}

	// ---------------------------------------------------------------------------------------------------------
	// Research purchases

	@GameTest(template = "empty")
	public static void researchPurchaseLegitimate(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		KnowledgeEntry entry = purchasable(player);
		if (entry == null)
		{
			Gt.remove(player);
			Gt.check(helper, "researchPurchaseLegitimate", List.of("no easy research entry the player can buy"), "");
			return;
		}
		Set<String> before = new HashSet<>(PlayerData.get(player).getResearch());
		Gt.drainOutbound(player);
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new ResearchPurchasePacket(entry.getName())));
		helper.runAfterDelay(SETTLE, () -> {
			Set<String> after = PlayerData.get(player).getResearch();
			Set<String> expected = new HashSet<>(before);
			expected.add(entry.getName());
			if (!after.equals(expected))
				problems.add("research after purchase " + after + ", expected " + expected);
			CompoundTag saved = PlayerData.get(player).save();
			PlayerData reloaded = new PlayerData();
			reloaded.load(saved);
			if (!reloaded.hasResearch(entry.getName()))
				problems.add("purchased research missing after save/load");
			int syncIndex = Gt.indexOf(new SyncPlayerDataPacket(new CompoundTag()), NetworkDirection.PLAY_TO_CLIENT);
			if (Gt.drainOutbound(player).stream().noneMatch(p -> Gt.mfrIndex(p) == syncIndex))
				problems.add("no player-data sync sent to the client after the purchase");
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "researchPurchaseLegitimate", problems, "bought " + entry.getName());
		});
	}

	@GameTest(template = "empty")
	public static void researchPurchaseRejected(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		List<String> cases = new ArrayList<>();
		cases.add("mfr_gt_no_such_entry");
		addCase(cases, find(player, e -> !ResearchLogic.isEasy(e) && ResearchLogic.canPurchase(player, e) && ResearchLogic.hasSkills(player, e)));
		addCase(cases, find(player, e -> ResearchLogic.isEasy(e) && ResearchLogic.canPurchase(player, e) && !ResearchLogic.hasSkills(player, e)));
		addCase(cases, find(player, e -> ResearchLogic.isEasy(e) && !ResearchLogic.isPreUnlocked(e) && !ResearchLogic.canUnlock(player, e)
				&& ResearchLogic.hasSkills(player, e)));
		addCase(cases, find(player, e -> ResearchLogic.isPreUnlocked(e) && !PlayerData.get(player).hasResearch(e.getName())));
		Set<String> before = new HashSet<>(PlayerData.get(player).getResearch());
		for (String name : cases)
			noThrow(problems, name, Gt.receiveOffThread(player, new ResearchPurchasePacket(name)));
		helper.runAfterDelay(SETTLE, () -> {
			if (!PlayerData.get(player).getResearch().equals(before))
				problems.add("research changed by rejected requests " + cases + ": " + PlayerData.get(player).getResearch());
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "researchPurchaseRejected", problems, cases.size() + " rejected cases: " + cases);
		});
	}

	@GameTest(template = "empty")
	public static void researchPurchaseRepeated(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		KnowledgeEntry entry = purchasable(player);
		if (entry == null)
		{
			Gt.remove(player);
			Gt.check(helper, "researchPurchaseRepeated", List.of("no easy research entry the player can buy"), "");
			return;
		}
		int sizeBefore = PlayerData.get(player).getResearch().size();
		for (int i = 0; i < 20; i++)
			noThrow(problems, "request " + i, Gt.receiveOffThread(player, new ResearchPurchasePacket(entry.getName())));
		helper.runAfterDelay(SETTLE, () -> {
			int added = PlayerData.get(player).getResearch().size() - sizeBefore;
			if (added != 1 || !PlayerData.get(player).hasResearch(entry.getName()))
				problems.add("20 identical requests added " + added + " entries, expected exactly 1");
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "researchPurchaseRepeated", problems, "20 requests for " + entry.getName());
		});
	}

	/** Over-long name: the decoder refuses it, the sender is disconnected, nothing changes, the server keeps running */
	@GameTest(template = "empty")
	public static void researchPurchaseMalformed(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		int index = Gt.indexOf(new ResearchPurchasePacket("x"), NetworkDirection.PLAY_TO_SERVER);
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		buf.writeByte(index);
		buf.writeUtf("a".repeat(5000), 32767);
		Set<String> before = new HashSet<>(PlayerData.get(player).getResearch());
		Gt.receiveRawOffThread(player, new ServerboundCustomPayloadPacket(MineFantasyReforged.id("main"), buf));
		helper.runAfterDelay(SETTLE, () -> {
			if (!PlayerData.get(player).getResearch().equals(before))
				problems.add("research changed by a malformed packet");
			if (player.connection.connection.isConnected())
				problems.add("sender still connected after an undecodable packet");
			Gt.remove(player);
			Gt.check(helper, "researchPurchaseMalformed", problems, "5000-character name refused");
		});
	}

	/** A server-to-client packet sent by a client: Forge disconnects the sender and the handler never runs */
	@GameTest(template = "empty")
	public static void wrongDirectionRejected(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		CompoundTag forged = PlayerData.get(player).save();
		Set<String> before = new HashSet<>(PlayerData.get(player).getResearch());
		Gt.receiveOffThread(player, new SyncPlayerDataPacket(forged));
		Gt.receiveOffThread(player, new StaminaSyncPacket(1, 1, 0, 0, 0, 0));
		helper.runAfterDelay(SETTLE, () -> {
			if (!PlayerData.get(player).getResearch().equals(before))
				problems.add("player data changed by a client-sent sync packet");
			if (player.connection.connection.isConnected())
				problems.add("sender still connected after sending a server-to-client packet");
			Gt.remove(player);
			Gt.check(helper, "wrongDirectionRejected", problems, "client-sent sync packets refused");
		});
	}

	@GameTest(template = "empty")
	public static void researchOnServerThread(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		String harness = Gt.offThreadDeliveryProblem(player);
		if (harness != null)
		{
			Gt.remove(player);
			Gt.check(helper, "researchOnServerThread", List.of("harness: " + harness), "");
			return;
		}
		List<String> problems = new ArrayList<>();
		KnowledgeEntry entry = purchasable(player);
		if (entry == null)
		{
			Gt.remove(player);
			Gt.check(helper, "researchOnServerThread", List.of("no purchasable research entry"), "handled on the server thread, after the delivering thread returned");
			return;
		}
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new ResearchPurchasePacket(entry.getName())));
		if (PlayerData.get(player).hasResearch(entry.getName()))
			problems.add("research was unlocked on the network thread, before the server thread ran");
		helper.runAfterDelay(SETTLE, () -> {
			if (!PlayerData.get(player).hasResearch(entry.getName()))
				problems.add("research never unlocked");
			Gt.remove(player);
			Gt.check(helper, "researchOnServerThread", problems, "handled on the server thread, after the delivering thread returned");
		});
	}

	@GameTest(template = "empty")
	/*
	 * Note (run 20261227-173108): the queued purchase does run after the disconnect, but the removed player's
	 * capability is already invalidated, so PlayerData.get hands back a throwaway object (MFR-024's fallback) and
	 * nothing persists. The outcome is right and must stay right; the off-hand case below shows the real gap.
	 */
	public static void researchAfterDisconnect(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		String harness = Gt.offThreadDeliveryProblem(player);
		if (harness != null)
		{
			Gt.remove(player);
			Gt.check(helper, "researchAfterDisconnect", List.of("harness: " + harness), "");
			return;
		}
		List<String> problems = new ArrayList<>();
		KnowledgeEntry entry = purchasable(player);
		if (entry == null)
		{
			Gt.remove(player);
			Gt.check(helper, "researchAfterDisconnect", List.of("no purchasable research entry"), "nothing applied to the disconnected player");
			return;
		}
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new ResearchPurchasePacket(entry.getName())));
		Gt.disconnect(player);
		helper.runAfterDelay(SETTLE, () -> {
			if (PlayerData.get(player).hasResearch(entry.getName()))
				problems.add("research was applied to a player whose disconnect was already handled (work not queued, or not skipped)");
			Gt.check(helper, "researchAfterDisconnect", problems, "nothing applied to the disconnected player");
		});
	}

	// ---------------------------------------------------------------------------------------------------------
	// Off-hand removal

	@GameTest(template = "empty")
	public static void offhandRemovalLegitimate(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.IRON_SWORD));
		player.getInventory().add(new ItemStack(Items.IRON_INGOT, 16));
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new RemoveOffhandPacket()));
		helper.runAfterDelay(SETTLE, () -> {
			if (!player.getOffhandItem().isEmpty())
				problems.add("off-hand still holds " + player.getOffhandItem());
			countIs(problems, player, Items.IRON_SWORD, 1, "swords");
			countIs(problems, player, Items.IRON_INGOT, 16, "ingots");
			if (player.getInventory().items.stream().noneMatch(s -> s.is(Items.IRON_SWORD)))
				problems.add("sword not in the main inventory");
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "offhandRemovalLegitimate", problems, "sword moved to the main inventory");
		});
	}

	/** Stackable items stay (1.12.2: max stack size 1 only); an empty off-hand is a no-op */
	@GameTest(template = "empty")
	public static void offhandRemovalRejected(GameTestHelper helper)
	{
		ServerPlayer stackable = Gt.serverPlayer(helper);
		ServerPlayer empty = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		stackable.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.GOLD_INGOT, 12));
		noThrow(problems, "stackable", Gt.receiveOffThread(stackable, new RemoveOffhandPacket()));
		noThrow(problems, "empty", Gt.receiveOffThread(empty, new RemoveOffhandPacket()));
		helper.runAfterDelay(SETTLE, () -> {
			if (!stackable.getOffhandItem().is(Items.GOLD_INGOT) || stackable.getOffhandItem().getCount() != 12)
				problems.add("stackable off-hand item changed to " + stackable.getOffhandItem());
			countIs(problems, stackable, Items.GOLD_INGOT, 12, "gold ingots");
			int items = 0;
			for (ItemStack stack : empty.getInventory().items)
				items += stack.getCount();
			if (items != 0 || !empty.getOffhandItem().isEmpty())
				problems.add("empty inventory gained items");
			connected(problems, stackable);
			connected(problems, empty);
			Gt.remove(stackable);
			Gt.remove(empty);
			Gt.check(helper, "offhandRemovalRejected", problems, "stackable and empty off-hands unchanged");
		});
	}

	/** Full inventory: the item is dropped next to the player, as in 1.12.2; it never disappears or doubles */
	@GameTest(template = "empty")
	public static void offhandRemovalFullInventory(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		for (int i = 0; i < player.getInventory().items.size(); i++)
			player.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.GOLDEN_SWORD));
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new RemoveOffhandPacket()));
		helper.runAfterDelay(SETTLE, () -> {
			int dropped = droppedNear(player, Items.GOLDEN_SWORD);
			int held = count(player, Items.GOLDEN_SWORD);
			if (held + dropped != 1)
				problems.add("golden swords: " + held + " held + " + dropped + " dropped, expected 1 in total");
			if (dropped != 1)
				problems.add("expected the sword on the ground, found " + dropped);
			countIs(problems, player, Items.COBBLESTONE, 64 * player.getInventory().items.size(), "cobblestone");
			Gt.remove(player);
			Gt.check(helper, "offhandRemovalFullInventory", problems, "sword dropped once");
		});
	}

	@GameTest(template = "empty")
	public static void offhandRemovalRepeated(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.DIAMOND_SWORD));
		for (int i = 0; i < 20; i++)
			noThrow(problems, "request " + i, Gt.receiveOffThread(player, new RemoveOffhandPacket()));
		helper.runAfterDelay(SETTLE, () -> {
			int total = count(player, Items.DIAMOND_SWORD) + droppedNear(player, Items.DIAMOND_SWORD);
			if (total != 1)
				problems.add("20 requests left " + total + " diamond swords, expected 1");
			if (!player.getOffhandItem().isEmpty())
				problems.add("off-hand not empty");
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "offhandRemovalRepeated", problems, "20 requests, item count kept");
		});
	}

	@GameTest(template = "empty")
	public static void offhandOnServerThread(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		String harness = Gt.offThreadDeliveryProblem(player);
		if (harness != null)
		{
			Gt.remove(player);
			Gt.check(helper, "offhandOnServerThread", List.of("harness: " + harness), "");
			return;
		}
		List<String> problems = new ArrayList<>();
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.IRON_SWORD));
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new RemoveOffhandPacket()));
		if (player.getOffhandItem().isEmpty())
			problems.add("off-hand emptied on the network thread, before the server thread ran");
		helper.runAfterDelay(SETTLE, () -> {
			if (!player.getOffhandItem().isEmpty())
				problems.add("off-hand never emptied");
			Gt.remove(player);
			Gt.check(helper, "offhandOnServerThread", problems, "handled on the server thread, after the delivering thread returned");
		});
	}

	/**
	 * R4-03: a request queued before the disconnect is handled must not touch the departed player, while a connected
	 * player's request in the same tick still applies; the departed player's saved data keeps the item where it was.
	 */
	@GameTest(template = "empty")
	public static void offhandAfterDisconnect(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		ServerPlayer stays = Gt.serverPlayer(helper);
		String harness = Gt.offThreadDeliveryProblem(player);
		if (harness != null)
		{
			Gt.remove(player);
			Gt.remove(stays);
			Gt.check(helper, "offhandAfterDisconnect", List.of("harness: " + harness), "");
			return;
		}
		List<String> problems = new ArrayList<>();
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.IRON_SWORD));
		stays.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.STONE_SWORD));
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new RemoveOffhandPacket()));
		noThrow(problems, "connected delivery", Gt.receiveOffThread(stays, new RemoveOffhandPacket()));
		Gt.disconnect(player);
		helper.runAfterDelay(SETTLE, () -> {
			if (!player.getOffhandItem().is(Items.IRON_SWORD))
				problems.add("inventory of a player whose disconnect was already handled was changed (work not queued, or not skipped)");
			if (count(player, Items.IRON_SWORD) + droppedNear(player, Items.IRON_SWORD) != 1)
				problems.add("departed player's sword was duplicated or lost");
			net.minecraft.nbt.CompoundTag saved = player.saveWithoutId(new net.minecraft.nbt.CompoundTag());
			if (!saved.toString().contains("minecraft:iron_sword"))
				problems.add("saved data of the departed player lost the sword: " + saved.getList("Inventory", 10));
			if (!stays.getOffhandItem().isEmpty() || count(stays, Items.STONE_SWORD) != 1)
				problems.add("connected player's request did not apply: off-hand " + stays.getOffhandItem() + ", stone swords " + count(stays, Items.STONE_SWORD));
			connected(problems, stays);
			Gt.remove(stays);
			Gt.check(helper, "offhandAfterDisconnect", problems, "departed player untouched and saved intact, connected player's request applied");
		});
	}

	/**
	 * R4-10: the handler leaves client updates to the menu sync. A raw inventory slot packet (container id -2) from the
	 * handler put the item in a different slot on the client than on the server; it must not be sent any more.
	 */
	@GameTest(template = "empty")
	public static void offhandNoRawSlotPacket(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.IRON_SWORD));
		Gt.drainOutbound(player);
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new RemoveOffhandPacket()));
		helper.runAfterDelay(SETTLE, () -> {
			for (Object packet : Gt.drainOutbound(player))
				if (packet instanceof net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket slot && slot.getContainerId() == -2)
					problems.add("raw inventory slot packet sent: slot " + slot.getSlot() + " " + slot.getItem());
			if (!player.getOffhandItem().isEmpty() || count(player, Items.IRON_SWORD) != 1)
				problems.add("removal did not apply: off-hand " + player.getOffhandItem() + ", swords " + count(player, Items.IRON_SWORD));
			player.containerMenu.broadcastChanges();
			Gt.remove(player);
			Gt.check(helper, "offhandNoRawSlotPacket", problems, "no container -2 packet; the menu sync carries the change");
		});
	}

	/** R4-10: partly filled inventory; the item lands in the first free slot with its damage, name and enchantments intact */
	@GameTest(template = "empty")
	public static void offhandPartialInventoryKeepsData(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		var items = player.getInventory().items;
		for (int i = 0; i < items.size(); i += 2)
			items.set(i, new ItemStack(Items.DIRT, 1 + i));
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.setDamageValue(37);
		sword.setHoverName(net.minecraft.network.chat.Component.literal("gt blade"));
		sword.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 3);
		ItemStack expected = sword.copy();
		player.setItemSlot(EquipmentSlot.OFFHAND, sword);
		int firstFree = player.getInventory().getFreeSlot();
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new RemoveOffhandPacket()));
		helper.runAfterDelay(SETTLE, () -> {
			ItemStack placed = items.get(firstFree);
			if (!ItemStack.matches(placed, expected))
				problems.add("slot " + firstFree + " holds " + placed + " " + placed.getTag() + ", expected " + expected + " " + expected.getTag());
			if (count(player, Items.IRON_SWORD) != 1 || droppedNear(player, Items.IRON_SWORD) != 0)
				problems.add("swords: " + count(player, Items.IRON_SWORD) + " held, " + droppedNear(player, Items.IRON_SWORD) + " dropped");
			for (int i = 0; i < items.size(); i += 2)
				if (!items.get(i).is(Items.DIRT) || items.get(i).getCount() != 1 + i)
					problems.add("slot " + i + " changed to " + items.get(i));
			if (!player.getOffhandItem().isEmpty())
				problems.add("off-hand still holds " + player.getOffhandItem());
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "offhandPartialInventoryKeepsData", problems, "slot " + firstFree + ", item data intact");
		});
	}

	// ---------------------------------------------------------------------------------------------------------
	// Dodges

	@GameTest(template = "empty")
	public static void dodgeLegitimate(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		if (!Stamina.affects(player))
		{
			Gt.remove(player);
			Gt.check(helper, "dodgeLegitimate", List.of("stamina does not affect the test player (system disabled?)"), "");
			return;
		}
		Stamina.refill(player);
		float start = Stamina.getValue(player);
		// Unarmoured, empty hands: 1.12.2 and the port agree (integers), so this one is required
		float expected = UpstreamDodge.cost(0F, false, 0, MFRConfig.getF(MFRConfig.STAMINA_DODGE_COST), 0) * Stamina.getDecayModifier(player, true, true);
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new DodgePacket(0)));
		helper.runAfterDelay(SETTLE, () -> {
			float spent = start - Stamina.getValue(player);
			if (!Gt.near(spent, expected))
				problems.add("backward dodge cost " + spent + ", expected " + expected);
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "dodgeLegitimate", problems, "cost " + expected);
		});
	}

	/** Heavy armour can't dodge and pays nothing; out-of-range directions are clamped by the decoder */
	@GameTest(template = "empty")
	public static void dodgeRejectedAndClamped(GameTestHelper helper)
	{
		ServerPlayer heavy = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		int heavyPieces = 0;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
		{
			Item item = heavyArmour(slot);
			if (item != null)
			{
				heavy.setItemSlot(slot, new ItemStack(item));
				heavyPieces++;
			}
		}
		if (ArmourCalculator.getBulk(heavy) <= 1F)
			problems.add("could not dress the player in heavy armour (bulk " + ArmourCalculator.getBulk(heavy) + ", " + heavyPieces + " pieces)");
		Stamina.refill(heavy);
		float start = Stamina.getValue(heavy);
		noThrow(problems, "heavy", Gt.receiveOffThread(heavy, new DodgePacket(1)));
		DodgePacket clampedHigh = DodgePacket.decode(new FriendlyByteBuf(Unpooled.buffer().writeByte(100)));
		DodgePacket clampedLow = DodgePacket.decode(new FriendlyByteBuf(Unpooled.buffer().writeByte(-100)));
		if (clampedHigh.direction() != 1 || clampedLow.direction() != -1)
			problems.add("directions 100/-100 decoded as " + clampedHigh.direction() + "/" + clampedLow.direction() + ", expected 1/-1");
		helper.runAfterDelay(SETTLE, () -> {
			if (StaminaEvents.canDodge(heavy) || !Gt.near(Stamina.getValue(heavy), start))
				problems.add("heavy armour dodge charged " + (start - Stamina.getValue(heavy)) + " stamina");
			connected(problems, heavy);
			Gt.remove(heavy);
			Gt.check(helper, "dodgeRejectedAndClamped", problems, "heavy armour free, directions clamped");
		});
	}

	/**
	 * Repeated dodges: each request pays while stamina covers it (1.12.2 isStaminaAvailable: value >= cost), then they
	 * are refused; stamina never drops below zero and stays consistent with the number of accepted dodges.
	 */
	@GameTest(template = "empty")
	public static void dodgeRepeated(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		if (!Stamina.affects(player))
		{
			Gt.remove(player);
			Gt.check(helper, "dodgeRepeated", List.of("stamina does not affect the test player"), "");
			return;
		}
		Stamina.refill(player);
		float start = Stamina.getValue(player);
		float cost = UpstreamDodge.cost(0F, false, 0, MFRConfig.getF(MFRConfig.STAMINA_DODGE_COST), -1) * Stamina.getDecayModifier(player, true, true);
		int requests = (int) (start / cost) + 5;
		for (int i = 0; i < requests; i++)
			noThrow(problems, "request " + i, Gt.receiveOffThread(player, new DodgePacket(-1)));
		float expected = start;
		while (expected >= cost)
			expected -= cost;
		float expectedFinal = expected;
		helper.runAfterDelay(SETTLE, () -> {
			float value = Stamina.getValue(player);
			if (value < 0F || Float.isNaN(value))
				problems.add("stamina " + value);
			if (Math.abs(value - expectedFinal) > 0.01F * Math.max(1F, cost))
				problems.add(requests + " dodges left " + value + " stamina, expected " + expectedFinal + " (cost " + cost + " each until short)");
			connected(problems, player);
			Gt.remove(player);
			Gt.check(helper, "dodgeRepeated", problems, requests + " requests from " + start);
		});
	}

	@GameTest(template = "empty")
	public static void dodgeOnServerThread(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		String harness = Gt.offThreadDeliveryProblem(player);
		if (harness != null)
		{
			Gt.remove(player);
			Gt.check(helper, "dodgeOnServerThread", List.of("harness: " + harness), "");
			return;
		}
		List<String> problems = new ArrayList<>();
		Stamina.refill(player);
		float start = Stamina.getValue(player);
		noThrow(problems, "delivery", Gt.receiveOffThread(player, new DodgePacket(0)));
		if (Stamina.getValue(player) != start)
			problems.add("stamina charged on the network thread, before the server thread ran");
		helper.runAfterDelay(SETTLE, () -> {
			if (Stamina.affects(player) && Stamina.getValue(player) >= start)
				problems.add("dodge never charged");
			Gt.remove(player);
			Gt.check(helper, "dodgeOnServerThread", problems, "handled on the server thread, after the delivering thread returned");
		});
	}

	// ---------------------------------------------------------------------------------------------------------
	// Server-to-client syncs (server half; the client half runs in the client harness, V10)

	/** Joining sends player data, stamina and smithing data, after the vanilla login packet */
	@GameTest(template = "empty")
	public static void loginSyncSent(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerPlayer player = joinCapturing(helper, problems);
		Gt.remove(player);
		Gt.check(helper, "loginSyncSent", problems, "player data, stamina and smithing data sent after the login packet");
	}

	/** /reload ends in PlayerList.reloadResources, which must resend the smithing data to every player */
	@GameTest(template = "empty")
	public static void reloadSyncSent(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		player.getServer().getPlayerList().reloadResources();
		int smithing = smithingIndex();
		if (Gt.drainOutbound(player).stream().noneMatch(p -> Gt.mfrIndex(p) == smithing))
			problems.add("no smithing-data sync sent after reloadResources");
		Gt.remove(player);
		Gt.check(helper, "reloadSyncSent", problems, "smithing data resent");
	}

	// ---------------------------------------------------------------------------------------------------------

	private static ServerPlayer joinCapturing(GameTestHelper helper, List<String> problems)
	{
		var level = helper.getLevel();
		ServerPlayer player = new ServerPlayer(level.getServer(), level,
				new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "mfr-gt-join"));
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player);
		List<Object> sent = Gt.drainOutbound(player);
		int login = -1;
		for (int i = 0; i < sent.size(); i++)
			if (sent.get(i) instanceof ClientboundLoginPacket)
			{
				login = i;
				break;
			}
		if (login < 0)
			problems.add("no login packet captured (" + sent.size() + " packets)");
		int playerData = Gt.indexOf(new SyncPlayerDataPacket(new CompoundTag()), NetworkDirection.PLAY_TO_CLIENT);
		int stamina = Gt.indexOf(new StaminaSyncPacket(0, 0, 0, 0, 0, 0), NetworkDirection.PLAY_TO_CLIENT);
		int smithing = smithingIndex();
		for (int[] wanted : new int[][] {{playerData}, {stamina}, {smithing}})
		{
			int at = -1;
			for (int i = 0; i < sent.size(); i++)
				if (Gt.mfrIndex(sent.get(i)) == wanted[0])
				{
					at = i;
					break;
				}
			if (at < 0)
				problems.add("mod packet " + wanted[0] + " not sent on login");
			else if (at < login)
				problems.add("mod packet " + wanted[0] + " sent before the login packet");
		}
		return player;
	}

	private static int smithingIndex()
	{
		return Gt.indexOf(new SmithingData.SyncPacket(List.of(), List.of(), List.of(), List.of()), NetworkDirection.PLAY_TO_CLIENT);
	}

	/**
	 * An easy entry the player could buy once its skill levels are met (every easy, purchasable entry needs skills, so
	 * the player is given them); the levels are set before the request, as a player who earned them would have them
	 */
	private static KnowledgeEntry purchasable(ServerPlayer player)
	{
		KnowledgeEntry entry = find(player, e -> ResearchLogic.isEasy(e) && ResearchLogic.canPurchase(player, e));
		if (entry != null)
			for (var requirement : entry.getSkillRequirements().entrySet())
				minefantasy.mfr.knowledge.Skills.setLevel(player, requirement.getKey(), requirement.getValue());
		return entry != null && ResearchLogic.hasSkills(player, entry) ? entry : null;
	}

	private static KnowledgeEntry find(ServerPlayer player, Predicate<KnowledgeEntry> filter)
	{
		for (KnowledgeEntry entry : KnowledgeRegistry.getAll())
			if (filter.test(entry))
				return entry;
		return null;
	}

	private static void addCase(List<String> cases, KnowledgeEntry entry)
	{
		if (entry != null)
			cases.add(entry.getName());
	}

	private static Item heavyArmour(EquipmentSlot slot)
	{
		for (Item item : ForgeRegistries.ITEMS)
			if (item instanceof net.minecraft.world.item.ArmorItem armour && armour.getEquipmentSlot() == slot
					&& ArmourCalculator.getWeightClass(new ItemStack(item)) == ArmourDesign.WeightClass.HEAVY)
				return item;
		return null;
	}

	private static int count(ServerPlayer player, Item item)
	{
		int total = 0;
		for (ItemStack stack : player.getInventory().items)
			if (stack.is(item))
				total += stack.getCount();
		for (ItemStack stack : player.getInventory().offhand)
			if (stack.is(item))
				total += stack.getCount();
		for (ItemStack stack : player.getInventory().armor)
			if (stack.is(item))
				total += stack.getCount();
		if (player.containerMenu.getCarried().is(item))
			total += player.containerMenu.getCarried().getCount();
		return total;
	}

	private static void countIs(List<String> problems, ServerPlayer player, Item item, int expected, String what)
	{
		int actual = count(player, item);
		if (actual != expected)
			problems.add(what + ": " + actual + ", expected " + expected);
	}

	private static int droppedNear(ServerPlayer player, Item item)
	{
		int total = 0;
		for (ItemEntity entity : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4)))
			if (entity.getItem().is(item))
				total += entity.getItem().getCount();
		return total;
	}

	private static void noThrow(List<String> problems, String what, Throwable thrown)
	{
		if (thrown != null)
			problems.add(what + ": delivery threw " + thrown);
	}

	private static void connected(List<String> problems, ServerPlayer player)
	{
		if (!player.connection.connection.isConnected())
			problems.add("legitimate request disconnected the player");
	}
}
