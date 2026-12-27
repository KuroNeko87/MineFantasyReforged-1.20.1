/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.archery;

import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraftforge.registries.ForgeRegistries;

/** Dispensers shoot MFR arrows and bolts like vanilla arrows (1.12.2 registered the same behaviour) */
public final class ArcheryDispensers {

	private ArcheryDispensers() {}

	public static void register()
	{
		for (Item item : ForgeRegistries.ITEMS.getValues())
			if (item instanceof MFRArrowItem)
				DispenserBlock.registerBehavior(item, new AbstractProjectileDispenseBehavior() {
					@Override
					protected Projectile getProjectile(Level level, Position position, ItemStack stack)
					{
						MFRArrowEntity arrow = new MFRArrowEntity(level, position.x(), position.y(), position.z(), stack);
						if (stack.getItem() instanceof minefantasy.mfr.bomb.ExplodingArrowItem)
							arrow.setExplosive(minefantasy.mfr.bomb.Explosive.of(stack));
						else
							arrow.pickup = AbstractArrow.Pickup.ALLOWED;
						return arrow;
					}
				});
	}
}
