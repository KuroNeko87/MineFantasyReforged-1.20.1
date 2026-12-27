/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.weapon;

/**
 * How a weapon or tool was made (1.12.2 designType). Forged designs take their stats from their materials; ornate
 * blades are a point weaker but bane the unholy, dragonforged a point stronger and bane dragons.
 */
public enum WeaponDesign {
	STANDARD("standard", true, 0F),
	ORNATE("ornate", true, -1F),
	DRAGONFORGED("dragonforged", true, 1F),
	/** Wooden training weapons: no damage, they teach a little XP */
	TRAINING("training", false, 0F),
	STONE("stone", false, 0F);

	private final String name;
	private final boolean forged;
	private final float damageModifier;

	WeaponDesign(String name, boolean forged, float damageModifier)
	{
		this.name = name;
		this.forged = forged;
		this.damageModifier = damageModifier;
	}

	public String getName()
	{
		return name;
	}

	public boolean isForged()
	{
		return forged;
	}

	public float getDamageModifier()
	{
		return damageModifier;
	}
}
