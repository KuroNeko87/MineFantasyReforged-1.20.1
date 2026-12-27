/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** Grows the data driven {@code minefantasyreforged:<wood>_tree} configured feature */
public class MFRTreeGrower extends AbstractTreeGrower {

	private final ResourceKey<ConfiguredFeature<?, ?>> feature;

	public MFRTreeGrower(String wood)
	{
		this.feature = ResourceKey.create(Registries.CONFIGURED_FEATURE, MineFantasyReforged.id(wood + "_tree"));
	}

	@Override
	protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers)
	{
		return feature;
	}
}
