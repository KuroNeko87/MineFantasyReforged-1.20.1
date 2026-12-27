/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest.reference;

/**
 * The 1.12.2 dodge cost before decay modifiers, line for line from CombatMechanics.initDodge (v0.3.9):
 * <pre>
 * int cost = (int) ((type == 0 ? 15 : 10) * (bulk + 1));
 * if (offhand is a shield) cost += ConfigStamina.dodgeShieldCost;   // int
 * cost *= ConfigStamina.dodgeCostModifier;                           // float, compound assignment rounds down
 * </pre>
 * The result then goes through ItemWeaponMFR.tryPerformAbility, which applies the decay modifiers.
 */
public final class UpstreamDodge {

	private UpstreamDodge() {}

	public static float cost(float bulk, boolean shield, int shieldCost, float modifier, int type)
	{
		int cost = (int) ((type == 0 ? 15 : 10) * (bulk + 1));
		if (shield)
			cost += shieldCost;
		cost *= modifier;
		return cost;
	}
}
