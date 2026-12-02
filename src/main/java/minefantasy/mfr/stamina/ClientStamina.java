/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.stamina;

/**
 * The local player's stamina as the server last sent it, and their pending loss of balance. Plain fields so common
 * code can read them on either side; only the client ever changes them.
 */
public final class ClientStamina {

	public static float value = 100F;
	public static float max = 100F;
	public static float bonus = 0F;
	public static float flash = 0F;
	/** Degrees still to be pulled from the view (1.12.2 balancePitch / balanceYaw) */
	public static float balancePitch = 0F;
	public static float balanceYaw = 0F;
	/** Grams of fat, and ticks before MFR food can be eaten again (1.12.2 fatAccumulation, eatDelay) */
	public static float fat = 0F;
	public static float eatDelay = 0F;

	private ClientStamina() {}
}
