/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.resources.ResourceLocation;

/** Chest loot of the dwarven strongholds (1.12.2 loot_tables/dwarven_tables, here data/minefantasyreforged/loot_tables/chests) */
public final class StructureLoot {

	public static final ResourceLocation DWARVEN_ARMOURY = MineFantasyReforged.id("chests/dwarven_armoury");
	public static final ResourceLocation DWARVEN_FORGE = MineFantasyReforged.id("chests/dwarven_forge");
	public static final ResourceLocation DWARVEN_HOME = MineFantasyReforged.id("chests/dwarven_home");
	public static final ResourceLocation DWARVEN_HOME_RICH = MineFantasyReforged.id("chests/dwarven_home_rich");
	public static final ResourceLocation DWARVEN_STUDY = MineFantasyReforged.id("chests/dwarven_study");
	public static final ResourceLocation DWARVEN_AMMO_BOX = MineFantasyReforged.id("chests/dwarven_ammo_box");

	private StructureLoot() {}
}
