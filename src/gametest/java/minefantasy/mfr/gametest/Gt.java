/*=============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.ICustomPacket;
import net.minecraftforge.network.NetworkDirection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.UUID;

/**
 * Shared GameTest helpers. Every result is also logged with the marker "[mfr-gt]" so tools/verify/verify-mfr.ps1 can
 * list passes, failures and the tests that wait for R5 (docs/TEST_MATRIX.md, GameTests).
 * <ul>
 * <li>{@link #check}: a regular test; problems fail it.</li>
 * <li>{@link #pending}: a regression test for a known finding fixed in R5 (registered with required = false). It is
 * expected to fail until the fix ("R5-PENDING"); once it passes it logs "R5-PENDING-PASSES" and becomes required.</li>
 * </ul>
 * Expected values come from the 1.12.2 source (cited per test), never from the port's own code or data.
 */
public final class Gt {

	public static final Logger LOG = LoggerFactory.getLogger("MFR-GameTest");

	private Gt() {}

	public static void check(GameTestHelper helper, String test, List<String> problems, String summary)
	{
		if (problems.isEmpty())
		{
			LOG.info("[mfr-gt] PASS {} ({})", test, summary);
			helper.succeed();
			return;
		}
		for (String problem : problems)
			LOG.warn("[mfr-gt] FAIL {}: {}", test, problem);
		helper.fail(test + ": " + problems.size() + " problem(s), first: " + problems.get(0));
	}

	public static void pending(GameTestHelper helper, String finding, List<String> problems)
	{
		if (problems.isEmpty())
		{
			LOG.info("[mfr-gt] R5-PENDING-PASSES {} (fixed: make this test required)", finding);
			helper.succeed();
			return;
		}
		for (String problem : problems)
			LOG.info("[mfr-gt] R5-PENDING {}: {}", finding, problem);
		helper.fail("R5-PENDING " + finding + ": " + problems.get(0));
	}

	/**
	 * A server player that is really in the world, with a connection backed by an embedded channel: unlike
	 * GameTestHelper.makeMockServerPlayerInLevel (a connection without a channel), Forge's networking can send it
	 * packets. Remove it with {@link #remove} when the test is done.
	 */
	public static ServerPlayer serverPlayer(GameTestHelper helper)
	{
		ServerLevel level = helper.getLevel();
		ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "mfr-gt-player"));
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player);
		// The GameTest world's default game mode is creative, which the stamina system and item handouts skip
		player.setGameMode(GameType.SURVIVAL);
		// whatever the login handed out (the research book) is not part of any test
		player.getInventory().clearContent();
		Vec3 pos = helper.absoluteVec(new Vec3(2.5, 1, 2.5));
		player.teleportTo(level, pos.x, pos.y, pos.z, 0F, 0F);
		drainOutbound(player);
		return player;
	}

	/** A real disconnect, as when the client's connection closes (saves and removes the player) */
	public static void disconnect(ServerPlayer player)
	{
		player.connection.onDisconnect(Component.literal("mfr-gt disconnect"));
	}

	public static EmbeddedChannel channel(ServerPlayer player)
	{
		return (EmbeddedChannel) player.connection.connection.channel();
	}

	/**
	 * Delivers a client-to-server mod packet the way Netty does: through the player's connection, from a thread that
	 * is not the server thread, while the server thread waits here. Forge then decodes and dispatches it exactly as
	 * for a real client. A handler that queues its work with enqueueWork cannot have changed anything when this
	 * returns; one that works directly has already done it.
	 *
	 * @return what the delivering thread threw, or null
	 */
	public static Throwable receiveOffThread(ServerPlayer player, Object message)
	{
		return receiveRawOffThread(player, MFRNetwork.CHANNEL.toVanillaPacket(message, NetworkDirection.PLAY_TO_SERVER));
	}

	public static Throwable receiveRawOffThread(ServerPlayer player, Packet<?> packet)
	{
		EmbeddedChannel channel = channel(player);
		AtomicReference<Throwable> thrown = new AtomicReference<>();
		Thread thread = new Thread(() -> {
			try
			{
				// the embedded event loop may only queue the read: run it here, on this thread, as Netty would
				channel.writeInbound(packet);
				channel.runPendingTasks();
			}
			catch (Throwable t)
			{
				thrown.set(t);
			}
		}, "mfr-gt-netty");
		thread.start();
		try
		{
			thread.join(10_000L);
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
		}
		if (thread.isAlive())
			return new IllegalStateException("delivering thread still running after 10 s");
		return thrown.get();
	}

	/**
	 * Harness self-check for the thread tests: delivers the test-only probe packet the same way and confirms Forge
	 * handled it on the delivering thread. If not, a thread test would prove nothing, so it must fail as a harness
	 * problem instead of reporting a result.
	 *
	 * @return null when off-thread delivery works, otherwise what went wrong
	 */
	public static String offThreadDeliveryProblem(ServerPlayer player)
	{
		if (GtProbe.channel == null)
			return "probe channel not registered";
		GtProbe.lastThread = null;
		Throwable thrown = receiveRawOffThread(player, GtProbe.channel.toVanillaPacket(new GtProbe.Probe(), NetworkDirection.PLAY_TO_SERVER));
		if (thrown != null)
			return "probe delivery threw " + thrown;
		if (!"mfr-gt-netty".equals(GtProbe.lastThread))
			return "probe handled on thread " + GtProbe.lastThread + ", not on the delivering thread";
		return null;
	}

	/** Everything the server sent this player since the last call */
	public static List<Object> drainOutbound(ServerPlayer player)
	{
		EmbeddedChannel channel = channel(player);
		channel.runPendingTasks();
		List<Object> out = new ArrayList<>();
		Object message;
		while ((message = channel.readOutbound()) != null)
			out.add(message);
		return out;
	}

	/** Discriminator of a packet on the mod's channel, or -1 for any other packet */
	public static int mfrIndex(Object packet)
	{
		if (packet instanceof ICustomPacket<?> custom && MineFantasyReforged.id("main").equals(custom.getName()))
		{
			var data = custom.getInternalData();
			return data.getUnsignedByte(data.readerIndex());
		}
		return -1;
	}

	/** The discriminator the mod's channel uses for this message type */
	public static int indexOf(Object message, NetworkDirection direction)
	{
		return mfrIndex(MFRNetwork.CHANNEL.toVanillaPacket(message, direction));
	}

	public static void remove(ServerPlayer player)
	{
		player.getServer().getPlayerList().remove(player);
	}

	public static boolean near(float actual, float expected)
	{
		return Math.abs(actual - expected) <= 1.0E-4F * Math.max(1F, Math.abs(expected));
	}
}
