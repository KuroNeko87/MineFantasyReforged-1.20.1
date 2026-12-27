/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** Posted on the Forge bus (server side) when a player gains a skill level (1.12.2 event.LevelUpEvent) */
public class LevelUpEvent extends PlayerEvent {

	private final Skill skill;
	private final int level;

	public LevelUpEvent(Player player, Skill skill, int level)
	{
		super(player);
		this.skill = skill;
		this.level = level;
	}

	public Skill getSkill()
	{
		return skill;
	}

	public int getLevel()
	{
		return level;
	}
}
