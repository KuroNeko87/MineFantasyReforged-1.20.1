/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

/** A block entity that hot items can be quenched in (1.12.2 api.heating.IQuenchBlock) */
public interface IQuenchBlock {

	/** Can something be quenched here right now (no side effects) */
	boolean canQuench();

	/**
	 * Quench an item (uses up some water).
	 *
	 * @return 0 success, 1-100 percent durability lost, below 0 failed
	 */
	float quench();
}
