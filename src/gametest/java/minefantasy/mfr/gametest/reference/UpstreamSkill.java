/* Reference model of 1.12.2 skill XP, copied from TeamMFR/MineFantasyReforged 576878160908bc491252ba4cc88f2003a8b509aa
 * (constants/Skill.java getLvlXP, addXP, manualLvlUp; mechanics/RPGElements levelUpModifier and levelSpeedModifier at
 * their defaults 1.5 and 1.0). The NBT fields level/xp/xpMax become (level, xp); xpMax is always getLvlXP(level) in
 * 1.12.2 (set at every level change), so it is computed. */
package minefantasy.mfr.gametest.reference;

public final class UpstreamSkill {

	public static final int MAX_LEVEL = 100;
	public static final int START_LEVEL = 1;
	private static final float LEVEL_UP_MODIFIER = 1.5F;
	private static final float LEVEL_SPEED_MODIFIER = 1.0F;

	/** (level, xp) of one skill */
	public record State(int level, int xp) {}

	private UpstreamSkill() {}

	public static int getLvlXP(int level)
	{
		float rise = 0.2F * LEVEL_UP_MODIFIER;
		return (int) Math.floor(10F * (1.0F + (rise * (level - 1))));
	}

	/** manualLvlUp: xp 0 at the new level */
	public static State manualLvlUp(int newLevel)
	{
		return new State(newLevel, 0);
	}

	/** addXP, line for line */
	public static State addXP(State state, int xp)
	{
		xp = (int) (LEVEL_SPEED_MODIFIER * xp);
		int value = state.xp();
		int max = getLvlXP(state.level());
		int currentLevel = state.level();
		if (max <= 0 || currentLevel >= MAX_LEVEL)
			return state;
		value += xp;
		if (value >= max)
		{
			value -= max;
			return new State(state.level() + 1, value);
		}
		else if (value < 0)
		{
			int level = state.level() - 1;
			if (level < 1)
				return new State(state.level(), value); // 1.12.2 has already stored the negative xp
			int newMax = getLvlXP(level);
			return new State(level, value + newMax);
		}
		return new State(state.level(), value);
	}
}
