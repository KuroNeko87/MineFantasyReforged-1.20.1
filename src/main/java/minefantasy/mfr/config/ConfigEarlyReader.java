/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.config;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads the few common options that are needed during mod construction (before Forge loads configs) straight from the
 * TOML file. Values changed in game only apply after a restart, which matches 1.12.2.
 */
final class ConfigEarlyReader {

	private static Set<String> disabledMaterials;

	private ConfigEarlyReader() {}

	static Set<String> disabledMaterials()
	{
		if (disabledMaterials == null)
		{
			disabledMaterials = new HashSet<>();
			Path file = FMLPaths.CONFIGDIR.get().resolve(MineFantasyReforged.MOD_ID + "-common.toml");
			if (Files.exists(file))
			{
				try (CommentedFileConfig config = CommentedFileConfig.of(file))
				{
					config.load();
					List<?> list = config.get("materials.disabled");
					if (list != null)
						for (Object entry : list)
							disabledMaterials.add(String.valueOf(entry).toLowerCase());
				}
				catch (Exception e)
				{
					MineFantasyReforged.LOG.warn("Could not read {} early, all materials stay enabled", file, e);
				}
			}
		}
		return disabledMaterials;
	}
}
