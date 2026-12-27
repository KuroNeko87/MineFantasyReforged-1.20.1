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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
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
		return player;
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
