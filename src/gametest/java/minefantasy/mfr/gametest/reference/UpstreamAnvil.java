/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest.reference;

/**
 * Anvil result quality, from 1.12.2 TileEntityAnvil (v0.3.9) with the threshold that applied there (0.1: updateThreshold
 * was never called): isPerfectItem, getItemDamage, damageItem.
 * <pre>
 * perfect:  int limit = (int) (100 * (threshold / 3.5) / 2); (int) (100 * |balance| - limit) <= limit   -> quality 200
 * damage:   int limit = (int) (100 * threshold / 2); int total = (int) (100 * |balance| - limit);
 *           damage = total > limit ? (total - limit) / (100 - limit) : 0
 * damage > 0.5 (enchantable): inferior, quality max(10, 100 * (0.75 - (damage - 0.5)))
 * damageable tool: durability damage (int) (damage * maxDamage)
 * </pre>
 */
public final class UpstreamAnvil {

	public static final float THRESHOLD = 0.1F;

	private UpstreamAnvil() {}

	public static boolean perfect(float balance)
	{
		int limit = (int) (100F * (THRESHOLD / 3.5F) / 2F);
		int total = (int) (100F * Math.abs(balance) - limit);
		return total <= limit;
	}

	public static float damage(float balance)
	{
		int limit = (int) (100F * THRESHOLD / 2F);
		int total = (int) (100F * Math.abs(balance) - limit);
		return total > limit ? ((float) total - (float) limit) / (100F - limit) : 0F;
	}

	/** Quality the result gets, or -1 when 1.12.2 leaves it unset */
	public static float quality(float balance)
	{
		if (perfect(balance))
			return 200F;
		float damage = damage(balance);
		return damage > 0.5F ? Math.max(10F, 100F * (0.75F - (damage - 0.5F))) : -1F;
	}
}
