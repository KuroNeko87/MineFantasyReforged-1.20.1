/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder;

import minefantasy.mfr.MineFantasyReforged;
import net.createmod.ponder.foundation.PonderIndex;

/**
 * Entry point of the Ponder integration (integration/08_PONDER_INTEGRATION.md). Called once from client setup, and
 * only when Ponder is installed and the client switch [compat] ponder is on (Compat.Mod.PONDER); nothing else in
 * MineFantasy names a Ponder class, so the game, servers included, runs the same without it.
 */
public final class MFRPonder {

	private MFRPonder() {}

	public static void register()
	{
		PonderIndex.addPlugin(new MFRPonderPlugin());
		MineFantasyReforged.LOG.info("Ponder integration active: {} scenes", MFRPonderScenes.SCENE_COUNT);
	}
}
