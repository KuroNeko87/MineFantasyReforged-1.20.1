/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.common;

/**
 * Plain callbacks MineFantasy fires for integrations, so its own classes never name another mod's API. Integrations
 * set them while loading; client side only.
 */
public final class CompatHooks {

	/** The local player's research changed (player data arrived from the server) */
	public static Runnable researchChanged = () -> {};
	/** Heating, fuel and carbon data arrived from the server */
	public static Runnable smithingDataChanged = () -> {};

	private CompatHooks() {}
}
