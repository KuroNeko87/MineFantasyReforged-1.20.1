/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import minefantasy.mfr.armour.ArmourDesign;
import minefantasy.mfr.armour.ArmourWeights;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.knowledge.KnowledgeRegistry;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.ResearchLogic;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.network.BalancePacket;
import minefantasy.mfr.network.DodgePacket;
import minefantasy.mfr.network.LevelUpPacket;
import minefantasy.mfr.network.MFRNetwork;
import minefantasy.mfr.network.RemoveOffhandPacket;
import minefantasy.mfr.network.ResearchPurchasePacket;
import minefantasy.mfr.network.StaminaSyncPacket;
import minefantasy.mfr.network.SyncPlayerDataPacket;
import minefantasy.mfr.stamina.ClientStamina;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.network.NetworkDirection;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Client half of the harness: a scripted player on a development client, against two dedicated servers running the
 * release jar (-Dmfr.harness.servers=hostA:port,hostB:port) and then a fresh singleplayer world. Steps run at the start
 * of each client tick, after the client has run its queued tasks, which is what the thread probes rely on.
 *
 * Server A and B carry deliberately different material sets: A overrides steel's hardness to 7.25; B overrides it to
 * 3.5 and disables bronze. Server A also has the datapack "mfr_harness_reload" (a forge fuel for dried kelp blocks,
 * armour weights for leather horse armour and, overriding a built-in entry, the turtle helmet, and a same-id
 * replacement of the coal forge fuel), switched off and on again with /datapack.
 */
public final class ClientHarness {

	private static final float STEEL_A = 7.25F;
	private static final float STEEL_B = 3.5F;

	private record Step(String name, int timeout, BooleanSupplier run) {}

	private static final Deque<Step> STEPS = new ArrayDeque<>();
	private static Step current;
	private static int ticksInStep;
	/** JEI runtimes handed out before the singleplayer world was created (J-jei waits for a newer one) */
	private static int jeiGenerationAtCreate;
	private static int totalTicks;
	private static boolean built;
	private static boolean finished;

	private static String serverA;
	private static String serverB;
	private static float baselineSteel;
	private static String spamResearch;
	private static Object probeState;
	private static int probeTries;
	private static List<String> probeProblems;
	private static int waitTicks;
	private static boolean sawDeath;

	private ClientHarness() {}

	@SubscribeEvent
	public static void tick(TickEvent.ClientTickEvent event)
	{
		if (event.phase != TickEvent.Phase.START || finished)
			return;
		if (!built)
		{
			built = true;
			String[] servers = System.getProperty("mfr.harness.servers", "localhost:25611,localhost:25612").split(",");
			serverA = servers[0];
			serverB = servers.length > 1 ? servers[1] : servers[0];
			build();
		}
		if (++totalTicks > 20 * 60 * 15)
		{
			HarnessLog.line("[mfr-net] FAIL client-watchdog: scenario still running after 15 minutes, at step " + (current == null ? "-" : current.name()));
			finish();
			return;
		}
		if (current == null)
		{
			current = STEPS.poll();
			ticksInStep = 0;
			if (current == null)
			{
				finish();
				return;
			}
		}
		ticksInStep++;
		boolean done;
		try
		{
			done = current.run().getAsBoolean();
		}
		catch (Throwable t)
		{
			HarnessLog.line("[mfr-net] FAIL client-step-" + current.name() + ": threw " + t);
			done = true;
		}
		if (!done && ticksInStep > current.timeout())
		{
			HarnessLog.line("[mfr-net] FAIL client-step-" + current.name() + ": timed out after " + current.timeout() + " ticks");
			done = true;
		}
		if (done)
			current = null;
	}

	private static Minecraft mc()
	{
		return Minecraft.getInstance();
	}

	private static void add(String name, int timeout, BooleanSupplier run)
	{
		STEPS.add(new Step(name, timeout, run));
	}

	private static void wait(String name, int ticks)
	{
		add(name, ticks + 5, () -> ticksInStep >= ticks);
	}

	private static void command(String name, String command)
	{
		add(name, 5, () -> {
			mc().player.connection.sendCommand(command);
			return true;
		});
	}

	// -----------------------------------------------------------------------------------------------------------------

	private static void build()
	{
		// -Dmfr.harness.mode=start (RP.4, PC-12): a client built without Ponder only has to start; no servers, no world
		boolean startOnly = "start".equals(System.getProperty("mfr.harness.mode"));
		add("title", 20 * 60 * 5, () -> {
			if (mc().screen != null && mc().screen.getClass().getSimpleName().contains("Onboarding"))
				mc().setScreen(new TitleScreen(true));
			if (!(mc().screen instanceof TitleScreen))
				return false;
			mc().options.pauseOnLostFocus = false;
			baselineSteel = CustomMaterialRegistry.getMaterial("steel").getHardness();
			HarnessLog.check("client-start", List.of(), "title screen reached, steel hardness " + baselineSteel);
			return true;
		});
		if (startOnly)
		{
			add("no-ponder", 5, () -> {
				List<String> problems = new ArrayList<>();
				if (net.minecraftforge.fml.ModList.get().isLoaded("ponder"))
					problems.add("Ponder is loaded, but this client was started without it");
				if (minefantasy.mfr.compat.common.Compat.Mod.PONDER.isActive())
					problems.add("the Ponder integration reports itself active");
				HarnessLog.check("client-no-ponder", problems, "MineFantasy started without Ponder");
				return true;
			});
			return;
		}

		// ---- server A
		connect("a", serverA);
		command("a-peaceful", "difficulty peaceful");
		wait("a-settle", 60);
		add("a-login-sync", 5, () -> {
			HarnessLog.check("login-sync", hasResearch("harness_seed_a") ? List.of()
					: List.of("research seeded before the login sync is missing on the client"), "server A's login data on the client");
			return true;
		});
		probes();
		add("a-kill", 5, () -> {
			mc().player.connection.sendCommand("kill @s");
			return true;
		});
		respawn("a-respawn");
		wait("a-respawn-settle", 60);
		add("a-respawn-sync", 5, () -> {
			HarnessLog.check("respawn-sync", hasResearch("harness_seed_a") ? List.of()
					: List.of("research missing on the client after respawning"), "research kept on the client through a respawn");
			return true;
		});
		command("a-to-nether", "execute in minecraft:the_nether run tp @s 0 128 0");
		add("a-in-nether", 400, () -> mc().level != null && mc().level.dimension() == Level.NETHER && mc().player != null);
		wait("a-nether-settle", 60);
		add("a-dimension-sync", 5, () -> {
			HarnessLog.check("dimension-sync", hasResearch("harness_seed_a") ? List.of()
					: List.of("research missing on the client after changing dimension"), "research kept on the client through a dimension change");
			return true;
		});
		command("a-kill-2", "kill @s");
		respawn("a-respawn-2");
		wait("a-overworld-settle", 60);
		reload();
		flood();
		disconnectDuringFlood();
		add("a-materials", 5, () -> {
			List<String> problems = new ArrayList<>();
			steel(problems, STEEL_A, "server A");
			if (CustomMaterialRegistry.getMaterial("bronze") == CustomMaterialRegistry.NONE)
				problems.add("bronze missing on server A");
			HarnessLog.check("materials-server-a", problems, "server A's material table on the client");
			return true;
		});
		command("a-stop", "stop");
		add("a-left", 600, () -> mc().level == null);

		// ---- server B
		connect("b", serverB);
		wait("b-settle", 60);
		add("b-checks", 5, () -> {
			HarnessLog.check("b-no-stale-research", hasResearch("harness_seed_a") ? List.of("server A's research still on the client")
					: List.of(), "nothing from server A");
			HarnessLog.check("login-sync-b", hasResearch("harness_seed_b") ? List.of()
					: List.of("research seeded before the login sync is missing on the client"), "server B's login data on the client");
			List<String> problems = new ArrayList<>();
			steel(problems, STEEL_B, "server B");
			if (CustomMaterialRegistry.getMaterial("bronze") != CustomMaterialRegistry.NONE)
				problems.add("bronze is disabled on server B but still defined on the client");
			int bronze = tabStacks("bronze");
			if (bronze > 0)
				problems.add(bronze + " bronze items still in the creative tabs on server B");
			HarnessLog.check("materials-server-b", problems, "server B's material table on the client, nothing kept from A");
			return true;
		});
		awaitExample("example-initial");
		command("example-reload", "reload");
		wait("example-reload-settle", 100);
		awaitExample("example-reload");
		command("b-stop", "stop");
		add("b-left", 600, () -> mc().level == null);

		// ---- singleplayer: the client's own definitions again, nothing left from either server
		add("sp-create", 20, () -> {
			jeiGenerationAtCreate = net.minecraftforge.fml.ModList.get().isLoaded("jei") ? HarnessJei.generation() : 0;
			if (mc().screen == null || mc().level != null)
				mc().setScreen(new TitleScreen());
			String name = "mfr_harness_sp_" + System.currentTimeMillis();
			mc().createWorldOpenFlows().createFreshLevel(name,
					new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
					new WorldOptions(WorldOptions.randomSeed(), false, false), WorldPresets::createNormalWorldDimensions);
			return true;
		});
		add("sp-joined", 20 * 60 * 3, () -> mc().player != null && mc().level != null);
		wait("sp-settle", 60);
		add("sp-checks", 5, () -> {
			List<String> problems = new ArrayList<>();
			if (CustomMaterialRegistry.getMaterial("steel").getHardness() != baselineSteel)
				problems.add("steel hardness " + CustomMaterialRegistry.getMaterial("steel").getHardness() + " in singleplayer, the client's own value is " + baselineSteel);
			if (CustomMaterialRegistry.getMaterial("bronze") == CustomMaterialRegistry.NONE)
				problems.add("bronze missing in singleplayer");
			if (tabStacks("bronze") == 0)
				problems.add("no bronze items in the creative tabs in singleplayer");
			for (String seed : List.of("harness_seed_a", "harness_seed_b"))
				if (hasResearch(seed))
					problems.add(seed + " present in a new singleplayer world");
			HarnessLog.check("singleplayer-defaults", problems, "client definitions restored, steel " + baselineSteel);
			return true;
		});
		// RP.4: MineFantasy's Ponder scenes registered, schematics valid, every scene played to its end (in a world)
		add("ponder-scenes", 5, () -> {
			if (!net.minecraftforge.fml.ModList.get().isLoaded("ponder"))
			{
				HarnessLog.check("ponder-scenes", List.of("Ponder is not loaded on the development client"), "");
				return true;
			}
			StringBuilder summary = new StringBuilder();
			HarnessLog.check("ponder-scenes", HarnessPonder.check(summary), summary.toString());
			return true;
		});
		// R8 (J-jei): JEI shows every MineFantasy recipe of this world. Waits for the JEI runtime of this world (one
		// handed out after the world was created) and for the counts to settle, at most 60 seconds, then checks
		add("jei-recipes", 20 * 60 + 5, () -> {
			if (!net.minecraftforge.fml.ModList.get().isLoaded("jei"))
			{
				HarnessLog.check("jei-recipes", List.of("JEI is not loaded on the development client"), "");
				return true;
			}
			if (ticksInStep < 20 * 60 && !(HarnessJei.ready() && HarnessJei.generation() > jeiGenerationAtCreate && HarnessJei.settled()))
				return false;
			StringBuilder summary = new StringBuilder();
			List<String> problems = new ArrayList<>();
			if (HarnessJei.generation() <= jeiGenerationAtCreate)
				problems.add("JEI did not start for the singleplayer world within 60 seconds");
			else
				problems.addAll(HarnessJei.check(summary));
			HarnessLog.check("jei-recipes", problems, summary.toString());
			return true;
		});
		add("sp-leave", 20 * 30, () -> {
			mc().level.disconnect();
			mc().clearLevel(new GenericDirtMessageScreen(Component.literal("Leaving")));
			mc().setScreen(new TitleScreen());
			return true;
		});
	}

	private static void connect(String id, String address)
	{
		add(id + "-connect", 20, () -> {
			ConnectScreen.startConnecting(new TitleScreen(), mc(), ServerAddress.parseString(address), new ServerData("mfr-harness-" + id, address, false), false);
			return true;
		});
		add(id + "-joined", 20 * 90, () -> {
			if (mc().player == null || mc().level == null)
				return false;
			HarnessLog.check(id + "-join", List.of(), "joined " + address);
			return true;
		});
	}

	/** Waits for the death that a /kill just caused, respawns, then waits until the new player has been alive 40 ticks */
	private static void respawn(String name)
	{
		add(name + "-reset", 5, () -> {
			sawDeath = false;
			waitTicks = 0;
			return true;
		});
		add(name, 400, () -> {
			if (mc().player == null)
				return false;
			if (mc().player.isDeadOrDying() || mc().screen instanceof DeathScreen)
			{
				if (!mc().player.isAlive() || mc().screen instanceof DeathScreen)
				{
					mc().player.respawn();
					mc().setScreen(null);
				}
				sawDeath = true;
				waitTicks = 0;
				return false;
			}
			return sawDeath && ++waitTicks > 40 && mc().player.isAlive();
		});
	}

	// ---- thread probes for the five client-bound handlers ----------------------------------------------------------

	/**
	 * Each probe delivers one real server-to-client packet through the client's connection from another thread, while
	 * the client thread waits. A handler that queues its work cannot have changed anything when that thread returns;
	 * the change must then be visible at the start of the next tick. A server update can overwrite a probe value
	 * between the two checks, so a probe is tried up to three times before "never applied" counts.
	 */
	private static void probes()
	{
		probe("stamina", () -> {
			float before = ClientStamina.max;
			deliverOffThread(new StaminaSyncPacket(ClientStamina.value, 777F, ClientStamina.bonus, ClientStamina.flash, ClientStamina.fat, ClientStamina.eatDelay));
			probeState = before;
			return ClientStamina.max == 777F;
		}, () -> ClientStamina.max == 777F, () -> ClientStamina.max = (Float) probeState);
		probe("balance", () -> {
			float before = ClientStamina.balancePitch;
			deliverOffThread(new BalancePacket(50F));
			probeState = before;
			return ClientStamina.balancePitch > before + 1F;
		}, () -> ClientStamina.balancePitch > (Float) probeState + 1F, () -> ClientStamina.balancePitch = ClientStamina.balanceYaw = 0F);
		probe("player-data", () -> {
			CompoundTag original = PlayerData.get(mc().player).save();
			PlayerData copy = new PlayerData();
			copy.load(original);
			copy.addResearch("harness_thread_probe");
			probeState = original;
			deliverOffThread(new SyncPlayerDataPacket(copy.save()));
			return hasResearch("harness_thread_probe");
		}, () -> hasResearch("harness_thread_probe"), () -> PlayerData.get(mc().player).load((CompoundTag) probeState));
		probe("level-up", () -> {
			int before = chatSize();
			probeState = before;
			deliverOffThread(new LevelUpPacket(Skill.values()[0], 99));
			return chatSize() != before;
		}, () -> chatSize() > (Integer) probeState, () -> {});
		probe("smithing-data", () -> {
			probeState = new SmithingData.SyncPacket(List.copyOf(SmithingData.getFuels()), List.copyOf(SmithingData.getHeatables()),
					List.copyOf(SmithingData.getCarbon()), List.copyOf(SmithingData.getBlastFuels()));
			if (SmithingData.getHeatables().isEmpty())
				throw new IllegalStateException("no heating data on the client to probe with");
			deliverOffThread(new SmithingData.SyncPacket(List.of(), List.of(), List.of(), List.of()));
			return SmithingData.getHeatables().isEmpty();
		}, () -> SmithingData.getHeatables().isEmpty(), () -> deliverHere(probeState));
	}

	private static void probe(String name, BooleanSupplier deliverAndCheckEarly, BooleanSupplier applied, Runnable restore)
	{
		String id = "client-thread-" + name;
		add("probe-" + name + "-start", 5, () -> {
			probeTries = 0;
			probeProblems = new ArrayList<>();
			return true;
		});
		for (int attempt = 0; attempt < 3; attempt++)
		{
			add("probe-" + name + "-deliver", 5, () -> {
				if (probeProblems == null)
					return true;
				probeTries++;
				if (deliverAndCheckEarly.getAsBoolean())
					probeProblems.add("applied on the network thread, before the client thread ran");
				return true;
			});
			add("probe-" + name + "-check", 5, () -> {
				if (probeProblems == null)
					return true;
				boolean ok = applied.getAsBoolean();
				restore.run();
				if (ok || !probeProblems.isEmpty())
				{
					HarnessLog.check(id, probeProblems, "handled on the client thread at the next tick");
					probeProblems = null;
				}
				else if (probeTries >= 3)
				{
					probeProblems.add("never applied (3 tries)");
					HarnessLog.check(id, probeProblems, "");
					probeProblems = null;
				}
				return true;
			});
			wait("probe-" + name + "-gap", 2);
		}
	}

	@SuppressWarnings("unchecked")
	private static void deliverOffThread(Object message)
	{
		Packet<ClientGamePacketListener> packet = (Packet<ClientGamePacketListener>) MFRNetwork.CHANNEL.toVanillaPacket(message, NetworkDirection.PLAY_TO_CLIENT);
		ClientPacketListener listener = mc().getConnection();
		Throwable[] thrown = new Throwable[1];
		Thread thread = new Thread(() -> {
			try
			{
				packet.handle(listener);
			}
			catch (Throwable t)
			{
				thrown[0] = t;
			}
		}, "mfr-harness-netty");
		thread.start();
		try
		{
			thread.join(10_000L);
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
		}
		if (thrown[0] != null)
			throw new IllegalStateException("delivery threw", thrown[0]);
	}

	@SuppressWarnings("unchecked")
	private static void deliverHere(Object message)
	{
		Packet<ClientGamePacketListener> packet = (Packet<ClientGamePacketListener>) MFRNetwork.CHANNEL.toVanillaPacket(message, NetworkDirection.PLAY_TO_CLIENT);
		packet.handle(mc().getConnection());
	}

	private static int chatSize()
	{
		List<?> messages = ObfuscationReflectionHelper.getPrivateValue(ChatComponent.class, mc().gui.getChat(), "allMessages");
		return messages == null ? -1 : messages.size();
	}

	// ---- /reload ------------------------------------------------------------------------------------------------------

	private static void reload()
	{
		add("reload-initial", 5, () -> {
			HarnessLog.check("reload-initial", kelpFuel() ? List.of() : List.of("forge fuel from the server's datapack missing on the client"), "datapack fuel synced on join");
			return true;
		});
		awaitOverrides("overrides-initial", true);
		command("reload-disable", "datapack disable \"file/mfr_harness_reload\"");
		add("reload-disabled", 600, () -> {
			if (kelpFuel())
				return false;
			HarnessLog.check("reload-disable", List.of(), "fuel removed on the client after /datapack disable");
			return true;
		});
		awaitOverrides("overrides-disable", false);
		command("reload-enable", "datapack enable \"file/mfr_harness_reload\"");
		add("reload-enabled", 600, () -> {
			if (!kelpFuel())
				return false;
			HarnessLog.check("reload-enable", List.of(), "fuel back on the client after /datapack enable");
			return true;
		});
		awaitOverrides("overrides-reload", true);
	}

	private static boolean kelpFuel()
	{
		SmithingData.ForgeFuel fuel = SmithingData.getFuel(new ItemStack(Items.DRIED_KELP_BLOCK));
		return fuel != null && fuel.duration() == 123F && fuel.temperature() == 456;
	}

	/**
	 * R6: the example datapack installed on server B (from the release zip): waits up to 100 ticks for the client to
	 * show it, checks the client, then has the server check itself and compare its example recipes with the client's.
	 */
	private static void awaitExample(String id)
	{
		add(id, 120, () -> {
			List<String> problems = HarnessProbes.examplePack(mc().level.getRecipeManager(), false);
			if (!problems.isEmpty() && ticksInStep < 100)
				return false;
			HarnessLog.check(id, problems, "client: example datapack in effect (recipes as JEI sees them, synced data maps, material)");
			mc().player.connection.sendCommand("mfrharness expect " + id + " example");
			mc().player.connection.sendCommand("mfrharness expect " + id + "-recipes example-recipes " + HarnessProbes.exampleRecipeHash(mc().level.getRecipeManager()));
			return true;
		});
	}

	/**
	 * Waits up to 100 ticks for the client to show the expected state (the packets may be handled a tick apart), then
	 * checks it here and asks the server to check its own state, so a sync fault and a server-side value differ.
	 */
	private static void awaitOverrides(String id, boolean present)
	{
		String expected = present ? "present" : "absent";
		add(id, 120, () -> {
			String state = HarnessProbes.overrideState();
			if (!state.equals(expected) && ticksInStep < 100)
				return false;
			HarnessLog.check(id, state.equals(expected) ? List.of() : List.of("client shows " + state + ", expected " + expected),
					"client: datapack overrides " + expected);
			mc().player.connection.sendCommand("mfrharness expect " + id + " overrides " + expected);
			return true;
		});
	}

	/**
	 * Off-hand removals interleaved with vanilla hand swaps, research purchases and dodges for 60 ticks. Consistency
	 * checks only: a race may or may not show up in a given run, so passing here proves nothing on its own (see
	 * docs/audits/R4_NETWORK_AUDIT.md §5).
	 */
	private static void flood()
	{
		add("flood-pick", 5, () -> {
			spamResearch = pickResearch();
			if (spamResearch == null)
				throw new IllegalStateException("no purchasable research entry for the flood");
			mc().player.connection.sendCommand("mfrharness reset " + spamResearch);
			return true;
		});
		wait("flood-reset-settle", 20);
		add("flood", 70, () -> {
			if (spamResearch == null)
				return true;
			for (int i = 0; i < 2; i++)
			{
				MFRNetwork.sendToServer(new RemoveOffhandPacket());
				swapHands();
			}
			MFRNetwork.sendToServer(new ResearchPurchasePacket(spamResearch));
			MFRNetwork.sendToServer(new DodgePacket(-1));
			return ticksInStep >= 60;
		});
		wait("flood-settle", 60);
		add("flood-expect", 5, () -> {
			mc().player.connection.sendCommand("mfrharness expect flood-items count minecraft:iron_sword 1");
			mc().player.connection.sendCommand("mfrharness expect flood-research research " + spamResearch);
			mc().player.connection.sendCommand("mfrharness expect flood-stamina stamina");
			int swords = clientSwords();
			HarnessLog.check("flood-client-view", swords == 1 ? List.of() : List.of("client shows " + swords + " iron swords, expected 1"),
					"client inventory agrees without a resend");
			expectSlots("flood-slots");
			return true;
		});
		wait("flood-expect-settle", 20);
		single("partial");
		single("full");
	}

	/** R4-10: one removal with a partly filled or full inventory; client and server must agree slot for slot, item data included */
	private static void single(String fill)
	{
		add("single-" + fill + "-reset", 5, () -> {
			mc().player.connection.sendCommand("mfrharness reset " + spamResearch + " " + fill);
			return true;
		});
		wait("single-" + fill + "-reset-settle", 20);
		add("single-" + fill, 5, () -> {
			MFRNetwork.sendToServer(new RemoveOffhandPacket());
			return true;
		});
		wait("single-" + fill + "-settle", 20);
		add("single-" + fill + "-expect", 5, () -> {
			mc().player.connection.sendCommand("mfrharness expect single-" + fill + "-items count minecraft:iron_sword 1");
			expectSlots("single-" + fill + "-slots");
			boolean offhandEmpty = mc().player.getOffhandItem().isEmpty();
			HarnessLog.check("single-" + fill + "-client-view", offhandEmpty ? List.of() : List.of("client off-hand still shows " + mc().player.getOffhandItem()),
					"off-hand emptied on the client");
			return true;
		});
		wait("single-" + fill + "-expect-settle", 20);
	}

	/** A burst of requests, then leave at once; rejoin and check that nothing was lost or doubled */
	private static void disconnectDuringFlood()
	{
		add("cut-reset", 5, () -> {
			mc().player.connection.sendCommand("mfrharness reset " + spamResearch);
			return true;
		});
		wait("cut-reset-settle", 20);
		add("cut", 5, () -> {
			if (spamResearch == null)
				return true;
			for (int i = 0; i < 40; i++)
			{
				MFRNetwork.sendToServer(new RemoveOffhandPacket());
				swapHands();
			}
			for (int i = 0; i < 10; i++)
				MFRNetwork.sendToServer(new ResearchPurchasePacket(spamResearch));
			mc().level.disconnect();
			mc().clearLevel();
			mc().setScreen(new TitleScreen());
			return true;
		});
		wait("cut-gap", 40);
		connect("a2", serverA);
		wait("a2-settle", 60);
		add("cut-expect", 5, () -> {
			mc().player.connection.sendCommand("mfrharness expect cut-items count minecraft:iron_sword 1");
			int swords = clientSwords();
			HarnessLog.check("cut-client-view", swords == 1 ? List.of() : List.of("client shows " + swords + " iron swords after rejoining, expected 1"),
					"item kept once across the disconnect");
			expectSlots("cut-slots");
			return true;
		});
		wait("cut-expect-settle", 20);
	}

	/** Asks the server to compare its slots with the client's (sent as a hash); the client's list goes to the log */
	private static void expectSlots(String id)
	{
		String slots = ServerHarness.slotList(mc().player.getInventory());
		HarnessLog.info("client slots " + id + ": " + slots);
		mc().player.connection.sendCommand("mfrharness expect " + id + " slots " + ServerHarness.slotHash(slots));
	}

	private static void swapHands()
	{
		mc().getConnection().send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
	}

	private static int clientSwords()
	{
		int total = 0;
		for (List<ItemStack> list : List.of(mc().player.getInventory().items, mc().player.getInventory().offhand))
			for (ItemStack stack : list)
				if (stack.is(Items.IRON_SWORD))
					total += stack.getCount();
		return total;
	}

	private static String pickResearch()
	{
		for (KnowledgeEntry entry : KnowledgeRegistry.getAll())
			if (ResearchLogic.isEasy(entry) && !ResearchLogic.isPreUnlocked(entry) && ResearchLogic.canUnlock(mc().player, entry))
				return entry.getName();   // its skill levels are granted by /mfrharness reset on the server
		return null;
	}

	// ---- helpers --------------------------------------------------------------------------------------------------------

	private static boolean hasResearch(String name)
	{
		return mc().player != null && PlayerData.get(mc().player).hasResearch(name);
	}

	private static void steel(List<String> problems, float expected, String where)
	{
		float hardness = CustomMaterialRegistry.getMaterial("steel").getHardness();
		if (hardness != expected)
			problems.add("steel hardness " + hardness + " on " + where + ", the server defines " + expected);
	}

	/** Items of the given material in the mod's creative tabs, as the game would show them now */
	private static int tabStacks(String material)
	{
		Minecraft mc = mc();
		CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(),
				mc.options.operatorItemsTab().get() && mc.player.canUseGameMasterBlocks(), mc.level.registryAccess());
		int count = 0;
		for (Map.Entry<net.minecraft.resources.ResourceKey<CreativeModeTab>, CreativeModeTab> tab : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet())
			if (tab.getKey().location().getNamespace().equals("minefantasyreforged"))
				for (ItemStack stack : tab.getValue().getDisplayItems())
				{
					CustomMaterial main = MaterialHelper.getMain(stack);
					if (main != null && material.equals(main.getName()))
						count++;
				}
		return count;
	}

	private static void finish()
	{
		finished = true;
		HarnessLog.line("[mfr-net] DONE client scenario");
		mc().stop();
	}
}
