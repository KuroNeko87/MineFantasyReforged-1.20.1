/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.common;

import net.minecraftforge.fml.ModList;

import java.util.function.BooleanSupplier;

/**
 * The optional mods MineFantasy talks to (docs/INTEGRATION_ROADMAP.md). Each is used only when it is installed and its
 * [compat] switch is on; none of them is required, JEI included. Ponder is bundled (Jar-in-Jar) but follows the same rule:
 * gameplay never depends on it.
 * <p>
 * Rule for every compat package: classes from another mod are referenced only from classes in
 * {@code minefantasy.mfr.compat.<mod>}, and those classes are reached only after {@link Mod#isActive()} says so (or
 * are discovered by the other mod itself, like JEI's {@code @JeiPlugin}). Nothing else in MineFantasy may name them.
 */
public final class Compat {

	public enum Mod {
		JEI("jei", () -> CompatConfig.JEI.get()),
		FARMERS_DELIGHT("farmersdelight", () -> CompatConfig.FARMERS_DELIGHT.get()),
		/** Data only (LSO's own formats), so there is no switch: override the files with a datapack to change them */
		LEGENDARY_SURVIVAL("legendarysurvivaloverhaul", () -> true),
		/** Not supported (I6 dropped): only detected, so one swing through several targets costs once (SwingGuard) */
		EPIC_FIGHT("epicfight", () -> true),
		BETTER_COMBAT("bettercombat", () -> CompatConfig.BETTER_COMBAT.get()),
		/** Bundled with MineFantasy (Jar-in-Jar), so normally always installed; client switch [compat] ponder */
		PONDER("ponder", () -> CompatConfig.PONDER.get());

		private final String modId;
		private final BooleanSupplier enabled;
		private Boolean loaded;

		Mod(String modId, BooleanSupplier enabled)
		{
			this.modId = modId;
			this.enabled = enabled;
		}

		public String modId()
		{
			return modId;
		}

		/** Installed (cached after the first look; the mod list doesn't change at runtime) */
		public boolean isLoaded()
		{
			if (loaded == null)
				loaded = ModList.get() != null && ModList.get().isLoaded(modId);
			return loaded;
		}

		/** Installed and switched on in the config. A config that isn't loaded yet counts as its default. */
		public boolean isActive()
		{
			if (!isLoaded())
				return false;
			try
			{
				return enabled.getAsBoolean();
			}
			catch (IllegalStateException notLoadedYet)
			{
				return true;
			}
		}
	}

	private Compat() {}
}
