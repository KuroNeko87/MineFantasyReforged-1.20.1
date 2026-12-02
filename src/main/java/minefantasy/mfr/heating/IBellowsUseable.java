/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

/** Something bellows can blow into: the forge and the big furnace heater (1.12.2 IBellowsUseable) */
public interface IBellowsUseable {

	void onUsedWithBellows(float power);
}
