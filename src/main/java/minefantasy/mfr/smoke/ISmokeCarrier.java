/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.smoke;

/** A block entity that holds and passes on smoke: chimneys (1.12.2 api.refine.ISmokeCarrier) */
public interface ISmokeCarrier {

	int getSmoke();

	void setSmoke(int smoke);

	int getMaxSmoke();

	/** Extractor chimneys also draw smoke from sources next to them, not only from below */
	boolean canAbsorbIndirect();
}
