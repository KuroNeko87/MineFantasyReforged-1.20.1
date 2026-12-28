/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.network.MFRNetwork;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Server half of the harness, on a dedicated server running the release jar. Each server gets an id
 * (-Dmfr.harness.server=a|b); a joining player is made operator and given research "harness_seed_&lt;id&gt;" before the
 * mod's own login sync runs, so the client can check that the login sync arrived. The client drives the scenario
 * through /mfrharness; results go to this server's results file.
 */
public final class ServerHarness {

	private static final String SERVER_ID = System.getProperty("mfr.harness.server", "x");

	private ServerHarness() {}

	@SubscribeEvent
	public static void started(ServerStartedEvent event)
	{
		HarnessLog.info("server " + SERVER_ID + " started");
		// RP.4: which MineFantasy, Ponder, Flywheel and Create this server runs, and from which jar (Jar-in-Jar selection)
		for (String id : java.util.List.of("minefantasyreforged", "ponder", "flywheel", "create"))
			HarnessLog.line("[mfr-mods] server " + SERVER_ID + " " + id + " " + net.minecraftforge.fml.ModList.get().getModContainerById(id)
					.map(c -> c.getModInfo().getVersion() + " " + c.getModInfo().getOwningFile().getFile().getFileName())
					.orElse("absent"));
		// R7: bloomery lighting under open sky and under cover, in the ordinary overworld (server A only)
		if ("a".equals(SERVER_ID))
			HarnessBloomery.start(event.getServer());
		// R8 (V5): optional-mod integrations on every server (installed: their data inside the other mod; absent: off)
		HarnessCompat.start(event.getServer(), SERVER_ID);
	}

	/** Highest priority: before the mod's own login handler sends the player data */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void login(PlayerEvent.PlayerLoggedInEvent event)
	{
		if (!(event.getEntity() instanceof ServerPlayer player))
			return;
		player.getServer().getPlayerList().op(player.getGameProfile());
		PlayerData.get(player).addResearch(seed());
		HarnessLog.info("server " + SERVER_ID + ": " + player.getGameProfile().getName() + " joined, seeded " + seed());
	}

	private static String seed()
	{
		return "harness_seed_" + SERVER_ID;
	}

	@SubscribeEvent
	public static void commands(RegisterCommandsEvent event)
	{
		event.getDispatcher().register(Commands.literal("mfrharness").requires(source -> source.hasPermission(2))
				.then(Commands.literal("reset")
						.then(Commands.argument("research", StringArgumentType.word()).executes(ServerHarness::reset)
								.then(Commands.argument("fill", StringArgumentType.word()).executes(ServerHarness::reset))))
				.then(Commands.literal("slots").then(Commands.argument("id", StringArgumentType.word()).executes(ServerHarness::slots)))
				.then(Commands.literal("resync").executes(ServerHarness::resync))
				.then(Commands.literal("expect").then(Commands.argument("id", StringArgumentType.word())
						.then(Commands.literal("count").then(Commands.argument("item", ResourceLocationArgument.id())
								.then(Commands.argument("n", IntegerArgumentType.integer(0)).executes(ServerHarness::expectCount))))
						.then(Commands.literal("research").then(Commands.argument("name", StringArgumentType.word())
								.executes(ServerHarness::expectResearch)))
						.then(Commands.literal("stamina").executes(ServerHarness::expectStamina))
						.then(Commands.literal("example").executes(ServerHarness::expectExample))
						.then(Commands.literal("example-recipes").then(Commands.argument("client", StringArgumentType.word()).executes(ServerHarness::expectExampleRecipes)))
						.then(Commands.literal("overrides").then(Commands.argument("state", StringArgumentType.word()).executes(ServerHarness::expectOverrides)))
						.then(Commands.literal("slots").then(Commands.argument("client", StringArgumentType.word())
								.executes(ServerHarness::expectSlots))))));
	}

	/**
	 * Empty inventory (or with "partial": cobblestone in every other main slot, or "full": every main slot), an iron
	 * sword with damage 37 and a custom name in the off-hand, full stamina, the given research removed (and synced)
	 */
	private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		player.getInventory().clearContent();
		player.containerMenu.setCarried(ItemStack.EMPTY);
		for (ItemEntity entity : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(32)))
			entity.discard();
		String fill = "none";
		try
		{
			fill = StringArgumentType.getString(context, "fill");
		}
		catch (IllegalArgumentException absent)
		{
			// no fill argument
		}
		for (int i = 0; i < player.getInventory().items.size(); i++)
			if (fill.equals("full") || fill.equals("partial") && i % 2 == 0)
				player.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 1 + i));
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.setDamageValue(37);
		sword.setHoverName(net.minecraft.network.chat.Component.literal("harness blade"));
		player.setItemSlot(EquipmentSlot.OFFHAND, sword);
		Stamina.refill(player);
		String research = StringArgumentType.getString(context, "research");
		PlayerData.get(player).removeResearch(research);
		// the entry's skill levels, so the purchase requests in the flood are legitimate
		minefantasy.mfr.knowledge.KnowledgeEntry entry = minefantasy.mfr.knowledge.KnowledgeRegistry.get(research);
		if (entry != null)
			entry.getSkillRequirements().forEach((skill, level) -> minefantasy.mfr.knowledge.Skills.setLevel(player, skill, level));
		MFRNetwork.syncPlayerData(player);
		player.inventoryMenu.broadcastChanges();
		HarnessLog.info("server " + SERVER_ID + ": reset (" + fill + ")");
		return 1;
	}

	/** Diagnostics: the non-empty inventory slots as the server sees them (0-35 main, 36-39 armour, 40 off-hand) */
	private static int slots(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		HarnessLog.info("server " + SERVER_ID + " slots " + StringArgumentType.getString(context, "id") + ": " + slotList(player.getInventory()));
		return 1;
	}

	/** Diagnostics: resend the whole inventory menu to the client, as vanilla does when it suspects a desync */
	private static int resync(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		player.inventoryMenu.sendAllDataToRemote();
		HarnessLog.info("server " + SERVER_ID + ": inventory resent");
		return 1;
	}

	public static String slotHash(String slotList)
	{
		return Integer.toHexString(slotList.hashCode());
	}

	public static String slotList(net.minecraft.world.entity.player.Inventory inventory)
	{
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < inventory.getContainerSize(); i++)
			if (!inventory.getItem(i).isEmpty())
			{
				ItemStack stack = inventory.getItem(i);
				out.append(i).append('=').append(ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath()).append('x').append(stack.getCount());
				if (stack.getTag() != null)
					out.append('#').append(Integer.toHexString(stack.getTag().hashCode()));   // damage, name, enchantments...
				out.append(' ');
			}
		return out.length() == 0 ? "(empty)" : out.toString().trim();
	}

	private static int expectCount(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "id");
		ResourceLocation itemId = ResourceLocationArgument.getId(context, "item");
		Item item = ForgeRegistries.ITEMS.getValue(itemId);
		int expected = IntegerArgumentType.getInteger(context, "n");
		int held = 0;
		for (List<ItemStack> list : List.of(player.getInventory().items, player.getInventory().armor, player.getInventory().offhand))
			for (ItemStack stack : list)
				if (stack.is(item))
					held += stack.getCount();
		if (player.containerMenu.getCarried().is(item))
			held += player.containerMenu.getCarried().getCount();
		int dropped = 0;
		for (ItemEntity entity : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(32)))
			if (entity.getItem().is(item))
				dropped += entity.getItem().getCount();
		List<String> problems = new ArrayList<>();
		if (held + dropped != expected)
			problems.add(itemId + ": " + held + " held + " + dropped + " dropped, expected " + expected);
		HarnessLog.check(SERVER_ID + "-" + id, problems, itemId + " x" + expected);
		return 1;
	}

	/**
	 * R4-10: the client's slots must equal the server's, item data included. Commands are limited to 256 characters,
	 * so the client sends {@link #slotHash} of its {@link #slotList} and logs the list itself.
	 */
	private static int expectSlots(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "id");
		String client = StringArgumentType.getString(context, "client");
		String server = slotList(player.getInventory());
		List<String> problems = new ArrayList<>();
		if (!client.equals(slotHash(server)))
			problems.add("client slot hash " + client + " differs; server slots [" + server + "] (the client's list is in its log)");
		HarnessLog.check(SERVER_ID + "-" + id, problems, "client and server slots agree: " + server);
		return 1;
	}

	/** The server's own view of the harness datapack's overrides (see HarnessProbes.overrideState) */
	private static int expectOverrides(CommandContext<CommandSourceStack> context)
	{
		String id = StringArgumentType.getString(context, "id");
		String expected = StringArgumentType.getString(context, "state");
		String state = HarnessProbes.overrideState();
		List<String> problems = new ArrayList<>();
		if (!state.equals(expected))
			problems.add("server has " + state + ", expected " + expected);
		HarnessLog.check(SERVER_ID + "-" + id, problems, "server: datapack overrides " + expected);
		return 1;
	}

	/** R6: the example datapack as the server sees it (HarnessProbes.examplePack, with the server-only data) */
	private static int expectExample(CommandContext<CommandSourceStack> context)
	{
		String id = StringArgumentType.getString(context, "id");
		List<String> problems = HarnessProbes.examplePack(context.getSource().getServer().getRecipeManager(), true);
		HarnessLog.check(SERVER_ID + "-" + id, problems, "server: example datapack in effect");
		return 1;
	}

	/** R6: the client's example recipes (as a hash) equal the server's */
	private static int expectExampleRecipes(CommandContext<CommandSourceStack> context)
	{
		String id = StringArgumentType.getString(context, "id");
		String client = StringArgumentType.getString(context, "client");
		String server = HarnessProbes.exampleRecipeHash(context.getSource().getServer().getRecipeManager());
		List<String> problems = new ArrayList<>();
		if (!client.equals(server))
			problems.add("client example recipes " + client + ", server " + server);
		HarnessLog.check(SERVER_ID + "-" + id, problems, "client and server have the same example recipes (" + server + ")");
		return 1;
	}

	private static int expectResearch(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "id");
		String name = StringArgumentType.getString(context, "name");
		List<String> problems = new ArrayList<>();
		if (!PlayerData.get(player).hasResearch(name))
			problems.add("research " + name + " missing on the server");
		HarnessLog.check(SERVER_ID + "-" + id, problems, "research " + name);
		return 1;
	}

	private static int expectStamina(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
	{
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "id");
		float value = Stamina.getValue(player);
		float max = Stamina.getMax(player);
		List<String> problems = new ArrayList<>();
		if (Float.isNaN(value) || value < 0F || value > max)
			problems.add("stamina " + value + " outside 0.." + max);
		HarnessLog.check(SERVER_ID + "-" + id, problems, "stamina " + value + "/" + max);
		return 1;
	}
}
