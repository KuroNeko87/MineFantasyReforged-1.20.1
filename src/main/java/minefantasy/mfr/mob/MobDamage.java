/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Damage types of dragons and minotaurs (data/minefantasyreforged/damage_type), named for their 1.12.2 death messages */
public final class MobDamage {

	public static final ResourceKey<DamageType> FIREBLAST = key("fireblast");
	public static final ResourceKey<DamageType> FROSTBLAST = key("frostblast");
	public static final ResourceKey<DamageType> ACIDBLAST = key("acidblast");
	public static final ResourceKey<DamageType> ASHBLAST = key("ashblast");
	public static final ResourceKey<DamageType> DRAGON_STOMP = key("dragon_stomp");
	public static final ResourceKey<DamageType> MINOTAUR_POUND = key("minotaur_pound");
	public static final ResourceKey<DamageType> MINOTAUR_GORE = key("minotaur_gore");
	public static final ResourceKey<DamageType> MINOTAUR_BESERK = key("minotaur_beserk");

	private MobDamage() {}

	private static ResourceKey<DamageType> key(String name)
	{
		return ResourceKey.create(Registries.DAMAGE_TYPE, MineFantasyReforged.id(name));
	}

	public static DamageSource source(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity attacker)
	{
		return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, attacker);
	}
}
