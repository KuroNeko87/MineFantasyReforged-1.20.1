/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

/**
 * Something that heats the block above it: forges and firepits under a stove or oven (1.12.2 IHeatSource)
 */
public interface IHeatSource {

	/** Heat given off now, in degrees; 0 when out */
	int getHeat();
}
