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
 * The result then goes through ItemWeaponMFR.tryPerformAbility, which applies the decay modifiers. Bulk is
 * ArmourCalculator.getTotalBulk: 5 while the player rides a cogwork suit, otherwise getEquipmentBulk (medium pieces
 * count 1, heavy 2, light 0, divided by 4). A dodge happens only with bulk <= 1.
 */
public final class UpstreamDodge {

	private UpstreamDodge() {}

	public static float totalBulk(boolean cogwork, int mediumPieces, int heavyPieces)
	{
		if (cogwork)
			return 5F;
		float bulk = 0F;
		for (int i = 0; i < mediumPieces; i++)
			bulk += 1;
		for (int i = 0; i < heavyPieces; i++)
			bulk += 2;
		return bulk / 4;
	}

	public static boolean canDodge(float bulk)
	{
		return bulk <= 1.0F;
	}

	public static float cost(float bulk, boolean shield, int shieldCost, float modifier, int type)
	{
		int cost = (int) ((type == 0 ? 15 : 10) * (bulk + 1));
		if (shield)
			cost += shieldCost;
		cost *= modifier;
		return cost;
	}
}
