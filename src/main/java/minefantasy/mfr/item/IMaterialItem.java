/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.material.CustomMaterialType;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * An item whose material lives in NBT (1.12.2 IMaterialSingleComponent). Creative tabs and JEI list one stack per
 * material through {@link #fillVariants}.
 */
public interface IMaterialItem {

	CustomMaterialType getMaterialType();

	/** Stacks shown in creative tabs: one per material of {@link #getMaterialType()} by default */
	void fillVariants(Consumer<ItemStack> output);
}
