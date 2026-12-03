/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.weapon;

import minefantasy.mfr.compat.common.Compat;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One swing, one cost. Better Combat and Epic Fight hit every target of a sweep with its own attack, all in the same
 * tick, where vanilla and MineFantasy alone hit one. (Epic Fight is not supported, but is detected for this.) With either of them installed, the per-swing costs (stamina for
 * the swing, the off-hand penalty, a heavy weapon throwing the aim) are charged once per attacker per tick; each
 * target still gets its own hit effects (injuries, knockback). Without them nothing changes.
 */
public final class SwingGuard {

	public enum Kind { SWING, HIT }

	private static final Map<UUID, long[]> LAST = new HashMap<>();

	private SwingGuard() {}

	/** True the first time this attacker does this in a tick (always true without a multi-target combat mod) */
	public static boolean first(LivingEntity attacker, Kind kind)
	{
		if (!Compat.Mod.BETTER_COMBAT.isActive() && !Compat.Mod.EPIC_FIGHT.isActive())
			return true;
		long now = attacker.level().getGameTime();
		long[] last = LAST.computeIfAbsent(attacker.getUUID(), id -> new long[] {-1, -1});
		if (last[kind.ordinal()] == now)
			return false;
		last[kind.ordinal()] = now;
		if (LAST.size() > 512)
			LAST.clear();
		return true;
	}
}
