/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import com.electronwill.nightconfig.core.file.FileWatcher;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * RC-02: several GameTests switch common config values and restore them in the same tick. Forge saves every change to
 * the config file and its file watcher then reloads that file on another thread, which can put a value back while a
 * test is running (run 20261228-130715: blastFurnaceOutputWithoutCrucible saw hardcore ingots on after switching
 * them off; the log shows the reload in that second). In the development server only, MineFantasy's common config
 * file is no longer watched, so the values the tests set stay set. Nothing of this is in the released jar.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GtConfigWatch {

	private GtConfigWatch() {}

	@SubscribeEvent
	public static void serverStarting(ServerStartingEvent event)
	{
		FileWatcher.defaultInstance().removeWatch(FMLPaths.CONFIGDIR.get().resolve(MineFantasyReforged.MOD_ID + "-common.toml"));
		Gt.LOG.info("[mfr-gt] config file watch removed for the GameTests (RC-02)");
	}
}
